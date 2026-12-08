package part3.datasets

import org.apache.spark.sql.{Column, SparkSession}
import org.apache.spark.sql.functions._
import common._

/**
 * Exercises
 *  1. How do we deal with multiple date formats
 *  1. Read the stocks data and parse the dates
 */
object ComplexTypesExercises {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Complex Data Types Exercises")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  def try_date_fmts(column: Column, fmt: String, more: String*): Column = {
    more.foldLeft(try_to_date(column, fmt)) { (acc, next) => ifnull(acc, try_to_date(column, next)) }
  }

  val stocksDF = spark.read
    .option("header", "true")
    .option("sep", ",")
    .option("nullValue", "")
    //.option("dateFormat", "MMM dd yyyy")
    //.schema("symbol STRING, date DATE, price DOUBLE")
    .csv(data / "stocks_mixed_dates.csv")
    //.rename("date" -> "date_s")
    //.withColumn("date", try_to_date($"date_s", "MMM dd yyyy"))
    //.withColumn("date", ifnull($"date", try_to_date($"date_s", "dd MMM yyyy")))
    //.withColumn("date", ifnull($"date", try_to_date($"date_s", "yyyy-MM-dd")))
    //.drop($"date_s")
    //.withColumn("date", coalesce(
    //  try_to_date($"date_s", "MMM dd yyyy"),
    //  try_to_date($"date_s", "dd MMM yyyy"),
    //  try_to_date($"date_s", "yyyy-MM-dd")
    //))
    .withColumn("date", try_date_fmts($"date", "MMM dd yyyy", "dd MMM yyyy", "yyyy-MM-dd"))

  def main(args: Array[String]): Unit = {

    stocksDF.printSchema()

    "Stocks w/ Parsed Dates" := stocksDF.wide()
  }
}
