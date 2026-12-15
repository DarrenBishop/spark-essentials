package common

import scala.language.experimental.macros
import scala.reflect.macros.blackbox

final case class Caller(pkg: String, cls: String, fn: Option[String], ln: Int) {
  def site: String = s"$pkg.$cls${fn.fold(""){ fn => s".$fn" }}:L$ln"
}

object Caller {

  implicit def derive: Caller = macro deriveImpl

  def deriveImpl(c: blackbox.Context): c.Expr[Caller] = {
    import c.universe._

    val owners = Iterator
      .iterate(c.internal.enclosingOwner)(_.owner)
      .takeWhile(_ != NoSymbol)
      .toList

    val pkg = owners
      .find(_.isPackage)
      .fold("")(_.fullName)

    val cls = owners
      .find(s => s.isClass && !s.isPackage)
      .fold("")(_.name.decodedName.toString)

    val fn = owners
      .find(_.isMethod)
      .map(_.name.decodedName.toString)

    val ln = c.enclosingPosition.line

    c.Expr[Caller](q"new ${weakTypeOf[Caller]}($pkg, $cls, $fn, $ln)")
  }
}
