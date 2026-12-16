package part5.lowlevel

import scala.io.Source

import org.apache.spark.rdd.RDD
import org.apache.spark.sql.{SaveMode, SparkSession}

import common._

case class Stock(symbol: String, date: String, price: Double)

object RDDs {

  val spark = SparkSession.builder()
    .appName("RDDs")
    .getOrCreateLocal()

  import spark.implicits._

  val sc = spark.sparkContext

  def main(args: Array[String]): Unit = {

    // 1 - Parallelise an existing collection
    val numbers = 1 to 1000000
    val numbersRDD = sc.parallelize(numbers)
    numbersRDD.take(100).foreach(println)

    // 2a - Read from files
    def readStocks(filename: String): RDD[Stock] = sc.parallelize {
      Source
        .fromFile(filename)
        .getLines()
        .drop(1)
        .map(_.split(","))
        .map(tokens => Stock(tokens(0), tokens(1), tokens(2).toDouble))
        .toList
    }

    val stocksRDD = readStocks(resource /  "stocks.csv")

    // 2b - Read from files (alternate)
    val stocksRDD_v2 = sc.textFile(resource /  "stocks.csv")
      .map(_.split(","))
      .filter(tokens => tokens(0).toUpperCase == tokens(0))
      .map(tokens => Stock(tokens(0), tokens(1), tokens(2).toDouble))

    // 3 - Read a DF, convert to DS, get RDD
    val stocksRDD_v3 = spark
      .readCsv(resource /  "stocks.csv")
      .as[Stock]
      .rdd

    // RDD to DataFrame
    val numbersDF = numbersRDD.toDF("numbers")

    // RDD to Dataset
    val numbersDS = numbersRDD.toDS()
    val numbersDS_v2 = spark.createDataset(numbersRDD)

    // Transformation

    // filter is lazy transformation
    val msftRDD = stocksRDD.filter(_.symbol == "MSFT")

    // count is an eager action
    msftRDD.count()

    // map and distinct are also lazy transformations
    val companyNamesRDD = stocksRDD.map(_.symbol).distinct()

    // min and max are eager actions
    implicit val stockOrdering: Ordering[Stock] = Ordering.by(_.price)
    val minMsft = msftRDD.min()

    // sum and reduce are eager actions
    val totalSum = numbersRDD.sum()
    val totalReduce = numbersRDD.reduce(_ + _)

    // Grouping - very expensive; triggers shuffling due to (potentially) changing the partition-key
    val groupedStocksRDD: RDD[(String, Iterable[Stock])] = stocksRDD.groupBy(_.symbol)

    /*
        Partitioning

        Repartitioning is EXPENSIVE. Involves Shuffling.
        Best practice:
          - Partition EARLY, then process that.
          - Size of partition should be between 10-100MB
     */
    val repartitionedStocksRDD = stocksRDD.repartition(30)
    repartitionedStocksRDD
      .toDF()
      .write
      .mode(SaveMode.Overwrite)
      .parquet(target / "stocks30")

    // Coalesce
    // Involves limited shuffling - movement of data across the cluster;  at least N (i.e. 15) partitions stay where they are
    val coalescedRDD = repartitionedStocksRDD.coalesce(numPartitions = 15)
    coalescedRDD
      .toDF()
      .write
      .mode(SaveMode.Overwrite)
      .parquet(target / "stocks15")

    println(target / "stocks15" /# "*.parquet")
  }
}
