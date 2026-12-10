package part3.datasets

import org.apache.spark.sql.{Encoder, Encoders, SparkSession}
import org.apache.spark.sql.functions._

import common._
import common.implicits.hide._

import java.sql.Date

object Datasets {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Datasets")
    .legacyDates()
    .getOrCreateLocal()

  case class Car(
    Name: String,
    Miles_per_Gallon: Option[Double],
    Cylinders: Long,
    Displacement: Double,
    Horsepower: Option[Long],
    Weight_in_lbs: Long,
    Acceleration: Double,
    Year: Date,
    Origin: String
  )

  def main(args: Array[String]): Unit = {

    val numbersDF = spark.read
      .csv(data / "numbers.csv")

    numbersDF.printSchema()

    // Convert a DataFrame (i.e. Dataset[Row]) to a Dataset[Int]
    implicit val intEncoder: Encoder[Int] = Encoders.scalaInt

    val numbersDS =  numbersDF.as[Int]

    // Dataset collection functions
    numbersDS.filter(_ < 100).five()

    // Convert a DataFrame to a Dataset of a _complex-type_

    // 1 - Define your data-type i.e. case-class
    //case class Car(
    //  Name: String,
    //  Miles_per_Gallon: Option[Double],
    //  Cylinders: Long,
    //  Displacement: Double,
    //  Horsepower: Option[Long],
    //  Weight_in_lbs: Long,
    //  Acceleration: Double,
    //  Year: Date,
    //  Origin: String
    //)

    // 2 - read the DataFrame e.g. from the file, table, etc
    import spark.implicits.StringToColumn

    val carsDF = spark.read
      .json(data / "cars.json")
      .withColumn("Year", to_date($"Year", "yyyy-MM-dd"))

    carsDF.wide()

    // 3 - define or import an encoder
    //implicit val carEncoder: Encoder[Car] = Encoders.product[Car]
    import spark.implicits._

    // 4 - convert the DataFrame to a Dataset
    val carsDS = carsDF.as[Car]

    // Dataset collection functions: map, flatMap, fold, reduce, for comprehensions, etc
    carsDS
      .map(car => car.Name.toUpperCase)
      .wide()
  }
}
