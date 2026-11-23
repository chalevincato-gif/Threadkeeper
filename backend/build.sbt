ThisBuild / scalaVersion := "3.3.6"
ThisBuild / organization := "com.threadkeeper"
ThisBuild / version := "0.1.0-beta"

lazy val root = (project in file("."))
  .settings(
    name := "threadkeeper-backend",
    libraryDependencies ++= Seq(
      "org.typelevel" %% "cats-effect" % "3.6.3",
      "org.http4s" %% "http4s-dsl" % "0.23.38",
      "org.http4s" %% "http4s-ember-server" % "0.23.38",
      "org.http4s" %% "http4s-circe" % "0.23.38",
      "io.circe" %% "circe-generic" % "0.14.9",
      "io.circe" %% "circe-parser" % "0.14.9",
      "com.nimbusds" % "nimbus-jose-jwt" % "10.6",
      "com.zaxxer" % "HikariCP" % "5.1.0",
      "org.postgresql" % "postgresql" % "42.7.4",
      "org.typelevel" %% "log4cats-slf4j" % "2.7.0",
      "org.slf4j" % "slf4j-simple" % "2.0.13"
    ),
    Compile / run / mainClass := Some("Main"),
    Compile / run / fork := true
  )

lazy val stageRuntime = taskKey[File]("Stage an immutable runtime artifact without a packaging plugin")
stageRuntime := {
  val destination = target.value / "runtime" / "lib"
  IO.createDirectory(destination)
  val jars = (Runtime / dependencyClasspath).value.map(_.data).filter(_.isFile) :+ (Compile / packageBin).value
  val names = jars.map(_.getName).toSet
  require((destination * "*.jar").get.forall(jar => names(jar.getName)), "Stale runtime jars found: stage a clean release directory")
  jars.foreach(jar => IO.copyFile(jar, destination / jar.getName))
  destination.getParentFile
}
