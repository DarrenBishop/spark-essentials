package part4.sql

import org.apache.spark.sql.SparkSession
import common._

/**
 * Exercises
 *  1. Read the movies DF and store as a Spark SQL table.
 *  1. Count how many employees were hired between
 *    - `Jan 1 2000` and `Jan 1 2001`
 *      - Hint: use `employees.hire_date`
 *    - `Jan 1 1999` and `Jan 1 2000`
 *      - more results between these years
 *  1. Show the average salaries for the employees hired in between those dates, grouped by department-number
 *  1. Show the name of the best-paying department for employees hired in between those dates
 */
object SparkSQLExercises {

  val spark = SparkSession.builder()
    .appName("Spark SQL Exercises")
    .legacyDates()
    .config("spark.sql.warehouse.dir", target / "warehouse")
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {

    spark.sql("create database if not exists rtjvm")

    spark.showSchemaLocation("rtjvm")
    spark.sql("use rtjvm")

    // 1

   spark.transferToTable("movies" -> spark.read.json(data / "movies.json"))

    spark.sql(
      """select * from movies
          |order by IMDB_Rating desc
          |limit 4
          |""".stripMargin
    ).wide()

    // 2

    val tables = Seq(
      "departments",
      "dept_emp",
      "dept_manager",
      "employees",
      "salaries",
      "titles",
    )

    tables.foreach { table =>
      //spark.read.table(table)
      spark.read.parquet(target / "warehouse" / "rtjvm.db" / table)
        .createOrReplaceTempView(table)
    }

    spark.sql(
      """select count(*) as `Hired Employees '1999-01-01' to '2000-01-01'`
        |from employees e
        |where to_date(e.hire_date) between '1999-01-01' and '2000-01-01'
        |""".stripMargin
    ).wide()

    // 3
    val averageSalariesByDeptDF = spark.sql(
      """select de.dept_no, avg(salary) as avg_salary
          |from employees e, dept_emp de, salaries s
          |where e.emp_no = de.emp_no
          |  and to_date(e.hire_date) between '1999-01-01' and '2000-01-01'
          |  and to_date(e.hire_date) between s.from_date and s.to_date
          |group by de.dept_no
          |""".stripMargin
    )

    averageSalariesByDeptDF.wide()

    // 4
    averageSalariesByDeptDF.createOrReplaceTempView("avg_dept_salaries")
    spark.sql(
      """select dept_name, format_number(avg_salary, 2) as avg_salary
        |from departments d, avg_dept_salaries ds
        |where d.dept_no = ds.dept_no
        |order by avg_salary desc
        |limit 1
        |""".stripMargin
    ).wide()
  }
}
