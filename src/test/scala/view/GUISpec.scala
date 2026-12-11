package view

import controller.GameController
import model.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import javafx.scene.control.{Button as JavaButton, Label as JavaLabel}
import javafx.scene.image.ImageView as JavaImageView
import javafx.scene.layout.{HBox as JavaHBox, StackPane as JavaStackPane, VBox as JavaVBox}
import scalafx.stage.Stage

class GUISpec extends AnyWordSpec with Matchers {

  import FxTestRuntime.{run as onFxThread}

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
      Card(10, "♣"),
      Card(11, "♠"),
      Card(12, "♣"),
      Card(13, "♣"),
      Card(10, "♦"),
      Card(11, "♦"),
      Card(12, "♦")
    ))

    new Game(player1, player2, deck, Card(14, "♠"))
  }

  private def zoneContent(node: javafx.scene.Node): JavaVBox = {
    node.asInstanceOf[JavaStackPane]
      .getChildren
      .get(1)
      .asInstanceOf[JavaVBox]
  }

  private def actionButtons(gui: GUI): List[JavaButton] = {
    val bottom = zoneContent(gui.root.delegate.getBottom)
    val actions = bottom.getChildren.get(2).asInstanceOf[JavaHBox]
    val children = actions.getChildren
    List.tabulate(children.size())(i => children.get(i).asInstanceOf[JavaButton])
  }

  "GUI" should {

    "initialize and display the game" in {
      val game = createGame()
      val controller = new GameController(game)

      onFxThread {
        val stage = new Stage()
        val gui = new GUI(controller)
        gui.show(stage)

        try {
          gui.controller shouldBe controller
          gui shouldBe a[util.Observer]

          gui.statusLabel.text.value shouldBe "YOUR TURN: ATTACK"
          gui.opponentLabel.text.value shouldBe "Opponent cards:  1"
          gui.deckLabel.text.value shouldBe "Cards in deck: 8"
          gui.trumpLabel.text.value shouldBe "Trump: A♠"

          gui.handBox.children.size shouldBe 2
          gui.tableBox.children.size shouldBe 0

          gui.handBox.delegate.getChildren.get(0) shouldBe a[JavaImageView]
          gui.handBox.delegate.getChildren.get(1) shouldBe a[JavaImageView]

          val center = zoneContent(gui.root.delegate.getCenter)
          center.getChildren.get(0).asInstanceOf[JavaLabel].getText shouldBe "Game Table"

          val bottom = zoneContent(gui.root.delegate.getBottom)
          bottom.getChildren.get(0).asInstanceOf[JavaLabel].getText shouldBe "Your Hand"

          actionButtons(gui).map(_.getText) shouldBe
            List("Pass", "Take cards", "Undo", "Redo")
        } finally {
          stage.close()
        }
      }
    }

    "display attacking and defending cards on the table" in {
      val game = createGame()
      val controller = new GameController(game)

      onFxThread {
        val stage = new Stage()
        val gui = new GUI(controller)
        gui.show(stage)

        try {
          game.table = List(Card(6, "♥") -> None)
          game.state = new DefendState()
          game.attacker = game.player1
          game.defender = game.player2

          gui.refresh()

          gui.tableBox.children.size shouldBe 2

          val attackImage = gui.tableBox.delegate.getChildren.get(0)
            .asInstanceOf[JavaImageView]

          attackImage.getImage should not be null

          gui.tableBox.delegate.getChildren.get(1)
            .asInstanceOf[JavaLabel]
            .getText shouldBe "-"

          game.table = List(Card(6, "♥") -> Some(Card(8, "♥")))
          gui.refresh()

          gui.tableBox.children.size shouldBe 2

          gui.tableBox.delegate.getChildren.get(0) shouldBe a[JavaImageView]
          gui.tableBox.delegate.getChildren.get(1) shouldBe a[JavaImageView]

          gui.tableBox.delegate.getChildren.get(1)
            .asInstanceOf[JavaImageView]
            .getImage should not be null
        } finally {
          stage.close()
        }
      }
    }

    "play a card when its image is clicked" in {
      val game = createGame()
      val controller = new GameController(game)

      onFxThread {
        val stage = new Stage()
        val gui = new GUI(controller)
        gui.show(stage)

        try {
          val cardImage = gui.handBox.delegate.getChildren.get(0)
            .asInstanceOf[JavaImageView]

          cardImage.getOnMouseClicked should not be null
          cardImage.getOnMouseClicked.handle(null)

          game.player1.getHand shouldBe List(Card(7, "♣"))
          game.table shouldBe List(Card(6, "♥") -> Some(Card(8, "♥")))
          gui.handBox.children.size shouldBe 1
          gui.tableBox.children.size shouldBe 2
        } finally {
          stage.close()
        }
      }
    }

    "ignore unavailable actions and replay moves through the action buttons" in {
      val game = createGame()
      val controller = new GameController(game)

      onFxThread {
        val stage = new Stage()
        val gui = new GUI(controller)
        gui.show(stage)

        try {
          val buttons = actionButtons(gui).map(button => button.getText -> button).toMap
          val initial = game.createBackup()
          buttons("Pass").fire()
          buttons("Take cards").fire()
          game.createBackup() shouldBe initial

          val attack = Card(6, "♥")
          val defense = Card(8, "♥")
          controller.processPlayingCard(0) shouldBe Some(attack)
          controller.processBotMove()
          game.table shouldBe List(attack -> Some(defense))

          buttons("Undo").fire()
          game.table shouldBe List(attack -> None)
          gui.statusLabel.text.value shouldBe "BOT'S TURN"
          val awaitingDefense = game.createBackup()
          gui.handBox.delegate.getChildren.get(0).asInstanceOf[JavaImageView]
            .getOnMouseClicked.handle(null)
          game.createBackup() shouldBe awaitingDefense
          buttons("Redo").fire()
          game.table shouldBe List(attack -> Some(defense))
          gui.statusLabel.text.value shouldBe "YOUR TURN: ATTACK"

          buttons("Pass").fire()
          game.discardPile should contain allOf (attack, defense)
          game.attacker shouldBe game.player2
          game.table shouldBe List(Card(10, "♦") -> None)
          gui.statusLabel.text.value shouldBe "YOUR TURN: DEFEND"

          buttons("Take cards").fire()
          game.player1.getHand should contain(Card(10, "♦"))
          game.table shouldBe List(Card(11, "♦") -> None)
        } finally {
          stage.close()
        }
      }
    }

    "display the result of a completed game" in {
      val attack = Card(6, "♥")
      val defense = Card(8, "♥")
      val cases = List(
        (List(attack), List(defense, Card(7, "♣")), "YOU WIN!"),
        (List(attack, Card(7, "♣")), List(defense), "YOU LOSE!"),
        (List(attack), List(defense), "DRAW!")
      )

      onFxThread {
        cases.foreach { case (humanHand, botHand, expected) =>
          val game = new Game(new Player(humanHand), new Player(botHand), new Deck(Nil), Card(14, "♠"))
          val controller = new GameController(game)
          val stage = new Stage()
          val gui = new GUI(controller)
          gui.show(stage)

          try {
            gui.handBox.delegate.getChildren.get(0).asInstanceOf[JavaImageView]
              .getOnMouseClicked.handle(null)
            actionButtons(gui).find(_.getText == "Pass").get.fire()

            gui.statusLabel.text.value shouldBe expected
            gui.tableBox.children.size shouldBe 0
          } finally {
            stage.close()
          }
        }
      }
    }

    "refresh after an observed move and unsubscribe when the stage closes" in {
      val game = createGame()
      val controller = new GameController(game)

      val (gui, stage) = onFxThread {
        val stage = new Stage()
        val gui = new GUI(controller)
        gui.show(stage)
        (gui, stage)
      }

      onFxThread {
        controller.processPlayingCard(0)
      }

      onFxThread {
        gui.statusLabel.text.value shouldBe "BOT'S TURN"
        gui.handBox.children.size shouldBe 1

        stage.close()
      }

      // Save the displayed GUI state after closing the window.
      val handSizeAfterClose = onFxThread {
        gui.handBox.children.size
      }

      controller.undo()

      onFxThread {
        // The model changes, but the closed GUI must not refresh.
        game.player1.getHand.size shouldBe 2
        gui.handBox.children.size shouldBe handSizeAfterClose
      }
    }
  }
}
    

