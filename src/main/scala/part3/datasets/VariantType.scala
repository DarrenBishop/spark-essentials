package part3.datasets

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

import common._

object VariantType {

  val spark = SparkSession.builder()
    .appName("Variant Type")
    .legacyDates()
    .getOrCreateLocal()

  import spark.implicits._

  def main(args: Array[String]): Unit = {

    val jsonDF = List(
      """{"name": "Alice", "age": 30, "address": {"city": "NYC", "zip": 12345}}""",
      """{"name": "Bob", "age": 25, "skills": ["Scala", "Apache Spark"]}""",
      """{"name": "Charlie", "age": 40, "address": {"city": "SF"}}""",
    ).toDF()

    val variantDF = jsonDF.select("data" := parse_json($"value"))

    variantDF.printSchema()

    val extractedDF = variantDF
      .select(
        "name" := variant_get($"data", "$.name", "string"),
        "age" := variant_get($"data", "$.age", "int"),
        "city" := variant_get($"data", "$.address.city", "string"),
      )

    extractedDF.wide()

    val schemaDF = variantDF.select(schema_of_variant($"data"))

    schemaDF.wide()
  }
}
