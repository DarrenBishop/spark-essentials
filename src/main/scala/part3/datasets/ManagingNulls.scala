package part3.datasets

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._
import common._

object ManagingNulls {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Managing Nulls")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  val moviesDF = spark.read
    .option("inferSchema", "true")
    .json(data / "movies.json")

  def main(args: Array[String]): Unit = {

    // Select the first non-null value
    moviesDF
      .select(
        $"Title",
        $"Rotten_Tomatoes_Rating",
        $"IMDB_Rating" * 10,
        coalesce($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10, lit(0))
      )
      .wide()

    // Checking for NULLs
    moviesDF.where($"Rotten_Tomatoes_Rating".isNull).wide()

    // Ordering with NULLs
    moviesDF.orderBy($"Rotten_Tomatoes_Rating".desc_nulls_last).wide()

    // Removing NULLs
    moviesDF.select($"Title", $"IMDB_Rating").na.drop().wide()

    // Replacing NULLs
    val noRatingFilter = $"IMDB_Rating".isNull and $"Rotten_Tomatoes_Rating".isNull
    moviesDF
      .where(noRatingFilter)
      .na.fill(123, Seq("IMDB_Rating", "Rotten_Tomatoes_Rating"))
      .wide()

    moviesDF
      .where($"Director".isNull and noRatingFilter)
      .na.fill(Map(
        "Director" -> "Unknown",
        "IMDB_Rating" -> 123,
        "Rotten_Tomatoes_Rating" -> 123,
      ))
      .wide()

    // Complex Operation
    moviesDF
      .selectExpr(
        "Title",
        "IMDB_Rating",
        "Rotten_Tomatoes_Rating",
        "ifnull(Rotten_Tomatoes_Rating, IMDB_Rating * 10) as ifnull", // same as coalesce
        "nvl(Rotten_Tomatoes_Rating, IMDB_Rating * 10) as nvl", // same as coalesce
        "nullif(Rotten_Tomatoes_Rating, IMDB_Rating * 10) as nullif", // return null if the two values are EQUAL; else first value
        "nvl2(Rotten_Tomatoes_Rating, IMDB_Rating * 10, 0.0) as nvl2", // if (first != null) second else third
      )
      .wide()

    // ifnull - if col1 is NULL, then col2; otherwise col1
    val ifNullColumn = "ifnull" := ifnull($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10)
    // nvl - essentially an alias of `ifnull`: if col1 is NULL, then col2; otherwise col1
    val nvlColumn = "nvl" := nvl($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10)
    // nullif - if col1 and col2 are EQUAL, then NULL; otherwise col1
    val nullIfColumn = "nullif" := nullif($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10)
    // nvl2 - essentially a tertiary null-check: if col1 is NULL, then col2; otherwise col3
    val nvl2Column = "nvl2" := nvl2($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10, lit(0.0))

    moviesDF
      .select(
        $"Title",
        $"IMDB_Rating",
        $"Rotten_Tomatoes_Rating",
        ifNullColumn,
        nvlColumn,
        nullIfColumn,
        nvl2Column,
      )
      .wide()
  }
}
