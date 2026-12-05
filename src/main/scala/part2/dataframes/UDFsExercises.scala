package part2.dataframes

import org.apache.spark.sql.{Column, SparkSession}
import org.apache.spark.sql.functions._
import common._

/**
 * Exercises
 *
 *   1. Register a UDF that:
 *     1. Takes the brand of the cars from their name (first word), and capitalises it.
 *     1. Then show all the distinct brands, ordered alphabetically
 */
object UDFsExercises {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("UDFs")
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {

    val carsDF = spark.read.json(data / "cars.json")

    val brand = (name: String) => name.split(' ').head.capitalize

    val brandUDF = udf(brand)
    val brandUDF_v2 = (name: Column) => "Brand" := udf(brand).apply(name)

    carsDF
      //.select("Brand" := brandUDF($"Name"))
      .select(brandUDF_v2($"Name"))
      .distinct()
      .orderBy("Brand")
      .wide()
  }
}
