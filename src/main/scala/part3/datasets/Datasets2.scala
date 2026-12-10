package part3.datasets

import org.apache.spark.sql.{Encoder, Encoders, SparkSession}
import org.apache.spark.sql.functions._

import common._
import common.implicits.hide._

import java.sql.Date

object Datasets2 {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Datasets, Part 2")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  type Car = Datasets.Car

  val carsDS = spark.read
    .json(data / "cars.json")
    .withColumn("Year", to_date($"Year", "yyyy-MM-dd"))
    .as[Car]

  case class Guitar(id: Long, model: String, make: String, guitarType: String)
  case class GuitarPlayer(id: Long, name: String, guitars: Seq[Long], band: Long)
  case class GuitarBand(id: Long, name: String, hometown: String, year: Long)

  val guitarsDS = spark.read
    .json(data / "guitars.json", true)
    .as[Guitar]

  val guitarPlayersDS = spark.read
    .json(data / "guitarPlayers.json", true)
    .as[GuitarPlayer]

  val guitarBandsDS = spark.read
    .json(data / "bands.json", true)
    .as[GuitarBand]

  def main(args: Array[String]): Unit = {

    guitarsDS.wide()
    guitarPlayersDS.wide()
    guitarBandsDS.wide()

    // Join
    guitarPlayersDS
      .joinWith(guitarBandsDS, $"band" === guitarBandsDS("id"))
      .wide()

    // Grouping DS
    val carsGroupedByOrigin = carsDS
      .groupByKey(_.Origin)
      .count()

    carsGroupedByOrigin.wide()

    // Joins and groups are WIDE transformations; they will involve a shuffle
  }
}
