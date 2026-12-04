scalaVersion := "3.9.0"

lazy val root = (project in file("."))
  .settings(
    name := "Durak_game",
    libraryDependencies ++= Seq(
      //You can add library dependencies here, for example,
      "org.scalatest" %% "scalatest" % "3.2.19" % Test,
      "org.scalameta" %% "munit" % "1.3.6" % Test,
      "org.scalafx" %% "scalafx" % "27.0.0-R39"
    ),
    Compile / run / fork := true,
    Compile / run / connectInput := true,
    // JavaFX can start only once per JVM. Give each test run a fresh toolkit.
    Test / fork := true,
    // Run every discovered suite instead of sbt's incremental testQuick task.
    Test / test := (Test / testFull).value,
    // Keep instrumentation data in the standard project target directory.
    coverageDataDir := baseDirectory.value / "target" / s"scala-${scalaVersion.value}"
  )

addCommandAlias("coverageAll", "clean; coverage; Compile / compile; Test / testFull; coverageReport")
