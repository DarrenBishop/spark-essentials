# Advanced Spark Types

```scala mdoc:invisible
import org.apache.spark.sql.{DataFrame, Encoder, Encoders, SaveMode, SparkSession}
import org.apache.spark.sql.expressions.Aggregator
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
  .appName("Complex Data Types")
  //.legacyDates()
  .getOrCreateLocal()

import spark.implicits._

val moviesDF = spark.read
  .option("inferSchema", "true")
  .json(docs / "movies.json")
```

## Objective
 - ### Systematically explore advanced Spark data types: dates, structs, arrays

## Dates

### `to_date`

```scala mdoc
val moviesWithReleaseDateDF = moviesDF
  .select(
    $"Title",
    "Actual_Release" := to_date($"Release_Date", "dd-MMM-yy")
  )
```

The following succeeds, only while it sees (processes) compliant data
i.e. the first `20` rows (by default for `.wide()`) contains valid-formatted
dates:

```scala mdoc
moviesWithReleaseDateDF.wide(10)
```

We can force Spark to see invalid data to force the error:

```scala mdoc:crash
moviesWithReleaseDateDF
  .select("*")
  .where($"Actual_Release".isNull)
  .wide()
```

### `try_to_date`

`try_to_date` will _impute_ `NULL` where the date cannot be parsed with the given format:

```scala mdoc:nest
val moviesWithReleaseDateDF = moviesDF
  .select(
    $"Title",
    "Actual_Release" := try_to_date($"Release_Date", "dd-MMM-yy")
  )

moviesWithReleaseDateDF
  .select("*")
  .where($"Actual_Release".isNull)
  .wide()
```

### `current_date` i.e. *Today*

```scala mdoc:nest
val today = "Today" := current_date()
```

### `current_timestamp` i.e. *Right Now*
```scala mdoc
val rightNow = "Right_Now" := current_timestamp()
```

### `date_` math

### `date_diff`

```scala mdoc
val movieAge = "Movie_Age (Years)" := date_diff($"Today", $"Actual_Release") / 365
```

> [!NOTE]
> There are other `date_` math functions e.g. `date_add`, `date_sub`, etc

### ...bringing them together 

```scala mdoc
moviesWithReleaseDateDF
  .select($"*", today, rightNow, movieAge)
  .wide()
```

> [!NOTE]
> As originally expressed in the course material:
> ```scala mdoc
> moviesWithReleaseDateDF
>    .withColumn("Today", current_date()) // Today
>    .withColumn("Right_Now", current_timestamp()) // This second
>    .withColumn("Movie_Age (Years)", date_diff($"Today", $"Actual_Release") / 365) // date_add, date_sub
>    .wide()
> ```

## Structures

> [!IMPORTANT]
> Structures are tuples over multiple values

### 1. With Column Operators

```scala mdoc
moviesDF
  .select($"Title", "Profit" := struct($"US_Gross", $"Worldwide_Gross"))
  //.select($"Title", "US_Profit" := $"Profit".getField("US_Gross"))
  .select($"Title", "US_Profit" := $"Profit.US_Gross")
  .wide()
```

### 2. With Expression Strings

```scala mdoc
moviesDF
  .selectExpr("Title", "(US_Gross, Worldwide_Gross) as Profit")
  .selectExpr("Title", "Profit.US_Gross as US_Profit")
  .wide()
```

## Arrays

### Creating  ARRAY columns with `split`

```scala mdoc
val moviesWithTitleWordsDF = moviesDF
  .select(
    $"Title",
    "Title_Words" := split($"Title", " |,") // ARRAY of strings, split by ` ` or `,`
 )
```

### Processing ARRAY columns with `size`, `array_contains`, etc

```scala mdoc
moviesWithTitleWordsDF
  .select(
    $"Title",
    expr("Title_Words[0]"),
    size(expr("Title_Words")),
    array_contains($"Title_Words", "Love")
  )
  .wide()
```
