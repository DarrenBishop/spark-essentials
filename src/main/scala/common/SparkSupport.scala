package common

import java.net.NetworkInterface
import scala.jdk.CollectionConverters._
import org.apache.spark.sql.{Column, DataFrame, DataFrameReader, Dataset, SaveMode, SparkSession}
import org.apache.spark.sql.functions.col

import java.nio.file.Path
import scala.language.implicitConversions

trait SparkSupport { _: Singleton =>
  import SparkSupport._

  /** Current non-loopback, site-local IPv4 (192.168.x / 10.x / 172.16–31.x).
   * Recomputed on every call, so it tracks DHCP. Falls back to loopback when
   * nothing suitable is found (e.g. offline). */
  def siteLocalIPv4(): String =
    NetworkInterface.getNetworkInterfaces.asScala
      .filter { ni => ni.isUp && !ni.isLoopback && !ni.isPointToPoint && !ni.isVirtual }
      .toList
      .sortBy { ni => if (ni.getName.startsWith("en")) 0 else 1 } // prefer physical NICs
      .flatMap(_.getInetAddresses.asScala.filter(_.isSiteLocalAddress))
      .collectFirst(_.getHostAddress)
      .getOrElse("127.0.0.1")

  lazy val host: String = siteLocalIPv4()

  implicit def toSparkSessionBuilderOps(builder: SparkSession.Builder): SparkSessionBuilderOps = SparkSessionBuilderOps(builder)

  implicit def toSparkSessionOps(session: SparkSession): SparkSessionOps = SparkSessionOps(session)

  implicit def toDataFrameReaderOps(reader: DataFrameReader): DataFrameReaderOps = DataFrameReaderOps(reader)

  implicit def toDatasetOps[T](ds: Dataset[T]): DatasetOps[T] = DatasetOps(ds)

  implicit def toDatasetShowOps[T](ds: Dataset[T]): DatasetShowOps[T] = DatasetShowOps(ds)
}

object SparkSupport {

  case class SparkSessionBuilderOps(builder: SparkSession.Builder) {
    def legacyDates(): SparkSession.Builder = builder
      .config("spark.sql.legacy.timeParserPolicy", "LEGACY")

    def getOrCreateLocal(): SparkSession = builder
      .config("spark.master", "local[*]")
      .config("spark.driver.bindAddress", host)
      .config("spark.driver.host", host)
      .getOrCreate()
  }

  case class SparkSessionOps(session: SparkSession) {

    def readCsv(path: Path, header: Boolean = true, inferSchema: Boolean = true, sep: String = ",", nullValue: String = ""): DataFrame =
      session.read.csv(path, header, inferSchema, sep, nullValue)

    def readJson(path: Path, inferSchema: Boolean = true): DataFrame =
      session.read.json(path, inferSchema)

    def readTable(table: Table): DataFrame = session.read.table(table.name)

    def getSchemaLocation(database: String): String = {
      import org.apache.spark.sql.functions.column

      session.sql(s"describe database extended $database")
        .select(column("info_value"))
        .where(column("info_name") === "Location")
        .first().get(0).toString
    }

    def showSchemaLocation(databases: String*): Unit = {
      val len = databases.map(_.length).max
      val pattern = s"\t%-${len}s: %s"
      "Schema Locations\n" := databases.foreach(db => println(pattern.format(db, getSchemaLocation(db))))
    }

    def transferToTable(dfs: (String, DataFrame)*): Unit = {
      dfs.foreach { transfer =>
        val (table, df) = transfer

        try {
          df.write.mode(SaveMode.Overwrite).saveAsTable(table)
          df.createOrReplaceTempView(table)
        }
        catch {
          case _: Throwable =>
            println(s"Could not transfer $table; possibly already transferred?")
            try {
              df.createOrReplaceTempView(table)
              session.sql(s"select * from $table limit 10").first()
              println(s"Yep, already transferred.")
            }
            catch {
              case _: Throwable =>
                println(s"Nope, something went really wrong with $table!")
            }
        }
      }
    }

    def transferTables(tables: String*): Unit = transferToTable(tables.map { table => table ->  session.read.table(table: Table) }: _*)
  }

  case class DataFrameReaderOps(reader: DataFrameReader) {

    private def report[R](block: => R)(implicit call: Caller): R = {
      call.invoked(fn => println(s"Read via extension method: $fn"))
      block
    }

    def csv(path: Path, header: Boolean = true, inferSchema: Boolean = true, sep: String = ", ", nullValue: String = "")(implicit call: Caller): DataFrame = report {
      reader
        .option("header", header)
        .option("inferSchema", inferSchema)
        .option("sep", sep)
        .option("nullValue", nullValue)
        .csv(path)
    }

    def json(path: Path, inferSchema: Boolean = true)(implicit call: Caller): DataFrame = report {
      reader
        .option("inferSchema", inferSchema)
        .json(path)
    }

    def table(table: Table)(implicit call: Caller): DataFrame = report {
      println("Reading from Postgres...")
      reader
        .format("jdbc")
        .option("driver", DB.driver)
        .option("url", DB.url)
        .option("user", DB.user)
        .option("password", DB.password)
        .option("dbtable", s"public.${table.name}")
        .load()
    }
  }

  object Columns {
    trait Spec {
      def column: Column
    }
    case class Simple(name: String) extends Spec {
      val column: Column = col(name)
    }
    case class Literal(column: Column) extends Spec
  }
  implicit def stringToColumnSpec(name: String): Columns.Spec = Columns.Simple(name)
  implicit def columnToColumnSpec(column: Column): Columns.Spec = Columns.Literal(column)

  case class DatasetOps[T](ds: Dataset[T]) {
    // Project ops
    def selectX(column: Columns.Spec, rest: Columns.Spec*): DataFrame =
      ds.select((column +: rest).map(_.column): _*)

    // Column renaming ops
    def apply(renames: Map[String, String]): DataFrame = ds.withColumnsRenamed(renames)
    def rename(renames: Map[String, String]): DataFrame = apply(renames)
    def apply(rename: (String, String), more: (String, String)*): DataFrame = apply((rename +: more).toMap)
    def rename(rename: (String, String), more: (String, String)*): DataFrame = apply(rename, more: _*)
    def prefixed(prefix: String): DataFrame = apply(ds.columns.map(col => col -> s"$prefix$col").toMap)

    // Join ops
    def join(other: Dataset[T], `type`: JoinType, on: String, and: String*): DataFrame =
      ds.join(other, on +: and, `type`.toString)
  }

  case class DatasetShowOps[T](ds: Dataset[T]) {
    private def aux(rows: Int, title: String, truncate: Boolean): Unit = title := ds.show(rows, truncate)
    def one(title: String = "", truncate: Boolean = true): Unit = aux(1, title, truncate)
    def oneW(title: String = ""): Unit = one(title, truncate= false)
    def two(title: String = "", truncate: Boolean = true): Unit = aux(2, title, truncate)
    def twoW(title: String = ""): Unit = two(title, truncate = false)
    def five(title: String = "", truncate: Boolean = true): Unit = aux(5, title, truncate)
    def fiveW(title: String = ""): Unit = five(title, truncate = false)
    def wide(rows: Int = 20): Unit = ds.show(rows, truncate = false)
  }
}
