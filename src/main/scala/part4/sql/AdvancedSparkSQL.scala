package part4.sql

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

/**
 * Spark 4.0+ - New Features
 */
object AdvancedSparkSQL {

  /**
   * ANSI Mode
   *  - Division by zero - throws error
   *  - Invalid casts - throws error
   *  - Arithmetic overflow - throws error
   */

  debug

  val spark = SparkSession.builder()
    .appName("Advanced Spark SQL")
    .legacyDates()
    .config("spark.sql.warehouse.dir", target / "warehouse")
    .enableHiveSupport()
    .getOrCreateLocal()

  import spark.implicits._

  val carsDF = spark.read.json(res / "cars.json")

  val moviesDF = spark.read.json(res / "movies.json")

  def main(args: Array[String]): Unit = {

    carsDF.createOrReplaceTempView("cars")

    moviesDF.createOrReplaceTempView("movies")

    // Pipe Syntax
    val  moviesProcessedDF = moviesDF
      .where($"IMDB_Rating" > 8.0)
      .select($"Title", $"IMDB_Rating")
      .orderBy($"IMDB_Rating".desc)
      .limit(10)

    moviesProcessedDF.fiveW()

    val  moviesProcessedDF_v2 = spark.sql(
      """
        |SELECT * FROM movies
        ||> WHERE IMDB_Rating > 8.0
        ||> SELECT Title, IMDB_Rating
        ||>ORDER BY IMDB_Rating DESC
        ||> LIMIT 10
        |""".stripMargin
      )

    moviesProcessedDF_v2.fiveW()

    // Scala UDFs

    // 1 - Define the lambda
    val brand = (name: String) => name.split(' ').head.capitalize

    // 2 - Create the UDF wrapper
    val brandUDF = udf(brand)

    // 3 - Register the UDF for Spark SQL
    spark.udf.register("brand", brandUDF)

    // or collapse 2 and 3
    spark.udf.register("brand", brand)

    // 4 - Profit
    val carBrandsDF = spark.sql(
      sql"""
        |SELECT brand(Name) FROM cars
        |"""
    )

    carBrandsDF.fiveW()

    // SQL UDFs
    // 1 - Create a function
    spark.sql(
      sql"""
            |CREATE OR REPLACE FUNCTION lbs_to_kgs(lbs DOUBLE) RETURNS DOUBLE
            |RETURN lbs / 2.2
            |""")

    // 2 - Profit
    spark.sql(
      sql"""
            SELECT Name, lbs_to_kgs(Weight_in_lbs) FROM cars
          """
    )
    .wide()

    // Session Variables
    spark.sql("DECLARE min_rating = 7.0")
    spark.sql(
      sql"""
           |SELECT Title, IMDB_Rating FROM movies
           |WHERE IMDB_Rating > min_rating
           |ORDER BY IMDB_Rating DESC
           |"""
    )
      .wide()

    // ..change
    spark.sql("SET VARIABLE min_rating = 8.0")

    // Recursion
    // Generate numbers 1 to 10
    // Scala
    def generateNumbers(n: Int): List[Int] = {
      def aux(i: Int): List[Int] =
        if (i >= n) Nil
        else i :: aux(i + 1)

      aux(1)
    }

    // Spark SQL
    val numbersDF = spark.sql(
      """
        |WITH RECURSIVE numbers AS (
        |  SELECT 1 as n
        |  UNION ALL
        |  SELECT n + 1 FROM numbers WHERE n < 10
        |)
        |SELECT * FROM numbers
        |""".stripMargin
    )

    numbersDF.show()

    val myPreferredDatesDF = spark.sql(
      """
        |WITH RECURSIVE date_range AS (
        |  SELECT DATE '2026-05-13' as dt
        |  UNION ALL
        |  SELECT dt + INTERVAL 1 DAY FROM date_range WHERE dt < DATE '2026-06-02'
        |)
        |SELECT * FROM date_range
        |""".stripMargin
      )

    myPreferredDatesDF.show()

    val fibDF = spark.sql(
      """
        |WITH RECURSIVE fib AS (
        |  SELECT  1 as n, CAST(0 AS BIGINT) AS a, CAST(1 AS BIGINT) AS b
        |  UNION ALL
        |  SELECT n + 1, b, a + b FROM fib WHERE n < 15
        |)
        |SELECT * FROM fib
        |""".stripMargin
      )

    fibDF.show()
  }
}
