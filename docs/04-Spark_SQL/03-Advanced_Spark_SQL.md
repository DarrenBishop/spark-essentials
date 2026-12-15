# Advanced Spark SQL

```scala mdoc:invisible:reset-object
import org.apache.spark.sql.{SaveMode, SparkSession}
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
  .appName("Advanced Spark SQL")
  .config("spark.sql.warehouse.dir", target / "warehouse")
  .getOrCreateLocal()

import spark.implicits._

val carsDF = spark.read.json(res / "cars.json")

carsDF.createOrReplaceTempView("cars")

val moviesDF = spark.read.json(resource / "movies.json")

moviesDF.createOrReplaceTempView("movies")
```

## Spark 4.0+ New Features

### ANSI Mode

 - Division by zero - throws error
 - Invalid casts - throws error
 - Arithmetic overflow - throws error

### Pipe Syntax

Previously, the following linear/imperative style DataFrame API usage
would have been desirable but difficult to replicate in SQL:

```scala mdoc
moviesDF
  .where($"IMDB_Rating" > 8.0)
  .select($"Title", $"IMDB_Rating")
  .orderBy($"IMDB_Rating".desc)
  .limit(10)
  .fiveW()
```

The _Pipe Syntax_ now supports a similar imperative style, yet more
reminiscent of terminal shell text processing:

```scala mdoc
spark.sql(
  """
    |SELECT * FROM movies
    ||> WHERE IMDB_Rating > 8.0
    ||> SELECT Title, IMDB_Rating
    ||>ORDER BY IMDB_Rating DESC
    ||> LIMIT 10
    |""".stripMargin
  )
  .fiveW()
```

### UDFs

#### Spark SQL UDFs

Define the lambda and wrap it as an UDF, as [before][UDF]:

```scala mdoc
val brand = (name: String) => name.split(' ').head.capitalize

val brandUDF = udf(brand)
```

Now register it as a Spark SQL UDF:

```scala mdoc
spark.udf.register("brand", brandUDF)
```

> [!TIP]
> The previous two steps can be collapsed into one; since Spark v1.3,
> the UDF wrapping is automatic:
> 
> ```scala mdoc
> spark.udf.register("brand", brand)
> ```

Then apply it:

```scala mdoc
spark.sql(
    sql"""
      |SELECT brand(Name) FROM cars
      |"""
  )
  .fiveW()
```

#### Pure SQL UDFs

Create a function:

```scala mdoc
spark.sql(
  sql"""
        |CREATE OR REPLACE FUNCTION lbs_to_kgs(lbs DOUBLE) RETURNS DOUBLE
        |RETURN lbs / 2.2
        |""")
```

> [!TIP]
> `CREATE OR REPLACE` is used to enable Mdoc to recompile and run the code; Spark chokes without it: 
>
> ```scala mdoc:crash
> spark.sql(
>   sql"""
>      |CREATE OR REPLACE FUNCTION lbs_to_kgs(lbs DOUBLE) RETURNS DOUBLE
>      |RETURN lbs / 2.2
>      |"""
> )
> ```

Then apply it:

```scala mdoc
spark
  .sql("SELECT Name, lbs_to_kgs(Weight_in_lbs) FROM cars")
  .fiveW()
```

### Session Variables

```scala mdoc
spark.sql("DECLARE OR REPLACE min_rating = 7.0")

spark.sql(
    sql"""
       |SELECT Title, IMDB_Rating FROM movies
       |WHERE IMDB_Rating > min_rating
       |ORDER BY IMDB_Rating ASC
       |"""
  )
  .fiveW()
```

Variables can be changed to alter the results of subsequent queries:

```scala mdoc
spark.sql("SET VARIABLE min_rating = 8.0")

spark.sql(
    sql"""
       |SELECT Title, IMDB_Rating FROM movies
       |WHERE IMDB_Rating > min_rating
       |ORDER BY IMDB_Rating ASC
       |"""
  )
  .fiveW()
```

### Recursion

#### Use-Case: Generate Numbers e.g. 1 to 10

##### Scala Recap

In Scala, we can implement recursion with the _aux function_ pattern:

```scala mdoc
def generateNumbers(n: Int): List[Int] = {
  def aux(i: Int): List[Int] =
    if (i >= n) Nil
    else i :: aux(i + 1)
  aux(1)
}

generateNumbers(10)
```

##### Spark SQL

```scala mdoc
val numbersDF = spark.sql(
  """
    |WITH RECURSIVE numbers AS (
    |  SELECT 1 as n
    |  UNION ALL
    |  SELECT n + 1 FROM numbers WHERE n < 10
    |)
    |SELECT * FROM numbers
    |""".stripMargin
)

numbersDF.show()
```

#### Use-Case: Preferred Dates

```scala mdoc
val myPreferredDatesDF = spark.sql(
  """
    |WITH RECURSIVE date_range AS (
    |  SELECT DATE '2026-05-13' as dt
    |  UNION ALL
    |  SELECT dt + INTERVAL 1 DAY FROM date_range WHERE dt < DATE '2026-06-02'
    |)
    |SELECT * FROM date_range
    |""".stripMargin
  )

myPreferredDatesDF.show()
```

#### Use-Case: Fibonacci

```scala mdoc
val fibDF = spark.sql(
  """
    |WITH RECURSIVE fib AS (
    |  SELECT  1 as n, CAST(0 AS BIGINT) AS a, CAST(1 AS BIGINT) AS b
    |  UNION ALL
    |  SELECT n + 1, b, a + b FROM fib WHERE n < 15
    |)
    |SELECT * FROM fib
    |""".stripMargin
  )

fibDF.show()
```
