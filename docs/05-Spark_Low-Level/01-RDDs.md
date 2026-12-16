# RDDs

```scala mdoc:invisible:reset-object
import org.apache.spark.rdd.RDD
import org.apache.spark.sql.SparkSession

import common._
```

 - Distributed typed collections of JVM objects

> [!IMPORTANT]
> The "first citizens" of Spark: all higher-level APIs reduce to RDDs

## Pros: can be highly optimised
 - partitioning can be controlled
 - order of elements can be controlled
 - order of operations matters for performance

## Cons: hard to work with
 - for complex operations, need to know the internals of Spark
 - poor APIs for quick data processing

For 99% of operations, use the DataFrame/Dataset APIs

## SparkContext

To work with RDDs, we need a handle to the [[SparkContext]]:

```scala mdoc
val spark = SparkSession.builder()
  .appName("RDDs")
  .getOrCreateLocal()

import spark.implicits._

val sc = spark.sparkContext
```

## Creating RDDs

### Parallelize an existing collection x

```scala mdoc:height=10
val numbers = 1 to 1000000

val numbersRDD = sc.parallelize(numbers)

numbersRDD.collect()
```

### Read from files

```scala mdoc:height=10
import scala.io.Source

case class Stock(symbol: String, date: String, price: Double)

def readStocks(filename: String): RDD[Stock] = sc.parallelize {
  Source
    .fromFile(filename)
    .getLines()
    .drop(1)
    .map(_.split(","))
    .map(tokens => Stock(tokens(0), tokens(1), tokens(2).toDouble))
    .toList
}

readStocks(resource / "stocks.csv")
  .collect()
```

Or perhaps the cleaner approach is:

```scala mdoc:height=10
sc.textFile(resource /  "stocks.csv")
  .map(_.split(","))
  .filter(tokens => tokens(0).toUpperCase == tokens(0))
  .map(tokens => Stock(tokens(0), tokens(1), tokens(2).toDouble))
  .collect()
```

### Read a DF, convert to DS, get RDD

```scala mdoc:height=10
spark
  .readCsv(resource /  "stocks.csv")
  .as[Stock]
  .rdd
  .collect()
```

> [!TIP]
> You can also convert the other way i.e. from an RDD to a `DataFrame`:
>
> ```scala mdoc
> numbersRDD.toDF("numbers")
> ```
> 
> Same applies for `Dataset`:
> 
> ```scala mdoc
> numbersRDD.toDS()
> ```
> or
> 
> ```scala mdoc
> spark.createDataset(numbersRDD)
> ```

## RDDs vs ~DataFrames~ Datasets

> [!NOTE]
> ### DataFrame == Dataset[Row]

### In common
 - collection API: `map`, `flatMap`, `filter`, `take`, `reduce`, etc
 - `union`, `count`, `distinct`
 - `groupBy`, `sortBy`

### RDDs over Datasets
 - partition control: `repartition`, `coalesce`, `partitioner`, `zipPartitions`, `mapPartitions`,
 - operation control: `checkpoint`, `isCheckpointed`, `localCheckpoint`, `cache`,
 - storage control: `cache`, `getStorageLevel`, `pesist`,

### Datasets over RDDs
 - `select` and `join`
 - Spark planning/optimization before running code

<p style="font-size:1.5em; font-weight: bold">For 99% of operation, use DataFrame/Dataset APIs</p>

## Takeaways

Turn a regular collection into an RDD

```scala
val sc spark.sparkContext
```

```scala
val numbersRDD = sc.parallelize(regularCollection)
```

Read RDD from file

```scala
sc.textFile("path/to/file").map(...) <-- need to process lines
```

Dataset to RDD

```scala
val stocksRDD = stocksDS.rdd
```

RDD to high-level

```scala
val stocksDF = stocksRDD.toDF("symbol", "date", "price")

val stocksDS = stocksRDD.toDS()
val stocksDS = spark.createDataset(stocksRDD)
```