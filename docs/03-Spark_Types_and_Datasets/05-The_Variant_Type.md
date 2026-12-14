# The Variant Type

```scala mdoc:invisible:reset-object
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
  .appName("Variant Type")
  .getOrCreateLocal()

import spark.implicits._
```

- Semi-structured data rows, with a wide range of fields 
- Useful for changing/evolving schema
- Much faster to work with than JSON

## Data Injection

### `parse_json`

Given partially-structured `String` data that conforms to JSON, rather
than fallback to regexp and pattern matching over the whole payload,
we can convert the payload to JSON using `parse_json`, and utilise
_that_ variant type for traversal.

> [!NOTE]
> We create some semi-structured data locally, for simplicity, and
> transform that into a _variant_ dataframe:
> 
> ```scala mdoc
> val jsonDF = List(
>   """{"name": "Alice", "age": 30, "address": {"city": 1234, "zip": 12345}}""",
>   """{"name": "Bob", "age": 25, "skills": ["Scala", "Apache Spark"]}""",
>   """{"name": "Charlie", "age": 40, "address": {"city": "SF"}}""",
> ).toDF()
> 
> val variantDF = jsonDF.select("data" := parse_json($"value"))
> 
> variantDF.printSchema()
> ```

## Data Extraction

### `variant_get`

This is useful when you know fields are not uniformly present i.e. the
unstructuredness of semi-structured data; if absent, it produces `NULL`:

```scala mdoc:crash:height=10
val extractedDF = variantDF
  .select(
    "name" := variant_get($"data", "$.name", "int"),
    "age" := variant_get($"data", "$.age", "int"),
    "city" := variant_get($"data", "$.address.city", "string"),
  )
extractedDF.wide()
```

> [!WARNING]
> If the field is present but the type of the value is not uniform, `variant_get`
> will throw for the non-conforming type!

### `try_variant_get`

When a field has different types over the dataset, use `try_variant_get`,
which produces `NULL` instead of throwing:

```scala mdoc:nest
val extractedDF = variantDF
  .select(
    "name" := variant_get($"data", "$.name", "string"),
    "age" := variant_get($"data", "$.age", "int"),
    "city" := try_variant_get($"data", "$.address.city", "string"),
  )
extractedDF.wide()
```

## Variant Schema Inspection

### `schema_of_variant`

```scala mdoc
val schemaDF = variantDF.select(schema_of_variant($"data"))

schemaDF.wide()
```
