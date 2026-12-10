package part3.datasets

import org.apache.spark.sql.{Encoder, Encoders, SparkSession}
import org.apache.spark.sql.functions._

import common._

/**
 * Exercise
 *
 *  1. Count how many cars we have
 *  2. Count how many POWERFUL cars we have (HP > 140)
 *  3. Calculate the average HP for the entire dataset
 */
object DatasetsExercises {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Datasets Exercises")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  type Car = Datasets.Car

  val carsDF = spark.read
    .json(data / "cars.json")
    .withColumn("Year", to_date($"Year", "yyyy-MM-dd"))

  def main(args: Array[String]): Unit = {

    carsDF
      .select(
        "Car_Count" := count($"*"),
        "Powerful_Car_Count" := count_if($"Horsepower" > 140),
        "Avg_Horsepower" := avg($$"Horsepower"),
        "Avg_Horsepower_2" := avg(ifnull($"Horsepower", lit(0))),
      )
      .wide()

    val carsDS = carsDF.as[Car]

    // 1 - Cars Count
    val carsCount = carsDS.count()

    // 2 - Powerful Cars Count
    val powerfulCarsCount = carsDS
      .filter(_.Horsepower.getOrElse(0L) > 140)
      .count()

    // 3 - Average Horsepower
    val avgHorsepower = {
      val (count, totalHorsepower) = carsDS
        .map(car => (1.0 -> car.Horsepower.getOrElse(0L)))
        .reduce {
          case ((c1, hp1), (c2, hp2)) => (c1 + c2, hp1 + hp2)
        }
      totalHorsepower / count
    }

    println((carsCount, powerfulCarsCount, avgHorsepower))
  }
}
