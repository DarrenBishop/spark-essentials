package part3.datasets

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

object CommonTypes {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("UDFs")
    .getOrCreateLocal()

  import spark.implicits._

  val moviesDF = spark.read
    .json(data / "movies.json")
  moviesDF.printSchema()

  def main(args: Array[String]): Unit = {

    // Adding a plain value to a DF using `lit`
    moviesDF
      .select($"Title", "plain_value" := lit(47))
      .five()

    // Boolean columns
    //val dramasFilter = $$"Major_Genre" equalTo "Drama"
    //val dramaFilter = $"Major_Genre" === "Drama" // same
    val dramasFilter = $"Major_Genre" <=> "Drama" // same, but null-safe
    val goodRatingFilter = $$"IMDB_Rating" > 7.0
    val preferredFilter = dramasFilter and goodRatingFilter

    moviesDF
      .select($"Title", $"Major_Genre", $"IMDB_Rating")
      .where(preferredFilter) // + multiple ways of filtering
      .fiveW()

    val moviesWithGoodMovieDF = moviesDF
      .select($"Title", $"Major_Genre", $"IMDB_Rating", "good_movie" := preferredFilter)

    // Boolean columns - you can filter on the column
    moviesWithGoodMovieDF.where($"good_movie") // where($"good_movie" === true)
      .show(truncate = false)

    // Boolean columns - and negations
    moviesWithGoodMovieDF.where( ! $"good_movie") // where($"good_movie" =!= true)
      .show(truncate = false)

    // Number columns - math operators
    val moviesAverageRatingDF = moviesDF
      .select($"Title", $$"Rotten_Tomatoes_Rating", $$"IMDB_Rating", "Average_Rating" := ($$"Rotten_Tomatoes_Rating" / 10.0 + $$"IMDB_Rating") / 2.0)

    moviesAverageRatingDF.show(truncate = false)

    /**
     * Numbers columns - Correlation = number between `1.0` and `-1.0`:
     *  - `1.0` shows a perfect relationship
     *  - `-1.0` shows a perfect inverse-relationship
     *  - `0.0` columns are unrelated
     *
     *  NOTE: `corr` is an ACTION
     */
    println(moviesDF.stat.corr("Rotten_Tomatoes_Rating", "IMDB_Rating"))

    // String Columns
    val carsDF = spark.read
      .json(data / "cars.json")

    // String Columns - capitalisation: initcap, lower, upper
    carsDF.select(initcap($"Name")).fiveW()

    // String Columns - contains
    carsDF.select("*").where($"Name" contains "volkswagen").fiveW()

    // String Columns - regexp
    val volkswagenRE = "volkswagen|vw"

    carsDF.select("*").where($"Name".rlike(volkswagenRE)).wide(10)
    carsDF.select("*").where(regexp($"Name", lit(volkswagenRE))).wide(10)

    val volkswagenCarsDF = carsDF.select(
        $"Name",
        "regexp_extract" := regexp_extract($"Name", volkswagenRE, 0)
      )
      .where($"regexp_extract" =!= "")
      .drop($"regexp_extract")

    "Volkswagen (VW) Cars" := volkswagenCarsDF.wide(10)

    // String Columns - regexp; this can be simplified to
    carsDF.select($"Name")
    .where(regexp_extract($"Name", volkswagenRE, 0) =!= "")
    .wide(10)

    // String Columns - regexp_replace
    carsDF
      .where(regexp_extract($"Name", volkswagenRE, 0) =!= "")
      .select(
        $"Name",
        "regexp_replace" := regexp_replace($"Name", volkswagenRE, "People's Car")
      )
      .wide(10)
  }
}
