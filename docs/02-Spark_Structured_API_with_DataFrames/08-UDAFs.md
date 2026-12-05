# User Defined Aggregate Functions (UDAFs)

```scala mdoc:invisible
import org.apache.spark.sql.{Encoder, Encoders, SaveMode, SparkSession}
import org.apache.spark.sql.expressions.Aggregator
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
  .appName("UDAFs")
  .getOrCreateLocal()

import spark.implicits._
```

## UDFs Recap

1. Create a Scala function (i.e. a lambda)
1. Register the UDF
1. Use the UDF as a normal Spark function

In terms of row cardinality, UDFs are closer to one-to-one; in fact they
cannot affect cardinality, operating across columns

## UDAFs

User defined aggregate functions: for whenever the DataFrames API is not enough!

UDAFs are a many-to-one, stateful, operation over rows.

### Use-Case #1: Concatenate all car `Name`s, separated with a comma

```scala mdoc:invisible
val carsDF = spark.read
  .json(docs / "cars.json")
```

1. Define an `Aggregator`; it needs a:
   - column-type: `String`
   - buffer (intermediate-type): `String`
   - result-type: `String`
   ```scala mdoc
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
   ```
1. Register it as an UDAF:
   ```scala mdoc
   val concatenatorUDAF = udaf(Concatenator)
   ```
1. Apply it in a DataFrame:
   ```scala mdoc
    carsDF
      .select("All Cars" := concatenatorUDAF($"Name"))
      .wide()
   ```

### Use-Case #2: Compound Growth Rate

```scala mdoc:invisible
val stocksDF = spark.read
  .option("dateFormat", "MMM dd yyyy")
  .option("header", "true")
  .option("sep", ",")
  .option("nullValue", "")
  .csv(docs / "stocks.csv")
```

1. Define an `Aggregator`; it needs a:
   - column-type: `Double`
   - buffer (intermediate-type)
      ```scala
       case class CGRBuffer(product: Double, nIntervals: Long, lastValue: Double)
      ```
   - result-type: `Double`
   ```scala mdoc:invisible
   import part2.dataframes.UDAFs.CGRBuffer
   ```
   ```scala mdoc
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
   ```
1. Register it as an UDAF:
   ```scala mdoc
   val cgrUDAF = udaf(CGR)
   ```
1. Apply it in a DataFrame:
   ```scala mdoc
    stocksDF
      .groupBy($"symbol")
      .agg("compound_growth_rate" := cgrUDAF($"price"))
      .show()
   ```
