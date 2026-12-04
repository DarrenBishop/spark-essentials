package part2.dataframes

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import common._
import org.apache.spark.sql.expressions.Window

/**
 * Exercises
 *
 *  - Show all employees and their max salary; use `employees` and `salaries` tables
 *  - Show all employees who were never mangers; use `employees` and `dept_manager` tables
 *  - Find the job title of the best paid 10 employees; use `employees`,  `salaries` and `titles` tables
 */
object JoinsExercises {

  val spark = SparkSession.builder()
    .appName("Joins - Exercises")
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {
    val employeesDF = spark
      .readTable("employees")
      .orderBy("emp_no")
    "Employees schema" := employeesDF.printSchema()

    val salariesDF = spark
      .readTable("salaries")
      .orderBy($"emp_no", $"salary".desc)
    "Salaries schema" := salariesDF.printSchema()

    // Answer 1

    val latestSalary = "latest_salary" := max_by($"salary", $"to_date")
    val onboard = "onboard" := max($"to_date") === "9999-01-01"

    val maxSalaryDF = salariesDF
      .groupBy("emp_no")
      .agg(
        "max_salary" := max($"salary"),
        "from_date" := max_by($"from_date", $"salary"),
        "to_date" := max_by($"to_date", $"salary"),
        latestSalary,
        onboard,
      )
      .orderBy($"max_salary".desc)

    //val maxSalaryDF =  salariesDF
    //  .groupBy("emp_no")
    //  .agg(
    //    "record" := max_by(struct("max_salary" := $"salary", $"from_date", $"to_date"), $"salary")
    //    onboard,
    //    latestSalary,
    //  )
    //  .select("emp_no", "onboard", "record.*")
    //  .orderBy($"max_salary".desc)

    //val maxSalaryDF = {
    //  val window = Window.partitionBy($"emp_no")
    //  val salaryRanking = "salary_ranking" := rank().over(window.orderBy($"salary".desc))
    //  val onboard = "onboard" := max($"to_date").over(window) === "9999-01-01"
    //  val latestSalary = "latest_salary" := first($"salary").over(window.orderBy($"to_date".desc))
    //
    //  salariesDF
    //    .select($"*", salaryRanking, latestSalary, onboard)
    //    .where($"salary_ranking" === 1)
    //    .drop($"salary_ranking")
    //    .rename("salary" -> "max_salary")
    //    .orderBy($"max_salary".desc)
    //}

    val maxSalariesHistoricalDF = employeesDF
      .join(maxSalaryDF, "emp_no")
      .orderBy($"max_salary".desc, $"last_name", $"first_name")

    "Max salaries" := maxSalariesHistoricalDF
      .where($"onboard")
      .show(40)

    "Max-salaries (historical)" := maxSalariesHistoricalDF
      .show(40)

    // Answer 2
    val deptManagerDF = spark
      .readTable("dept_manager")

    "Never managerial employees" := employeesDF
      .join(deptManagerDF, "emp_no", "left_anti")
      .orderBy($"last_name", $"first_name")
      .show(100)

    //"Managerial employees" := employeesDF
    //  .join(deptManagerDF, "emp_no", "left_semi")
    //  .orderBy($"last_name", $"first_name")
    //  .show(100)

    // Answer 3
    val titlesDF = spark
      .readTable("titles")
      .orderBy($"emp_no", $"to_date".desc)
    "Titles schema" := titlesDF.printSchema()
    "Titles (distinct)" := titlesDF.select($"title").distinct().show()

    "Top 10 titles" := maxSalaryDF
      .join(titlesDF, "emp_no")
      .where(maxSalaryDF("to_date").between(titlesDF("from_date"), titlesDF("to_date")))
      .orderBy($"max_salary".desc)
      .limit(10)
      .show()
  }
}
