import java.util.Properties

import scala.language.implicitConversions

import org.apache.spark.sql._

package object common extends ResourceSupport with SparkSupport { outer =>

  def debug()(implicit call: Caller): Unit = {
    println(s"Called from `${call.site}`")

    println(s"Debug: detected and using $host for Spark bind-address...")

    sys.env.filter(_._1.startsWith("DYL")).toSeq match {
      case Nil =>
      case env => "System Environment:" := env.foreach { case (k, v) => println(s"\t$k: $v") }
    }

    println(s"Hadoop: ${org.apache.hadoop.util.VersionInfo.getVersion}")
    println(s"Architecture: ${System.getProperty("os.arch")}")
    println(s"Native Hadoop loaded: ${org.apache.hadoop.util.NativeCodeLoader.isNativeCodeLoaded}")
  }

  def noProps = new Properties()

  case class Table private (private[common] val name: String)

  implicit def stringToTable(name: String): Table = Table(name)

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
