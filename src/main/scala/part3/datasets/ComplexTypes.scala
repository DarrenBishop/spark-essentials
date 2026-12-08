package part3.datasets

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._
import common._

object ComplexTypes {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Complex Data Types")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  val moviesDF = spark.read
    .option("inferSchema", "true")
    .json(data / "movies.json")

  def main(args: Array[String]): Unit = {

    // Dates
    val moviesWithReleaseDateDF: DataFrame = moviesDF
      .select(
        $"Title",
        "Actual_Release" := to_date($"Release_Date", "dd-MMM-yy")
      )

    moviesWithReleaseDateDF
      .withColumn("Today", current_date()) // Today
      .withColumn("Right_Now", current_timestamp()) // This second
      .withColumn("Movie_Age (Years)", date_diff($"Today", $"Actual_Release") / 365) // date_add, date_sub
      .wide()

    moviesWithReleaseDateDF
      .select("*")
      .where($"Actual_Release".isNull)
      .wide()
  }
}
