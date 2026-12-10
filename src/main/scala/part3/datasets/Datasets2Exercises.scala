package part3.datasets

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

/**
 * Exercise
 *
 *  Join the guitar-players DS with the guitars DS, in an 'outer' join
 *   - hint: use `array_contains`
 */
object Datasets2Exercises {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Datasets, Part 2 Exercises")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  type Guitar = Datasets2.Guitar
  type GuitarPlayer = Datasets2.GuitarPlayer
  type GuitarBand = Datasets2.GuitarBand

  val guitarsDS = spark.read
    .json(data / "guitars.json")
    .as[Guitar]

  val guitarPlayersDS = spark.read
    .json(data / "guitarPlayers.json")
    .as[GuitarPlayer]

  val guitarBandsDS = spark.read
    .json(data / "bands.json")
    .as[GuitarBand]

  def main(args: Array[String]): Unit = {

    // 1
    guitarPlayersDS
      .joinWith(guitarsDS, array_contains($"guitars", guitarsDS("id")), "outer")
      .wide()
  }
}