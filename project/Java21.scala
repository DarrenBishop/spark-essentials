import sbt.plugins.JvmPlugin
import sbt.*
import sbt.Keys.*

object Java21 extends AutoPlugin {

  override def requires: Plugins = JvmPlugin

  override def trigger: PluginTrigger = allRequirements

  object autoImport {

    type Settings = Seq[Setting[?]]

    lazy val exec = settingKey[Unit]("Use to run ad-hoc inspections; support use of `.value` macros in the SBT shell")
    lazy val javaVersion = settingKey[java.lang.Runtime.Version]("Java version; read-only")
    lazy val java21Options = taskKey[Seq[String]]("Options to use for Spark on Java 21")
  }

  import autoImport.*

  override def buildSettings: Settings = Seq(
    javaVersion := {
      println(System.getProperty("java.version"))
      java.lang.Runtime.version()
    },
    java21Options := {
      if (javaVersion.value.feature() >= 21) Seq(
        "-XX:+IgnoreUnrecognizedVMOptions",
        "--add-modules=jdk.incubator.vector",
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.lang.invoke=ALL-UNNAMED",
        "--add-opens=java.base/java.lang.reflect=ALL-UNNAMED",
        "--add-opens=java.base/java.io=ALL-UNNAMED",
        "--add-opens=java.base/java.net=ALL-UNNAMED",
        "--add-opens=java.base/java.nio=ALL-UNNAMED",
        "--add-opens=java.base/java.util=ALL-UNNAMED",
        "--add-opens=java.base/java.util.concurrent=ALL-UNNAMED",
        "--add-opens=java.base/java.util.concurrent.atomic=ALL-UNNAMED",
        "--add-opens=java.base/jdk.internal.ref=ALL-UNNAMED",
        "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED",
        "--add-opens=java.base/sun.nio.cs=ALL-UNNAMED",
        "--add-opens=java.base/sun.security.action=ALL-UNNAMED",
        "--add-opens=java.base/sun.util.calendar=ALL-UNNAMED",
        "--add-opens=java.security.jgss/sun.security.krb5=ALL-UNNAMED",
        "-Djdk.reflect.useDirectMethodHandle=false",
        "-Dio.netty.tryReflectionSetAccessible=true",
        "-Dio.netty.allocator.type=pooled",
        "-Dio.netty.handler.ssl.defaultEndpointVerificationAlgorithm=NONE",
        "--enable-native-access=ALL-UNNAMED",
      )
      else Nil
    },
  )

  override def projectSettings: Settings = Seq(
    java21Options := (ThisBuild / java21Options).value,
    javaOptions ++= java21Options.value,
  )
}
