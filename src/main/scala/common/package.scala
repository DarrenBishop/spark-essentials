import org.apache.spark.sql._

import java.io.File
import java.nio.file.{FileSystems, Path}
import java.util.Properties
import scala.language.implicitConversions

trait ImplicitOps {
  def pathToString(path: Path): String
}

package object common { outer =>

  def debug()(implicit call: Caller): Unit = {
    println(s"Called from `${call.site}`")

    println(s"Debug: detected and using ${LocalSession.host} for Spark bind-address...")

    sys.env.filter(_._1.startsWith("DYL")).foreach(println)

    println(s"Hadoop: ${org.apache.hadoop.util.VersionInfo.getVersion}")
    println(s"Architecture: ${System.getProperty("os.arch")}")
    println(s"Native Hadoop loaded: ${org.apache.hadoop.util.NativeCodeLoader.isNativeCodeLoaded}")
  }

  def noProps = new Properties()

  implicit class SparkSessionBuilderOps(val builder: SparkSession.Builder) extends AnyVal {
    def legacyDates(): SparkSession.Builder = builder
      .config("spark.sql.legacy.timeParserPolicy", "LEGACY")

    def getOrCreateLocal(): SparkSession = builder
      .config("spark.master", "local[*]")
      .config("spark.driver.bindAddress", LocalSession.host)
      .config("spark.driver.host", LocalSession.host)
      .getOrCreate()
  }

  case class Table private (private[common] val name: String)

  implicit def stringToTable(name: String): Table = Table(name)

  implicit class SparkSessionOps(val session: SparkSession) extends AnyVal {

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

  implicit class DataFrameReaderOps(val reader: DataFrameReader) extends AnyVal {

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

  implicit class PathOps(parent: Path) {
    def / (path: String): Path = Path.of(parent.toString, path)

    def /# (filter: String = "*"): Int = {
      lazy val matcher = FileSystems.getDefault.getPathMatcher(s"glob:$filter")
      parent.toFile.listFiles(file => filter == "*" || matcher.matches(file.toPath.getFileName)).length
    }
  }

  implicit def pathToString(path: Path): String = path.toString

  case object implicits {
    case object hide extends ImplicitOps {
      def pathToString(path: Path): String = outer.pathToString(path)
    }
  }

  sealed abstract class Resource(val path: String) {
    def / (child: String): Path = {
      Path.of(path, child)
    }
  }
  object resources extends Resource("src/main/resources")
  object data extends Resource(resources / "data")
  object target extends Resource("target/spark/data")
  object docs extends Resource("path/to")

  def resource(implicit call: Caller): Resource =
    if (call.site.contains("repl.Mdoc")) docs else data

  def res(implicit call: Caller): Resource = resource

  private def fmtTitle(title: String): String = {
    s"""
      |==================================================
      |$title""".stripMargin
  }

  sealed abstract class JoinType(val `type`: String) {
    override def toString: String = `type`
  }
  case object Inner extends JoinType("inner")
  case object Outer extends JoinType("outer")
  case object LeftOuter extends JoinType("left_outer")
  case object RightOuter extends JoinType("right_outer")
  case object LeftSemi extends JoinType("left_semi")
  case object RightSemi extends JoinType("right_semi")
  case object LeftAnti extends JoinType("left_anti")
  case object RightAnti extends JoinType("right_anti")

  implicit class DatasetShowOps[T](val ds: Dataset[T]) extends AnyVal {
    private def aux(rows: Int, title: String, truncate: Boolean): Unit = title := ds.show(rows, truncate)
    def one(title: String = "", truncate: Boolean = true): Unit = aux(1, title, truncate)
    def oneW(title: String = ""): Unit = one(title, truncate= false)
    def two(title: String = "", truncate: Boolean = true): Unit = aux(2, title, truncate)
    def twoW(title: String = ""): Unit = two(title, truncate = false)
    def five(title: String = "", truncate: Boolean = true): Unit = aux(5, title, truncate)
    def fiveW(title: String = ""): Unit = five(title, truncate = false)
    def wide(rows: Int = 20): Unit = ds.show(rows, truncate = false)
  }

  implicit class DatasetOps[T](val ds: Dataset[T]) extends AnyVal {
    // Project ops
    def selectX(column: ColumnSpec, rest: ColumnSpec*): DataFrame = {
      ds.select((column +: rest).map {
        case Left(string) => new Column(string)
        case Right(column) => column
      }: _*)
    }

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

  type ColumnSpec = Either[String, Column]

  implicit def stringToColumnSpec(string: String): ColumnSpec = Left(string)
  implicit def columnToColumnSpec(column: Column): ColumnSpec = Right(column)

  implicit class ColumnOps(val column: Column) extends AnyVal {
    def := (name: String): Column = column as name
  }

  implicit class StringSparkOps(val name: String) extends AnyVal {
    def := (column: Column): Column = column := name
    def := (thunk: => Unit): Unit = {
      if (name.nonEmpty) println(fmtTitle(name))
      thunk
      println
    }
  }

  implicit class SparkInterpolator(val sc: StringContext) extends AnyVal {
    import org.apache.spark.sql.functions.{column, zeroifnull}

    def table(parts: Any*): Table = Table(sc.s(parts: _*))
    def t(parts: Any*): Table = table(parts: _*)

    def sql(parts: Any*): String = sc.s(parts: _*).stripMargin

    /**
     * Money - wrap column in [[zeroifnull]]
     */
    def $$ (parts: Any*): Column = {
      val name = sc.s(parts: _*)
      s"zeroed($name)" := zeroifnull(column(name))
    }
  }
}
