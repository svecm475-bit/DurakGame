scalaVersion := "3.9.0"

lazy val root = (project in file("."))
  .settings(
    name := "Durak_game",
    libraryDependencies ++= Seq(
      "net.codingwell" %% "scala-guice" % "7.0.0",
      "com.tngtech.archunit" % "archunit" % "1.5.1" % Test,
      "org.scalatest" %% "scalatest" % "3.2.19" % Test,
      "org.scalamock" %% "scalamock" % "7.5.0" % Test,
      "org.scalameta" %% "munit" % "1.3.6" % Test,
      "org.scalafx" %% "scalafx" % "27.0.0-R39"
    ),
    Compile / run / fork := true,
    Compile / run / connectInput := true,
    // JavaFX can start only once per JVM. Give each test run a fresh toolkit.
    Test / fork := true,
    // Run every discovered suite instead of sbt's incremental testQuick task.
    Test / test := (Test / testFull).value,
    // Keep measurements separate from mutation runs in the same sbt session.
    coverageDataDir := baseDirectory.value / "target" / s"scala-${scalaVersion.value}" / "coverageAll"
  )

addCommandAlias("coverageAll", "clean; coverage; Compile / compile; Test / testFull; coverageReport; reload")
