package part2.dataframes

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

object UDFs {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("UDFs")
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {

    // Defining UDFs

    // 1 - Create a Scala function
    val countWords = (text: String) => text.split("\\s+").length

    // 2 - Register the UDF
    val countWordsUDF = udf(countWords)

    val moviesDF = spark.read
      .json(data / "movies.json")

    "Movies w/ Title Word Count" := moviesDF
      .select(
        $"Title",
        // 3 - Use the UDF as a normal Spark function
        "Title Word Count" := countWordsUDF($"Title")
      )
      .five(truncate = false)

    // UDFs with multiple arguments

    val carsDF = spark.read
      .json(data / "cars.json")

    // 1
    val carCategory = (weight: Long, cylinders: Long) => {
      if (weight >= 4000 || cylinders >= 8) "Heavy"
      else if (weight >= 3000 || cylinders >= 6) "Medium"
      else "Light"
    }

    // 2
    val carCategoryUDF = udf(carCategory)

    // 3
    val carsWithCategoryDF = carsDF
      .select(
        $"Name",
        $"Weight_in_lbs",
        $"Cylinders",
        "Category" := carCategoryUDF($"Weight_in_lbs", $"Cylinders")
      )

    "Cars w/ Category" := carsWithCategoryDF.show(30, truncate = false)
  }
}
