# User Defined Functions (UDFs)

```scala mdoc:invisible
import org.apache.spark.sql.SparkSession

import common._

val spark = SparkSession.builder()
  .appName("UDFs")
  .getOrCreateLocal()

import spark.implicits._

val moviesDF = spark.read
  .json(docs / "movies.json")
```

## Defining a UDF

> [!NOTE]
> User defined functions provide custom logic whenever DataFrames API is not enough

### Basic

1. Create a Scala function (i.e. a lambda)
    ```scala mdoc
    val countWords = (text: String) => text.split("\\s+").length
    ```

1. Register the UDF
    ```scala mdoc
    import org.apache.spark.sql.functions.udf
   
    val countWordsUDF = udf(countWords)
    ```

1. Use the UDF as a normal Spark function
   ```scala mdoc
   moviesDF
     .select(
       $"Title",
       countWordsUDF("Title_Words" := $"Title")
     )
     .five(truncate = false)
   ```

### Multiple Arguments

> [!NOTE]
> Can run on multiple columns - same steps, just multi-arg Scala functions

> [!WARNING]
> Scala 2 does not support vararg lambdas!
>
> Spark can use _methods_, but be careful with the receiver (`this` object),
> as it can lead to serialization issues
```scala mdoc:invisible
val carsDF = spark.read
  .json(docs / "cars.json")
```

1. Create the Scala function
   ```scala mdoc
   val carCategory = (weight: Long, cylinders: Long) => {
     if (weight >= 4000 || cylinders >= 8) "Heavy"
     else if (weight >= 3000 || cylinders >= 6) "Medium"
     else "Light"
   }
   ```

1. Register the UDF
    ```scala mdoc
    val carCategoryUDF = udf(carCategory)
    ```

1. Use the UDF as a normal Spark function
    ```scala mdoc
    carsDF
      .select(
        $"Name",
        $"Weight_in_lbs",
        $"Cylinders",
        "Category" := carCategoryUDF($"Weight_in_lbs", $"Cylinders")
      )
      .show(30, truncate = false)
    ```
