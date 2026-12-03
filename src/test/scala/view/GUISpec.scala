
package view

import controller.GameController
import model.*
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import javafx.application.Platform
import javafx.scene.control.Button as JavaButton

import scalafx.scene.control.Label
import scalafx.scene.layout.{HBox, BorderPane}

import java.util.concurrent.{Callable, CountDownLatch, FutureTask, TimeUnit}

class GUISpec extends AnyWordSpec with Matchers with BeforeAndAfterAll {

  private var game: Game = _

  private def runOnFxThread[A](action: => A): A = {
    if (Platform.isFxApplicationThread) {
      action
    } else {
      val task = new FutureTask[A](new Callable[A] {
        override def call(): A = action
      })

      Platform.runLater(task)
      task.get(10, TimeUnit.SECONDS)
    }
  }

  private def createGame(): Game = {
    val player1 = new Player(List(
      Card(6, "♥"),
      Card(7, "♣")
    ))

    val player2 = new Player(List(
      Card(8, "♥")
    ))

    val deck = new Deck(List(
      Card(9, "♣"),
      Card(10, "♦"),
      Card(11, "♠")
    ))

    new Game(player1, player2, deck, Card(14, "♠"))
  }

  private def initializeGUI(): Unit = {
    GUI.statusLabel = new Label()
    GUI.opponentLabel = new Label()
    GUI.deckLabel = new Label()
    GUI.trumpLabel = new Label()

    GUI.handBox = new HBox()
    GUI.tableBox = new HBox()
    GUI.root = new BorderPane()
  }

  override protected def beforeAll(): Unit = {
    super.beforeAll()

    val ready = new CountDownLatch(1)

    try {
      Platform.startup(() => ready.countDown())
    } catch {
      case _: IllegalStateException =>
        Platform.runLater(() => ready.countDown())
    }

    ready.await(10, TimeUnit.SECONDS) shouldBe true
    Platform.setImplicitExit(false)
  }

  override protected def afterAll(): Unit = {
    Platform.exit()
    super.afterAll()
  }

  "GUI" should {

    "initialize and display the game" in {
      game = createGame()
      val controller = new GameController(game)

      runOnFxThread {
        GUI.setController(controller)
        initializeGUI()
        controller.add(GUI)

        GUI.refresh()

        GUI.statusLabel.text.value shouldBe "YOUR TURN: ATTACK"
        GUI.opponentLabel.text.value should include("Opponent cards:  1")
        GUI.deckLabel.text.value should include("Cards in deck: 3")
        GUI.trumpLabel.text.value should include("Trump: A♠")

        GUI.handBox.children.size shouldBe 2
        GUI.tableBox.children.size shouldBe 0
      }

      runOnFxThread {
        game.table = List((Card(6, "♥"), None))
        game.state = new DefendState()
        game.attacker = game.player2
        game.defender = game.player1

        GUI.refresh()

        GUI.tableBox.children.size shouldBe 2

        GUI.tableBox.delegate.getChildren.get(0)
          .asInstanceOf[javafx.scene.control.Label]
          .getText shouldBe "6♥"

        GUI.tableBox.delegate.getChildren.get(1)
          .asInstanceOf[javafx.scene.control.Label]
          .getText shouldBe "-"
      }

      runOnFxThread {
        game.table = List((Card(6, "♥"), Some(Card(8, "♥"))))

        GUI.refresh()

        GUI.tableBox.delegate.getChildren.get(1)
          .asInstanceOf[javafx.scene.control.Label]
          .getText shouldBe "8♥"
      }

      runOnFxThread {
        game.table = List.empty
        game.state = new AttackState()
        game.attacker = game.player1
        game.defender = game.player2

        GUI.refresh()

        GUI.tableBox.children.size shouldBe 0
        GUI.handBox.children.size shouldBe 2
      }

      runOnFxThread {
        // Test playing a card from the hand.
        GUI.handBox.delegate.getChildren.get(0)
          .asInstanceOf[JavaButton].fire()

        GUI.handBox.children.size shouldBe 1
        GUI.statusLabel.text.value should not be empty
      }

      runOnFxThread {
        GUI.update()
      }

      runOnFxThread {
        GUI.statusLabel.text.value should not be empty
      }
    }

    "accept a controller" in {
      val controller = new GameController(createGame())

      GUI.setController(controller)

      GUI.controller shouldBe controller
    }

    "implement the Observer interface" in {
      GUI shouldBe a [util.Observer]
    }
  }
}




