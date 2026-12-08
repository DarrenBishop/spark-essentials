# Managing Nulls in Data

```scala mdoc:invisible
import org.apache.spark.sql.{DataFrame, Encoder, Encoders, SaveMode, SparkSession}
import org.apache.spark.sql.expressions.Aggregator
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types._

import common._

val spark = SparkSession.builder()
  .appName("Managing Nulls in Data")
  .getOrCreateLocal()

import spark.implicits._
```

## Objective
 - ### Avoid, overcome and replace nulls and absent data

## Nullables

Remember enforcing schemas when reading?

```scala mdoc:height=8
val carsSchema = StructType(Array(
  StructField("Name", StringType),
  StructField("Miles_per_Gallon", DoubleType),
  StructField("Cylinders", LongType),
  StructField("Displacement", DoubleType),
  StructField("Horsepower", LongType),
  StructField("Weight_in_lbs", LongType),
  StructField("Acceleration", DoubleType),
  StructField("Year", DateType),
  StructField("Origin", StringType)
))

val carsDF = spark.read
  .format("json")
  .schema(carsSchema)
  .load(docs / "cars.json")
```

### Non-nullable columns
 - are NOT a constraint
 - are a marker for Spark to optimise for nulls
 - can lead to exceptions or data errors if broken


### Select the first non-null value
```scala mdoc:invisible
  val moviesDF = spark.read
    .option("inferSchema", "true")
    .json(docs / "movies.json")
```

```scala mdoc
moviesDF
 .select(
  $"Title",
  $"Rotten_Tomatoes_Rating",
  $"IMDB_Rating" * 10,
  coalesce($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10, lit(0))
 )
 .wide()
```

### Checking for NULLs

```scala mdoc:height=5
moviesDF.where($"IMDB_Rating".isNull).five()

moviesDF.where(isnull($"IMDB_Rating")).five()

moviesDF.where(!$"IMDB_Rating".isNull).five()

moviesDF.where(isnotnull($"IMDB_Rating")).five()
```

### Ordering with NULLs

```scala mdoc
moviesDF.orderBy($"IMDB_Rating".desc_nulls_last).five()

moviesDF.orderBy($"IMDB_Rating".desc_nulls_first).five()
```

### Removing NULLs

```scala mdoc
moviesDF.select($"Title", $"IMDB_Rating").na.drop().wide()
```

### Replacing NULLs

> [!NOTE]
> For demonstration, rows with `NULL` for both ratings are filtered-in.
> 
> They are later imputed with a marker (unrealistic) rating value, for
> visibility of the effect i.e. > `100%`:
> ```scala mdoc
> val noRatingFilter = $"IMDB_Rating".isNull and $"Rotten_Tomatoes_Rating".isNull
> ```

```scala mdoc:height=5
moviesDF
 .where(noRatingFilter)
 .na.fill(123, Seq("IMDB_Rating", "Rotten_Tomatoes_Rating"))
 .wide()
 
moviesDF
  .where($"Director".isNull and noRatingFilter)
  .na.fill(Map(
    "Director" -> "Unknown",
    "IMDB_Rating" -> 123,
    "Rotten_Tomatoes_Rating" -> 123,
  ))
  .wide()
```

### Complex Operation

#### `ifnull`

If `col1` is `NULL`, then `col2`; otherwise `col1`

```scala mdoc
val ifNullColumn = "ifnull" := ifnull($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10)
```

> [!TIP]
> This behaves the same as `coalesce`, but with a fixed 2-arg arity.

#### `nvl`

Essentially an alias of `ifnull`: if `col1` is `NULL`, then `col2`; otherwise `col1`

```scala mdoc
val nvlColumn = "nvl" := nvl($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10)
```

#### `nullif`

If `col1` and `col2` are *EQUAL*, then `NULL`; otherwise `col1`

```scala mdoc
val nullIfColumn = "nullif" := nullif($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10)
```

#### `nvl2`

Essentially a tertiary null-check: if `col1` is `NULL`, then `col2`; otherwise `col3`

```scala mdoc
val nvl2Column = "nvl2" := nvl2($"Rotten_Tomatoes_Rating", $"IMDB_Rating" * 10, lit(0.0))
```

#### ...bringing them together

Since Spark 3.5, these operation are available in the `org.apache.spark.sql.functions` package:

```scala mdoc:height=5
moviesDF
  .select(
    $"Title",
    $"IMDB_Rating",
    $"Rotten_Tomatoes_Rating",
    ifNullColumn,
    nvlColumn,
    nullIfColumn,
    nvl2Column,
  )
  .wide()
```

> [!IMPORTANT]
> Prior to Spark 3.5, these operations were only available in Spark SQL via expression strings:
> ```scala mdoc:compile-only
> moviesDF
>   .selectExpr(
>     "Title",
>     "IMDB_Rating",
>     "Rotten_Tomatoes_Rating",
>     "ifnull(Rotten_Tomatoes_Rating, IMDB_Rating * 10) as ifnull",
>     "nvl(Rotten_Tomatoes_Rating, IMDB_Rating * 10) as nvl",
>     "nullif(Rotten_Tomatoes_Rating, IMDB_Rating * 10) as nullif",
>     "nvl2(Rotten_Tomatoes_Rating, IMDB_Rating * 10, 0.0) as nvl2",
>   )
>   .wide()
> ```