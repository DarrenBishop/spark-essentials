package common

import java.nio.file.{FileSystems, Path}
import scala.language.implicitConversions

trait ResourceSupport { outer: Singleton =>
  import ResourceSupport._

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

  implicit def toPathOps(parent: Path): PathOps = PathOps(parent)

  implicit def pathToString(path: Path): String = path.toString

  case object implicits {
    case object hide {
      implicit def pathToString(path: Path): String = ???
    }
  }
}

object ResourceSupport {

  case class PathOps(parent: Path) {
    def / (path: String): Path = Path.of(parent.toString, path)

    def /# (filter: String = "*"): Int = {
      lazy val matcher = FileSystems.getDefault.getPathMatcher(s"glob:$filter")
      parent.toFile.listFiles(file => filter == "*" || matcher.matches(file.toPath.getFileName)).length
    }
  }
}
