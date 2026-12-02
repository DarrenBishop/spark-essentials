package part2.dataframes

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

/**
 * Exercises
 *
 *  - Show all employees and their max salary; use `employees` and `salaries` tables
 *  - Show all employees who were never mangers; use `employees` and `dept_manager` tables
 *  - Find the job title of the best paid 10 employees; use `employee`, `titles` and `salaries` tables
 */
object JoinsExercises {

  val spark = SparkSession.builder()
    .appName("Joins - Exercises")
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {
    val employeesDF = spark.read
      .format("jdbc")
      .option("driver", DB.driver)
      .option("url", DB.url)
      .option("user", DB.user)
      .option("password", DB.password)
      .option("dbtable", "public.employees")
      .load()
      .orderBy("emp_no")

    //"Employees" := employeesDF.five()

    val salariesDF = spark.read
      .format("jdbc")
      .option("driver", DB.driver)
      .option("url", DB.url)
      .option("user", DB.user)
      .option("password", DB.password)
      .option("dbtable", "public.salaries")
      .load()
      .orderBy($"emp_no", $"salary".desc)

    val currentEmployee = $"to_date" === "9999-01-01"
    val currentEmployeesDF = employeesDF.join(salariesDF.where(currentEmployee), "emp_no", "left_semi")
    //"Current employees" := currentEmployeesDF.five()

    // Answer 1
    val maxSalaryDF = salariesDF
      .groupBy("emp_no")
      .agg(
        "salary" := max($$"salary")
      )

    "Historical max-salaries" := employeesDF
      .join(maxSalaryDF, "emp_no")
      .orderBy($"emp_no", $"salary".desc)
      .show(100)

    // Answer 2
    val deptManagerDF = spark.read
      .format("jdbc")
      .option("driver", DB.driver)
      .option("url", DB.url)
      .option("user", DB.user)
      .option("password", DB.password)
      .option("dbtable", "public.dept_manager")
      .load()

    "Never managerial employees" := employeesDF
      .join(deptManagerDF, "emp_no", "left_anti")
      .orderBy($"last_name", $"first_name")
      .show(100)

    "Managerial employees" := employeesDF
      .join(deptManagerDF, "emp_no", "left_semi")
      .orderBy($"last_name", $"first_name")
      .show(100)

    // Answer 3

  }
}
