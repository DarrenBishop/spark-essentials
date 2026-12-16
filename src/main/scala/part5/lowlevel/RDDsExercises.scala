package part5.lowlevel

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

/**
 * Exercises
 *  1. Read the movies JSON as a RDD of the provided case class, `Movie`
 *  1. Show the distinct genres as an RDD.
 *  1. Select all the movies in the Drama genre with IMDB rating > 6.
 *  1. Show the average rating of movies by genre
 */
object RDDsExercises {

  case class Movie(title: String, genre: String, rating: Double)
  case class Rating(genre: String, rating: Double)

  val spark = SparkSession.builder()
    .appName("RDDs Exercises")
    .getOrCreateLocal()

  import spark.implicits._

  val sc = spark.sparkContext

  def main(args: Array[String]): Unit = {

    // 1
    val moviesRDD = spark.read
      .json(res / "movies.json")
      .rename("Title" -> "title", "Major_Genre" -> "genre", "IMDB_Rating" -> "rating")
      .where(isnotnull($"genre") && isnotnull($"rating"))
      .as[Movie]
      .rdd

    "Movies Count" := println(moviesRDD.count())

    // 2
    val genreRDD = moviesRDD
      .filter(_.genre != null)
      .map(_.genre)

    "Distinct Genres" := genreRDD.distinct().toDF.show()

    // 3
    val okDramaMoviesRdd = moviesRDD
      .filter(movie => movie.genre == "Drama" && movie.rating > 6)

    //okDramaMoviesRdd.toDF.show()

    "No of OK Drama Movies" := println(okDramaMoviesRdd.count())

    // 4
    def combine(lt: (Int, Double), rt: (Int, Double)): (Int, Double) = (lt._1 + rt._1, lt._2 + rt._2)

    def combineM(acc: (Int, Double), movie: Movie): (Int, Double) = (acc._1 + 1, acc._2 + movie.rating)

    def combineMS(lt: (Int, Double), ms: Iterable[Movie]): (Int, Double) = combine(lt, ms.foldLeft(0 -> 0d)(combineM))

    "Avg. Rating by Genre #1" := moviesRDD
      .groupBy(_.genre)
      .map { case (k, ms) => Rating(k, ms.map(_.rating).sum / ms.size) }
      .toDF.show()

    "Avg. Rating by Genre #2" := moviesRDD
      .groupBy(_.genre)
      .aggregateByKey(0 -> 0d)(combineMS, combine)
      .map { case (genre, (count, rating)) => Rating(genre, rating / count) }
      .toDF.show()

    "Avg. Rating by Genre #DataFrame" := moviesRDD.toDF
      .groupBy($"genre")
      .avg("rating")
      .show()
  }
}
