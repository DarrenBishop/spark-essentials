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
        "Actual_Release" := try_to_date($"Release_Date", "dd-MMM-yy")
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

    // Structures = tuples over multiple values

    // 1 - with column operators
    moviesDF
      .select($"Title", "Profit" := struct($"US_Gross", $"Worldwide_Gross"))
      //.select($"Title", "US_Profit" := $"Profit".getField("US_Gross"))
      .select($"Title", "US_Profit" := $"Profit.US_Gross")
      .wide()

    // 2 - with expression strings
    moviesDF
      .selectExpr("Title", "(US_Gross, Worldwide_Gross) as Profit")
      .selectExpr("Title","Profit.US_Gross as US_Profit")
      .wide()

    // Arrays
    val moviesWithTitleWordsDF = moviesDF
      .select($"Title", "Title_Words" := split($"Title", " |,")) // ARRAY of strings

    moviesWithTitleWordsDF
      .select(
        $"Title",
        expr("Title_Words[0]"),
        size(expr("Title_Words")),
        array_contains($"Title_Words", "Love")
      )
      .wide()
  }
}
