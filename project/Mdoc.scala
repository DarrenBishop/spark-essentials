import mdoc.{DocusaurusPlugin, MdocPlugin}
import sbt.Keys.*
import sbt.plugins.JvmPlugin
import sbt.{Def, *}


object Mdoc extends AutoPlugin {

  override def requires: Plugins = JvmPlugin

  override def trigger: PluginTrigger = allRequirements

  import MdocPlugin.autoImport.*

  import DocusaurusPlugin.autoImport.docusaurusPublishGhpages

  case class OptionOps[U](ou: Option[U]) {
    def as[V](value: => V): Option[V] = ou.map(_ => value)
  }

  case class SettingKeyOps[U](sku: SettingKey[U]) {
    /**
     * If [[U]] is [[Boolean]] and is [[true]], then [[Option(value)]]; otherwise [[None]]
     */
    def ! [V](value: => V)(implicit ev: U <:< Boolean): Def.Initialize[Option[V]] = sku.?(u => OptionOps(u.filter(ev)).as(value))
  }

  trait Implicits {_: Singleton =>
    type MdocOptionOps[U] = OptionOps[U]

    implicit def toMdocOptionOps[U](ou: Option[U]): MdocOptionOps[U] = OptionOps(ou)

    type MdocSettingKeyOps[U] = Mdoc.SettingKeyOps[U]

    implicit def toMdocSettingKeyOps[U](sku: SettingKey[U]): MdocSettingKeyOps[U] = SettingKeyOps(sku)
  }

  trait Keys {
    type Settings = Seq[Setting[?]]
    lazy val mdocDirectory = settingKey[File]("Directory containing Markdown docs")

    lazy val mdocDocumented = settingKey[Boolean]("A flag indicating whether a project is documented for Mdoc i.e. it has a docs subdirectory")

    lazy val mdocVerbose = settingKey[Boolean]("Include additional diagnostics for debugging potential problems; mirrors CLI")
    lazy val mdocNoLiveReload = settingKey[Boolean]("Don't start a LiveReload server under --watch mode; mirrors CLI")
    lazy val mdocAllowCodeFenceIndented = settingKey[Boolean]("Allow indented code fence blocks; mirrors CLI")
    lazy val mdocAllowCodeFenceBlockquote = settingKey[Boolean](
      """Allow code fence blocks nested in a blockquote (e.g. GitHub-style admonitions),
        |compiling and rendering them while preserving the blockquote. Opt-in during
        |a transition period; defaults to false to preserve existing behaviour; mirrors CLI""".stripMargin)
  }

  object autoImport extends Keys with Implicits

  import autoImport.*

  def isRootProject: Def.Initialize[Boolean] = thisProject.zipWith(LocalRootProject / thisProject)(_ == _)

  def isDocProjectAux(projectName: String, projectBase: File, rootName: String, rootBase: File): Boolean = {
    val names = Set(s"${rootBase.getName}-docs", s"$rootName-docs", "site")
    names(projectName) || names(projectBase.getName)
  }

  def isDocProject: Def.Initialize[Boolean] = Def.setting {
    isDocProjectAux(name.value, baseDirectory.value, (LocalRootProject / name).value, (LocalRootProject / baseDirectory).value)
  }

  def docProject = Def.setting {
    Def.setting((name.value, baseDirectory.value, (LocalRootProject / name).value, (LocalRootProject / baseDirectory).value))
      .all(ScopeFilter(inAggregates(LocalRootProject)))
      .value
      .filter((isDocProjectAux _).tupled)
      .collect {
        case (_, base, _, _) if (base / "docs").isDirectory =>
          Seq(
            "--in", s"$base/docs",
            "--out", s"${target.value}/mdoc",
          )
      }
      .flatten
  }

  def rootDocs = Def.setting { (LocalRootProject / baseDirectory).value / "docs" }

  def mdocumentedDependencies =
    Def.setting ((mdocDocumented.value, name.value, baseDirectory.value)) .all(ScopeFilter(inDependencies(ThisProject) && -inProjects(LocalRootProject)))

  def mdocumentedInsAndOuts = Def.setting {
    val root = Seq(
      "--in", s"${rootDocs.value}",
      "--out", s"${target.value}/mdoc",
    )
    val readme = Seq((ThisBuild / baseDirectory).value / "README.md")
      .filter(_.exists())
      .flatMap { file =>
        val imported = if ((rootDocs.value / "01-Welcome" / "README.mdx").exists()) "_" else ""
        Seq(
          "--in", s"$file",
          "--out",  s"${target.value}/mdoc/01-Welcome/${imported}README.md",
        )
      }
    val site = docProject.value
    val deps = mdocumentedDependencies.value.collect {
      case (true, name, base) =>
        Seq(
          "--in", s"$base/docs",
          "--out", s"${target.value}/mdoc/$name",
        )
    }
    root ++ readme ++ site ++ deps.flatten
  }

  override def buildSettings: Settings = Seq(
    mdocDirectory := baseDirectory.value / "docs",
    mdocVariables := Map(
      "SCALA_VERSION" -> scalaVersion.value,
      "VERSION" -> version.value
    ),
    mdocExtraArguments :=  Seq(),
    mdocExtraArguments += mdocVerbose.?(_.filter(identity).as("--verbose true")).value,
    mdocExtraArguments += mdocNoLiveReload.?(_.filter(identity).as("--no-livereload")).value,
    mdocExtraArguments += mdocAllowCodeFenceIndented.!("--allow-code-fence-indented").value,
    mdocExtraArguments += mdocAllowCodeFenceBlockquote.!("--allow-code-fence-blockquote").value,
  )

  override def projectSettings: Settings =
    MdocPlugin.projectSettings ++
    DocusaurusPlugin.projectSettings ++
    Seq(
      moduleName := baseDirectory.value.getName,
      mdocDirectory := baseDirectory.value / "docs",
      mdocVariables := (ThisBuild / mdocVariables).value,
      mdocDocumented := (mdocDirectory.value ** "*.md").get().nonEmpty,
      mdocExtraArguments += mdocVerbose.!("--verbose true").value,
      mdocExtraArguments += mdocNoLiveReload.!("--no-livereload").value,
      mdocExtraArguments += mdocAllowCodeFenceIndented.!("--allow-code-fence-indented").value,
      mdocExtraArguments += mdocAllowCodeFenceBlockquote.!("--allow-code-fence-blockquote").value,
      mdocVerbose := true,
      mdocNoLiveReload := true,
      mdocAllowCodeFenceIndented := true,
      mdocAllowCodeFenceBlockquote := true,
      mdocExtraArguments ++= Seq(
        "--exclude **/.DS_Store",
        "--exclude .DS_Store",
      ),
      mdocExtraArguments ++= mdocumentedInsAndOuts.value,
      publish := {
        if (isDocProject.value) {
          docusaurusPublishGhpages.value
        }
        else {
          false
        }
      }
    )
}
