# Type-Safe Processing Datasets

`Dataset`s are typed `DataFrame`s: a distributed collection of JVM
objects.

Most useful when:

 - we want to maintain type information
 - we want clean and concise code
 - our filters and transformations are hard to express in DF or SQL

Avoid when:

 - performance is critical: Spark can't optimise transformations

```scala mdoc:invisible:reset-object
import org.apache.spark.sql.{Encoder, Encoders, SparkSession}
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
  .appName("Type-Safe Processing Datasets")
  .getOrCreateLocal()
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

## Convert a `DataFrame` to a `Dataset` of a _complex-type_

### 1. Define your data-type i.e. case-class

```scala mdoc
import java.sql.Date

case class Car(
  Name: String,
  Miles_per_Gallon: Option[Double],
  Cylinders: Long,
  Displacement: Double,
  Horsepower: Option[Long],
  Weight_in_lbs: Long,
  Acceleration: Double,
  Year: Date,
  Origin: String
)
```

### 2. Read the DataFrame e.g. from the file, table, etc

```scala mdoc:invisible
import spark.implicits.StringToColumn
```

```scala mdoc
val carsDF = spark.read
  .json(docs / "cars.json")
  .withColumn("Year", to_date($"Year", "yyyy-MM-dd"))

carsDF.wide()
```

### 3. Define or import an encoder

The following would be sufficient for a case-class:

```scala mdoc:height=8
implicit val carEncoder: Encoder[Car] = Encoders.product[Car]
```

However, the API provides that convenience built-in:

```scala mdoc
import spark.implicits._
```

### 4. Convert the DataFrame to a Dataset

```scala mdoc
val carsDS = carsDF.as[Car]
```

### Dataset collection functions: map, flatMap, fold, reduce, for comprehensions, etc

```scala mdoc
carsDS
  .map(car => car.Name.toUpperCase)
  .wide()
```

## Joining & Grouping Datasets

> [!WARNING]
> Joins and groups are **WIDE** transformations; they will involve a shuffle

We will use the `guitar`+`player`+`band` ensemble to demonstrate
Dataset joins.

### Join

#### 1. Define your data-types i.e. case-classes

```scala mdoc
case class Guitar(id: Long, model: String, make: String, guitarType: String)
case class GuitarPlayer(id: Long, name: String, guitars: Seq[Long], band: Long)
case class GuitarBand(id: Long, name: String, hometown: String, year: Long)
```

#### 2. Read the DataFrame e.g. from the file, table, etc

```scala mdoc
val guitarsDF = spark.read
  .json(docs / "guitars.json", true)

val guitarPlayersDF = spark.read
  .json(docs / "guitarPlayers.json", true)

val guitarBandsDF = spark.read
  .json(docs / "bands.json", true)
```

#### 3. Define or import an encoder

The following would be sufficient for the case-classes, but are not needed,
thanks to `import spark.implicits._`:

```scala mdoc:nest
//implicit val guitarsEncoder: Encoder[Guitar] = Encoders.product[Guitar]
//implicit val guitarPlayersEncoder: Encoder[GuitarPlayer] = Encoders.product[GuitarPlayer]
//implicit val guitarBandsEncoder: Encoder[GuitarBand] = Encoders.product[GuitarBand]
```

#### 4. Convert the DataFrames to a Datasets

```scala mdoc
val guitarsDS = guitarsDF.as[Guitar]

guitarsDS.wide()

val guitarPlayersDS = guitarPlayersDF.as[GuitarPlayer]

guitarPlayersDS.wide()

val guitarBandsDS = guitarBandsDF.as[GuitarBand]
guitarBandsDS.wide()
```

#### ...bringing them together

```scala mdoc
guitarPlayersDS
  .joinWith(guitarBandsDS, $"band" === guitarBandsDS("id"))
  .wide()
```

### Group

Count cars by `Origin` (i.e. country/region):

```scala mdoc
val carsGroupedByOrigin = carsDS
  .groupByKey(_.Origin)
  .count()

carsGroupedByOrigin.wide()
```
