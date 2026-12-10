# Type-Safe Processing Datasets

`Dataset`s are typed `DataFrame`s: a distributed collection of JVM
objects.

Most useful when:

 - we want to maintain type information
 - we want clean and concise code
 - our filters and transformations are hard to express in DF or SQL

Avoid when:

 - performance is critical: Spark can't optimise transformations

```scala mdoc:invisible
import org.apache.spark.sql.{Encoder, Encoders, SparkSession}

import common._

val spark = SparkSession.builder()
  .appName("Type-Safe Processing Datasets")
  .getOrCreateLocal()

//import spark.implicits._
```

```scala mdoc
val numbersDF = spark
  .readCsv(docs / "numbers.csv")

numbersDF.printSchema()
```

## Convert a `DataFrame` (i.e. `Dataset[Row]`) to a `Dataset[Int]`

```scala mdoc
implicit val intEncoder: Encoder[Int] = Encoders.scalaInt

val numbersDS =  numbersDF.as[Int]
```

### Dataset collection functions

```scala mdoc
numbersDS
  .filter(_ < 100)
  //.show()
```
