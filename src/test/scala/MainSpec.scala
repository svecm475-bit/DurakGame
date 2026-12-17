import controller.GameController
import model.*
import view.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import javafx.scene.layout.{StackPane, VBox}
import scalafx.stage.Stage

import java.io.{BufferedReader, File, InputStreamReader}
import java.net.URLClassLoader
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Path
import java.util.concurrent.{FutureTask, TimeUnit}

class MainSpec extends AnyWordSpec with Matchers {

  "The application" should {

    "open a window using the game controller" in {
      FxTestRuntime.run {
        val stage = new Stage()

        try {
          val tui = DurakApplication.open(stage)

          stage.isShowing shouldBe true
          stage.getTitle should not be empty
          stage.getScene should not be null
          tui should not be null
        } finally {
          stage.close()
        }
      }
    }

    "run displayGame and gameLoop in a separate thread" in {
      val controller = new GameController(Game.startGame(), new EasyStrategy)
      val tui = new TUI(controller)

      val input = new java.io.ByteArrayInputStream(Array.emptyByteArray)

      Console.withIn(input) {
        val thread = DurakApplication.startTui(tui)

        thread.join(5000)

        thread.isAlive shouldBe false
      }
    }

    "open the primary game window from the main entry point" in {
      val java = Path.of(System.getProperty("java.home"), "bin", "java").toString
      // The forked sbt runner loads the project and its dependencies in a child loader.
      val projectClasspath = Iterator.iterate(getClass.getClassLoader)(_.getParent)
        .takeWhile(_ != null)
        .collect { case loader: URLClassLoader => loader.getURLs.toList }
        .flatten
        .filter(_.getProtocol == "file")
        .map(url => Path.of(url.toURI).toString)
        .mkString(File.pathSeparator)
      val classpath = List(projectClasspath, System.getProperty("java.class.path"))
        .filter(_.nonEmpty).mkString(File.pathSeparator)
      val process = new ProcessBuilder(
        java,
        "-Dglass.platform=Headless",
        "-Dprism.order=sw",
        "-cp",
        classpath,
        "main"
      ).redirectErrorStream(true).start()

      val output = new FutureTask[String](() => {
        val reader = new BufferedReader(new InputStreamReader(process.getInputStream, UTF_8))
        val lines = new StringBuilder
        try {
          var line = reader.readLine()
          while (line != null && line != "Exiting...") {
            lines.append(line).append('\n')
            line = reader.readLine()
          }
          if (line != null) lines.append(line)
          lines.toString
        } finally reader.close()
      })
      Thread.startVirtualThread(output)

      try {
        val input = process.getOutputStream
        input.write("q\n".getBytes(UTF_8))
        input.close()

        val transcript = output.get(45, TimeUnit.SECONDS)
        // The TUI starts only after the stage has been shown.
        withClue(transcript) {
          transcript should include("CARD GAME: DURAK")
          transcript should include("Exiting...")
        }
      } finally {
        process.destroyForcibly()
        process.waitFor(5, TimeUnit.SECONDS)
      }
    }

    "open a window using the same game as the terminal view" in {
      FxTestRuntime.run {
        val stage = new Stage()

        val game = Game.startGame()
        val controller = new GameController(game, new EasyStrategy)
        val gui = new GUI(controller)

        try {
          gui.show(stage)

          stage.isShowing shouldBe true
          stage.getScene should not be null

          val root = stage.getScene.getRoot.asInstanceOf[javafx.scene.layout.BorderPane]

          root.getTop shouldBe a[StackPane]
          root.getCenter shouldBe a[StackPane]
          root.getBottom shouldBe a[StackPane]

          val top = root.getTop
            .asInstanceOf[StackPane]
            .getChildren
            .get(1)
            .asInstanceOf[VBox]

          val center = root.getCenter
            .asInstanceOf[StackPane]
            .getChildren
            .get(1)
            .asInstanceOf[VBox]

          val bottom = root.getBottom
            .asInstanceOf[StackPane]
            .getChildren
            .get(1)
            .asInstanceOf[VBox]

          top should not be null
          center should not be null
          bottom should not be null

          top.getChildren.get(0).asInstanceOf[javafx.scene.control.Label].getText shouldBe "YOUR TURN: ATTACK"
          bottom.getChildren.get(1).asInstanceOf[javafx.scene.layout.HBox].getChildren.size shouldBe game.humanHand.size

        } finally {
          stage.close()
        }
      }
    }
  }
}

