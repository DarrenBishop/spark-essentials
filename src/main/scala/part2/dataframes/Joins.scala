package part2.dataframes

import common._
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions.expr

object Joins {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Joins")
    .getOrCreateLocal()

  def main(args: Array[String]): Unit = {

    val guitarsDF = spark.read
      .option("inferSchema", "true")
      .json("src/main/resources/data/guitars.json")
    guitarsDF.five()

    val guitaristsDF = spark.read
      .option("inferSchema", "true")
      .json("src/main/resources/data/guitarPlayers.json")
    guitaristsDF.five()

    val bandsDF = spark.read
      .option("inferSchema", "true")
      .json("src/main/resources/data/bands.json")
    bandsDF.five()

    // Join condition
    val joinCondition = guitaristsDF.col("band") === bandsDF.col("id")
    // Inner joins
    guitaristsDF
      .join(bandsDF, joinCondition, "inner")
      .five()

    // Outer join
    guitaristsDF
      .join(bandsDF, joinCondition, "left_outer")
      .five()

    // Left outer join = everything in the inner join + all the rows in the RIGHT table/DF(parameter to the `.join()` call), with `NULL`s inserted where the data is missing
    guitaristsDF
      .join(bandsDF, joinCondition, "left_outer")
      .five()

    // Right outer join = everything in the inner join + all the rows in the RIGHT table/DF(parameter to the `.join()` call), with `NULL`s inserted where the data is missing
    guitaristsDF
      .join(bandsDF, joinCondition, "right_outer")
      .five()

    // Outer join = everything in the inner join + all the rows in the BOTH table/DF, with `NULL`s inserted where the data is missing
    guitaristsDF
      .join(bandsDF, joinCondition, "outer")
      .five()

    // Semi-joins
    // Left Semi join = everything in the left table/DF for which there IS a row in the other (right) table/DF satisfying the condition
    guitaristsDF
      .join(bandsDF, joinCondition, "left_semi")
      .five()

    // Anti-joins
    // Left Anti join = everything in the left table/DF for which there IS NO row in the other (right) table/DF satisfying the condition
    guitaristsDF
      .join(bandsDF, joinCondition, "left_anti")
      .five()

    // Things to bear in mind
    //guitaristsDF
    //  .join(bandsDF, joinCondition)
    //  .select("id", "band")
    //  .five()

    // Option 1: rename the column(s) on which to join
    guitaristsDF
      //.join(bandsDF.withColumnRenamed("id", "band"), "band")
      .join(bandsDF("id" -> "band"), "band")
      .select("id", "band")
      .five()

    // Option 2: drop the duplicated column
    guitaristsDF
      .join(bandsDF, joinCondition)
      .drop(bandsDF("id"))
      .five()

    // Option 3: rename the offending column and keep the data
    //val bandsModDF = bandsDF.withColumnRenamed("id", "bandId")
    val bandsModDF = bandsDF("id" -> "bandId")
    guitaristsDF
      .join(bandsModDF, guitaristsDF("band") === bandsModDF("bandId"))
      .five()

    // Complex types
    guitaristsDF
      .join(guitarsDF("id" -> "guitarId"), expr("array_contains(guitars, guitarId)"))
      .five()
  }
}
