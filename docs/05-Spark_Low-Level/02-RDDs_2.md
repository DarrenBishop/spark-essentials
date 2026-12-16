# RDDs Part 2

```scala mdoc:invisible:reset-object
import scala.io.Source

import org.apache.spark.rdd.RDD
import org.apache.spark.sql.{SaveMode, SparkSession}

import common._

val spark = SparkSession.builder()
  .appName("RDDs Part 2")
  .getOrCreateLocal()

import spark.implicits._

val sc = spark.sparkContext

val numbersRDD = sc.parallelize(1 to 10)

case class Stock(symbol: String, date: String, price: Double)

val stocksRDD = spark
  .readCsv(resource / "stocks.csv")
  .as[Stock]
  .rdd
```

## RDD Transformation & Actions

Transformations produce other RDDs; actions result in Unit or some
other computed _non-RDD_ value.

### `filter` is a lazy transformation

```scala mdoc
val msftRDD = stocksRDD.filter(_.symbol == "MSFT")
```

### `count` is an eager action

```scala mdoc
msftRDD.count()
```

### `map` and `distinct` are also lazy transformations

```scala mdoc
val companyNamesRDD = stocksRDD.map(_.symbol).distinct()
```

### `min` and `max` are eager actions

```scala mdoc
implicit val stockOrdering: Ordering[Stock] = Ordering.by(_.price)

val minMsft = msftRDD.min()
```

### `sum` and `reduce` are eager actions

```scala mdoc
val totalSum = numbersRDD.sum()
val totalReduce = numbersRDD.reduce(_ * _)
```

### Grouping

> [!WARNING]
> Grouping is very expensive; it triggers shuffling due to (typically)
> changing the partition-key of the data


```scala mdoc
val groupedStocksRDD: RDD[(String, Iterable[Stock])] = stocksRDD.groupBy(_.symbol)
```

### Partitioning

> [!WARNING]
> Repartitioning is EXPENSIVE. Involves Shuffling.
> Best practice:
>   - Partition EARLY, then process that.
>   - Size of partition should be between 10-100MB

```scala mdoc
val repartitionedStocksRDD = stocksRDD.repartition(30)
repartitionedStocksRDD
  .toDF()
  .write
  .mode(SaveMode.Overwrite)
  .parquet(target / "stocks30")
  
target / "stocks30" /# "*.parquet"
```

### Coalesce

> [!IMPORTANT]
> Involves limited shuffling ie. movement of data across the cluster, 
> however at least `numPartitions` (i.e. 15) partitions stay where they are

```scala mdoc
val coalescedRDD = repartitionedStocksRDD.coalesce(numPartitions = 15)
coalescedRDD
  .toDF()
  .write
  .mode(SaveMode.Overwrite)
  .parquet(target / "stocks15")
  
target / "stocks15" /# "*.parquet"
```
