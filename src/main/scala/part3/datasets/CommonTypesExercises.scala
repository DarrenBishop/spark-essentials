package part3.datasets

import org.apache.spark.sql.{Column, SparkSession}
import org.apache.spark.sql.functions._
import common._

/**
 * Exercise
 *
 *  Filter the `carsDF` by a list of car names obtained by an API:
 *
 *  {{{
 *  def getCarNames: List[String] = ???
 *  }}}
 */
object CommonTypesExercises {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("UDFs")
    .getOrCreateLocal()

  import spark.implicits._

  val carsDF = spark.read
    .json(data / "cars.json")

  def getCarNames: List[String] = List("volkswagen", "ford", "toyota")

  def main(args: Array[String]): Unit = {

    def containsFilter(column: Column): Column =
      getCarNames.foldLeft(lit(false)) { (acc, name) => acc or (column contains name) }

    val regexpFilter = (column: Column) => regexp(column, lit(getCarNames.mkString("|")))

    "Contains Filter" := println(containsFilter($"Name"))

    s"Cars w/ Contains Filter: ${getCarNames.mkString(", ")}" := carsDF
      .where(containsFilter($"Name"))
      .wide(10)

    "RegEx Filter" := println(regexpFilter($"Name"))

    s"Cars w/ RegEx Filter: ${getCarNames.mkString(", ")}" := carsDF
      .where(regexpFilter($"Name"))
      .wide(10)
  }
}
