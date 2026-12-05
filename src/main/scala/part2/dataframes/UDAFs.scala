package part2.dataframes

import org.apache.spark.sql.{Encoder, Encoders, SaveMode, SparkSession}
import org.apache.spark.sql.expressions.Aggregator
import org.apache.spark.sql.functions._
import common._

object UDAFs {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("UDAFs")
    .getOrCreateLocal()

  import spark.implicits._

  case class CGRBuffer(product: Double, nIntervals: Long, lastValue: Double)

  def main(args: Array[String]): Unit = {
    // User Defined Functions
    // 1 - Define a Scala function
    // 2 - Register a UDF
    // 3 - Apply it in a DataFrame

    // Goal - concatenate all car `Name`s, separated with a comma
    val carsDF = spark.read
      .json(data / "cars.json")

    /**
     *  User Defined Aggregate Functions
     *   1. Define an [[Aggregator]]; needs:
     *     - column-type
     *     - buffer (intermediate-type)
     *     - result-type
     */
    object Concatenator extends Aggregator[String, String, String] {
      val zero: String = ""
      private def combine(left: String, right: String): String = (left, right) match {
        case (`zero`, `zero`) => `zero`
        case (left, `zero`) => left
        case (`zero`, right) => right
        case (left, right) => s"$left, $right"
      }
      //private def combine(left: String, right: String): String = Seq(left, right).filter(_.nonEmpty).mkString(", ")
      def reduce(buffer: String, value: String): String = combine(buffer, value)
      def merge(buffer1: String, buffer2: String): String = combine(buffer1, buffer2)
      def finish(finalBuffer: String): String = finalBuffer
      def bufferEncoder: Encoder[String] = Encoders.STRING
      def outputEncoder: Encoder[String] = Encoders.STRING
    }

    // 2 - Register a UDAF
    val concatenatorUDAF = udaf(Concatenator)

    // 3 - Apply it in a DataFrame
    val allCarNamesDF = carsDF
      .select("All Cars" := concatenatorUDAF($"Name"))

    "All Car Names" := allCarNamesDF.wide()

    allCarNamesDF.write
      .mode(SaveMode.Overwrite)
      .json(target / "allCarNames.json")

    /**
     *  Compound Growth Rate (CGR) for values
     *
     *  - [100, 110, 132, 198] =
     *  - [1.1, 1.2, 1.5] =
     *  - (1.1 * .1.2 * 1.5) ^ (1/3) =
     */
    object CGR extends Aggregator[Double, CGRBuffer, Double] {
      def zero: CGRBuffer = CGRBuffer(1.0, 0, Double.NaN)
      def reduce(buffer: CGRBuffer, value: Double): CGRBuffer =
        if (buffer.lastValue.isNaN) buffer.copy(lastValue = value)
        else CGRBuffer(buffer.product * (value / buffer.lastValue), buffer.nIntervals + 1, value)
      def merge(b1: CGRBuffer, b2: CGRBuffer): CGRBuffer =
        CGRBuffer(b1.product * b2.product, b1.nIntervals + b2.nIntervals, Double.NaN)
      def finish(buffer: CGRBuffer): Double = math.pow(buffer.product, 1.0 / buffer.nIntervals)
      def bufferEncoder: Encoder[CGRBuffer] = Encoders.product
      def outputEncoder: Encoder[Double] = Encoders.scalaDouble
    }

    // 2 - Register a UDAF
    val cgrUDAF = udaf(CGR)

    // 3 - Apply it in a DataFrame
    val stocksDf = spark.read
      .option("dateFormat", "MMM dd yyyy")
      .option("header", "true")
      .option("sep", ",")
      .option("nullValue", "")
      .csv(data / "stocks.csv")

    "Stock Symbols" := stocksDf
      .select($"symbol")
      .distinct()
      .show

    val msftStocksDF = stocksDf
      .where($"symbol" === "MSFT")
      .agg("cgr" := cgrUDAF($"price"))

    "MSFT Compound Growth Rate" := msftStocksDF.show(30)

    val googStocksDF = stocksDf
      .where($"symbol" === "GOOG")
      .agg("cgr" := cgrUDAF($"price"))

    "GOOG Compound Growth Rate" := googStocksDF.show(30)

    "Compound Growth Rate" := stocksDf
      .groupBy($"symbol")
      .agg("cgr" := cgrUDAF($"price"))
      .show()
  }
}
