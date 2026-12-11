import controller.GameController
import model.*
import view.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import javafx.scene.layout.{StackPane, VBox}
import javafx.stage.Window
import scalafx.stage.Stage

import java.util.concurrent.{CountDownLatch, TimeUnit}
import scala.jdk.CollectionConverters.*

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
      val controller = new GameController(Game.startGame())
      val tui = new TUI(controller)

      val input = new java.io.ByteArrayInputStream(Array.emptyByteArray)

      Console.withIn(input) {
        val thread = DurakApplication.startTui(tui)

        thread.join(5000)

        thread.isAlive shouldBe false
      }
    }

    "open the primary game window from the main entry point" in {
      // The JavaFX toolkit is already initialized by FxTestRuntime.
      FxTestRuntime.run {
        main()
      }

      // main() schedules the application launch on the JavaFX thread.
      FxTestRuntime.run {
        val stages = javafx.stage.Window.getWindows

        stages.size() should be > 0
      }
    }

    "open a window using the same game as the terminal view" in {
      FxTestRuntime.run {
        val stage = new Stage()

        val game = Game.startGame()
        val controller = new GameController(game)
        val gui = new GUI(controller)

        try {
          gui.show(stage)

          stage.isShowing shouldBe true
          stage.getScene should not be null

          val root = gui.root.delegate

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

          gui.statusLabel.text.value shouldBe "YOUR TURN: ATTACK"
          gui.handBox.children.size shouldBe game.player1.getHand.size

        } finally {
          stage.close()
        }
      }
    }
  }
}

