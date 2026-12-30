package part6.practical

import org.apache.spark.sql.{SaveMode, SparkSession}
import org.apache.spark.sql.functions.expr
import common._

object Deployment {

  debug()

  lazy val spark = SparkSession.builder()
    .appName("Deployment")
    .getOrCreate()

  import spark.implicits._

  def main(args: Array[String]): Unit = {

    val moviesDF = spark.read.json(args(0))

    val goodComediesDF = moviesDF
      .where($"Major_Genre" === "Comedy" and $"IMDB_Rating" > 6.5)
      .select($"Title", "Rating" := $"IMDB_Rating", $"Release_Date")
      .orderBy($"Rating".desc_nulls_last)

    goodComediesDF.wide()

    goodComediesDF.write
      .mode(SaveMode.Overwrite)
      .json(args(1))
  }
}
