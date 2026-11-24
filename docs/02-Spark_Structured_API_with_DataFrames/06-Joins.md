# Joins
```scala mdoc:invisible
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
    .appName("Joins")
    .getOrCreateLocal()

import spark.implicits._
```

## Combine data from multiple `DataFrame`s

 - one (or more) columns from table-1 (left) is compared with one (or more) columns from table-2 (right)
 - if the condition passes, rows re combined
 - non-matching rows are discarded

> [!WARNING]
> Joins are *wide-transformations* (read: **expensive!**)


## Guitars, Guitarists & Bands

1. Load some guitars
   ```scala mdoc
   val guitarsDF = spark.read
     .option("inferSchema", "true")
     .json("path/to/guitars.json")
   ```
1. Load some guitar players
   ```scala mdoc
   val guitaristsDF = spark.read
     .option("inferSchema", "true")
     .json("path/to/guitarPlayers.json")
   ``` 
1. Load some bands
   ```scala mdoc
   val bandsDF = spark.read
     .option("inferSchema", "true")
     .json("path/to/bands.json")
   ```
## Joins

### Join Condition
This is simply a column expressing a condition over the two sides

```scala mdoc
val joinCondition = guitaristsDF.col("band") === bandsDF.col("id")
```

### Inner Join
```scala mdoc
guitaristsDF
  .join(bandsDF, joinCondition, "inner")
  .five()
```

### Outer Join

#### Left Outer Join

> [!IMPORTANT]
> Everything in the inner join + all the rows in the LEFT table/DF (receiver of the `.join()` call),
> with `NULL`s inserted where the data is missing

```scala mdoc
guitaristsDF
  .join(bandsDF, joinCondition, "left_outer")
  .five()
```

#### Right Outer Join

> [!IMPORTANT]
> Everything in the inner join + all the rows in the RIGHT table/DF(parameter to the `.join()` call),
> with `NULL`s inserted where the data is missing

```scala mdoc
guitaristsDF
  .join(bandsDF, joinCondition, "right_outer")
  .five()
```

#### (Full) Outer join

> [!IMPORTANT]
> Everything in the inner join + all the rows in the BOTH table/DF,
> with `NULL`s inserted where the data is missing

```scala mdoc
guitaristsDF
  .join(bandsDF, joinCondition, "outer")
  .five()
```

### Semi Join

### Left Semi Join

> [!IMPORTANT]
> Everything in the left table/DF for which there IS a row in the other (right) table/DF satisfying the condition

```scala mdoc
 guitaristsDF
   .join(bandsDF, joinCondition, "left_semi")
   .five()
```

### Anti Join

### Left Anti Join

> [!IMPORTANT]
> Everything in the left table/DF for which there IS NO row in the other (right) table/DF satisfying the condition

```scala mdoc
guitaristsDF
  .join(bandsDF, joinCondition, "left_anti")
  .five()
```

## Things to bear in mind

### Ambiguous columns from joined tables/DFs

```scala mdoc:crash
guitaristsDF
  .join(bandsDF, joinCondition)
  .select("id", "band")
  .five()
```

This fails because there are two `id` columns - one from either side of the join - and Spark
does not know which one to select...

### Remedies

We introduce some convenience syntax for renaming columns in a `Dataset[T]`:

```scala
implicit class DatasetOps[T](val ds: Dataset[T]) extends AnyVal {
  def apply(renames: Map[String, String]): DataFrame =
    ds.withColumnsRenamed(renames)
  def apply(rename: (String, String), more: (String, String)*): DataFrame =
    apply((rename +: more).toMap)
}
```

#### Option 1: rename the column(s) on which to join

```scala mdoc
guitaristsDF
  //.join(bandsDF.withColumnRenamed("id", "band"), "band")
  .join(
    bandsDF("id" -> "band"), // using new syntax
    "band"
  )
  .select("id", "band")
  .five()
```

#### Option 2: drop the duplicated column

```scala mdoc
guitaristsDF
  .join(bandsDF, joinCondition)
  .drop(
    bandsDF("id") // using new syntax
  )
  .five()
```

#### Option 3: rename the offending column and keep the data

```scala mdoc
//val bandsModDF = bandsDF.withColumnRenamed("id", "bandId")
val bandsModDF = bandsDF("id" -> "bandId") // using new syntax

guitaristsDF
  .join(
    bandsModDF,
    guitaristsDF("band") === bandsModDF("bandId") // using new syntax
  )
  .five()
```

## A look ahead: Complex Types

A guitarist has an _array_ of guitars (given by `id`); we can both rename the guitar `id` column,
and join on the condition that there is a guitar in the guitarist's array of guitars

```scala mdoc
guitaristsDF
  .join(guitarsDF("id" -> "guitarId"), expr("array_contains(guitars, guitarId)"))
  .five()
```
