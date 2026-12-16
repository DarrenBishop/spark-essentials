package common

import scala.language.experimental.macros
import scala.reflect.macros.whitebox

sealed trait Calling {
  def pkg: String
  def cls: String
  def fn: Option[String]
  def ln: Int

  def site: String = s"$pkg.$cls${fn.fold("") { fn => s".$fn" }}:L$ln"
}

final case class Caller(
  pkg: String,
  cls: String,
  fn: Option[String],
  ln: Int,
  callee: Option[Callee]
) extends Calling {
  def invoked: String = callee.fold("<unknown>")(_.site)
  def invoked(f: String => Unit): Unit = callee.map(_.site).foreach(f)
}

final case class Callee(
  pkg: String,
  cls: String,
  fn: Option[String],
  ln: Int
) extends Calling

object Caller {

  implicit def derive: Caller = macro deriveImpl

  def deriveImpl(c: whitebox.Context): c.Expr[Caller] = {
    import c.universe._

    def location(symbol: Symbol): (String, String, Option[String]) = {
      val owners = Iterator
        .iterate(symbol)(_.owner)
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

      (pkg, cls, fn)
    }

    val (pkg, cls, fn) = location(c.internal.enclosingOwner)
    val ln = c.enclosingPosition.line

    @annotation.tailrec
    def calleeSymbol(tree: Tree): Symbol = tree match {
      case Block(_, expr)    => calleeSymbol(expr)
      case Apply(fun, _)     => calleeSymbol(fun)
      case TypeApply(fun, _) => calleeSymbol(fun)
      case _                 => tree.symbol
    }

    val callee = c.enclosingImplicits
      .headOption
      .map(candidate => calleeSymbol(candidate.tree))
      .filter(s => s != null && s != NoSymbol && s.isMethod)
      .map { symbol =>
        val (pkg, cls, fn) = location(symbol)
        val ln = if (symbol.pos != NoPosition) symbol.pos.line else -1

        q"new ${weakTypeOf[Callee]}($pkg, $cls, $fn, $ln)"
      }

    c.Expr[Caller](q"new ${weakTypeOf[Caller]}($pkg, $cls, $fn, $ln, $callee)")
  }
}
