# Working with Spark Types

```scala mdoc:invisible
import org.apache.spark.sql.{Encoder, Encoders, SaveMode, SparkSession}
import org.apache.spark.sql.expressions.Aggregator
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
  .appName("Spark Types")
  .getOrCreateLocal()

import spark.implicits._

val moviesDF = spark.read
  .json(docs / "movies.json")
```

## Literal Columns with `lit`

```scala mdoc
moviesDF
  .select($"Title", "plain_value" := lit(47))
  .five()
```

## Boolean Columns

### Creating Filters Clauses

A `Boolean` column can be used as _where_ / _filter_ clause:

```scala mdoc:nest
val dramasFilter = $$"Major_Genre" equalTo "Drama"
```

This is the same, but using an operator syntax:

```scala mdoc:nest
val dramaFilter = $"Major_Genre" === "Drama"
```

This too is the same, but `null`-safe:

```scala mdoc:nest
val dramasFilter = $"Major_Genre" <=> "Drama"
```
... here `null`-safe means treating the `null` values as _falsey_,
_empty_ or _zero-0_.

#### Composing Filter Clauses

Combine `Boolean` columns with logical operators to create more
complex filter clauses:

```scala mdoc
val goodRatingFilter = $$"IMDB_Rating" > 7.0
val preferredFilter = dramasFilter and goodRatingFilter
```

### Applying Filter Clauses

The following demonstrates that there are multiple ways of filtering.

You can filter with the filter-clause:

```scala mdoc
moviesDF
.select($"Title", $"Major_Genre", $"IMDB_Rating")
.where(preferredFilter)
.five(truncate = false)
```

Or you can filter on a `Boolean` column: 
```scala mdoc
val moviesWithGoodMovieDF = moviesDF
.select(
  $"Title",
  $"Major_Genre",
  $"IMDB_Rating",
  "good_movie" := preferredFilter
)

moviesWithGoodMovieDF
  //.where($"good_movie" === true)
  .where($"good_movie")
  .five(truncate = false)

moviesWithGoodMovieDF
  //.where($"good_movie" =!= true)
  .where(! $"good_movie")
  .five(truncate = false)
```

## Number Columns

### Math Operators

```scala mdoc
val moviesAverageRatingDF = moviesDF
  .select(
    $"Title", 
    $$"Rotten_Tomatoes_Rating", 
    $$"IMDB_Rating",
    "Average_Rating" := ($$"Rotten_Tomatoes_Rating" / 10.0 + $$"IMDB_Rating") / 2.0
  )

moviesAverageRatingDF.show(truncate = false)
```


### Pearson's Correlation

This is a number between `1.0` and `-1.0`, giving a measure of how related two variables are:
 - `1.0` shows a perfect relationship
 - `-1.0` shows a perfect inverse-relationship
 - `0.0` shows the variables are unrelated

> [!IMPORTANT]
> `corr` is an ACTION

```scala mdoc
println(moviesDF.stat.corr("Rotten_Tomatoes_Rating", "IMDB_Rating"))
```

## String Columns
```scala mdoc:invisible
val carsDF = spark.read
  .json(docs / "cars.json")
```

### Capitalisation: `initcap`, `lower`, `upper`, etc

```scala mdoc
carsDF.select($"Name", initcap($"Name")).fiveW()
```

### `contains`

```scala mdoc
carsDF.select("*").where($"Name" contains "volkswagen").wide(10)
```

### Regular Expressions

Note that the previous example did not include cars with `"vw"` in the name;
we define this _RegEx_ string to support that:

```scala mdoc
val volkswagenRE = "volkswagen|vw"
```

#### `regexp_extract`

To include `"volkswagen"` and `"vw"`, we cn use _regular expressions_:

```scala mdoc
val volkswagenCarsDF = carsDF.select(
    $"Name",
    "regexp_extract" := regexp_extract($"Name", volkswagenRE, 0)
  )
  .where($"regexp_extract" =!= "")
  .drop($"regexp_extract")
  
volkswagenCarsDF.wide(10)
```

> [!NOTE]
> This can be simplified to:
> ```scala mdoc
> carsDF.select($"Name")
>   .where(regexp_extract($"Name", volkswagenRE, 0) =!= "")
> ```

#### `regexp_replace`

```scala mdoc
volkswagenCarsDF
  .select(
    $"Name",
    "regexp_replace" := regexp_replace($"Name", volkswagenRE, "People's Car")
  )
  .wide(10)
```
