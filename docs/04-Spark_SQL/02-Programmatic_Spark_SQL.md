# Programmatic Spark SQL

```scala mdoc:invisible:reset-object
import org.apache.spark.sql.{SaveMode, SparkSession}
import org.apache.spark.sql.functions._

import common._

val spark = SparkSession.builder()
  .appName("Spark SQL")
  .config("spark.sql.warehouse.dir", target / "warehouse")
  .getOrCreateLocal()

import spark.implicits._
```

## `DataFrame` API Recap

```scala mdoc:height=10
val carsDF = spark.read
  .json(docs / "cars.json")

carsDF
  .select($"Name")
  .where($"Origin" === "USA")
  .fiveW()
```

## Register and use`DataFrame` as a Spark SQL Table

```scala mdoc
carsDF.createOrReplaceTempView("cars")

spark
  .sql("select Name from cars where Origin = 'USA'")
  .fiveW()
```

### We can run any SQL statement

```scala mdoc
spark.sql("create database if not exists rtjvm")

spark.showSchemaLocation("rtjvm")

spark.sql("use rtjvm")

spark.sql("show databases").wide()
```

## Transfer tables from a DB to Spark SQL

```scala mdoc
val employeesDF = spark.read.table(table"employees")

employeesDF.write
  .mode(SaveMode.Overwrite)
  .saveAsTable("employees")
```
### Read a DF from the warehouse

```scala mdoc
spark.read.table("employees").wide()
spark.read.table("employees": Table).wide()
```
