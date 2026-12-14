package part4.sql

import org.apache.spark.sql.SparkSession
import common._

object SparkSQL {

  val spark = SparkSession.builder()
    .appName("Spark SQL")
    .legacyDates()
    .config("spark.sql.warehouse.dir", target / "warehouse")
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {

    val carsDF = spark.read
      .json(data / "cars.json")

    // Regular DF API
    "American Cars (DF API)" := carsDF
      .select($"Name")
      .where($"Origin" === "USA")
      .wide()

    // Use Spark SQL
    carsDF.createOrReplaceTempView("cars")

    val americanCarsDF = spark.sql(
      """
        |select Name from cars where Origin = 'USA'
        |""".stripMargin
    )

    "American Cars (SQL)" := americanCarsDF.wide()

    // We can run any SQL statement
    spark.sql("create database if not exists rtjvm")

    spark.showSchemaLocation("rtjvm")
    spark.sql("use rtjvm")
    val databasesDF = spark.sql("show databases")
    databasesDF.wide()

    // Transfer tables from a DB to Spark tables
    //val employeesDF = spark.read.table(t"employees")
    //
    //employeesDF.write
    //  .mode(SaveMode.Overwrite)
    //  .saveAsTable("employees")

    spark.transferTables(
      "departments",
      "dept_emp",
      "dept_manager",
      "employees",
      "salaries",
      "titles",
    )

    // Read a DF from the warehouse
    spark.read.table("employees").wide()
    spark.read.table("employees": Table).wide()
  }
}
