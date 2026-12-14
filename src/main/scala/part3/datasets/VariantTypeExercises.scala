package part3.datasets

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

/**
 * Exercises
 *
 *  1. Read the movies file as TEXT
 *    - Parse the JSONs as variants
 *    - Extract `Title` and `IMDB_Rating`
 *    - Show the top 10 by rating
 *  1. Use [[try_variant_get]] to safely extract `US_DVD_Sales`,
 *      alongside the movie `Title`
 */
object VariantTypeExercises {

  val spark = SparkSession.builder()
    .appName("Variant Type Exercises")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {

    // 1
    val moviesDF = spark.read.text(data / "movies.json")

    moviesDF.fiveW()

    val variantDF = moviesDF
      .select("movie" := parse_json($"value"))

    variantDF
      .select(
        "Title" := variant_get($"movie", "$.Title", "string"),
        "IMDB_Rating" := variant_get($"movie", "$.IMDB_Rating", "float"),
      )
      .orderBy($"IMDB_Rating".desc_nulls_last)
      .limit(10)
      .wide()

    // 2
    val titleWithUSDvdSalesDF = variantDF
      .select(
        "Title" := variant_get($"movie", "$.Title", "string"),
        "US_DVD_Sales" := variant_get($"movie", "$.US_DVD_Sales", "int"),
      )

    titleWithUSDvdSalesDF
      .orderBy($"US_DVD_Sales".desc_nulls_last)
      .withColumn("US_DVD_Sales", format_number($"US_DVD_Sales", 0))
      .wide()
  }
}
