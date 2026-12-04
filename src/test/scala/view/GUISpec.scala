
package view

import controller.GameController
import model.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import javafx.scene.control.Button as JavaButton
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
          gui.opponentLabel.text.value should include("Opponent cards:  1")
          gui.deckLabel.text.value should include("Cards in deck: 8")
          gui.trumpLabel.text.value should include("Trump: A♠")

          gui.handBox.children.size shouldBe 2
          gui.tableBox.children.size shouldBe 0

          game.table = List((Card(6, "♥"), None))
          game.state = new DefendState()
          game.attacker = game.player2
          game.defender = game.player1

          gui.refresh()

          gui.tableBox.children.size shouldBe 2

          gui.tableBox.delegate.getChildren.get(0)
            .asInstanceOf[javafx.scene.control.Label]
            .getText shouldBe "6♥"

          gui.tableBox.delegate.getChildren.get(1)
            .asInstanceOf[javafx.scene.control.Label]
            .getText shouldBe "-"

          game.table = List((Card(6, "♥"), Some(Card(8, "♥"))))

          gui.refresh()

          gui.tableBox.delegate.getChildren.get(1)
            .asInstanceOf[javafx.scene.control.Label]
            .getText shouldBe "8♥"

          game.table = List.empty
          game.state = new AttackState()
          game.attacker = game.player1
          game.defender = game.player2

          gui.refresh()

          gui.tableBox.children.size shouldBe 0
          gui.handBox.children.size shouldBe 2

          val center = gui.root.delegate.getCenter.asInstanceOf[javafx.scene.layout.VBox]
          center.getChildren.getFirst.asInstanceOf[javafx.scene.control.Label].getText shouldBe "Game Table"
          val bottom = gui.root.delegate.getBottom.asInstanceOf[javafx.scene.layout.VBox]
          bottom.getChildren.getFirst.asInstanceOf[javafx.scene.control.Label].getText shouldBe "Your Hand"
          val actions = bottom.getChildren.get(2).asInstanceOf[javafx.scene.layout.HBox].getChildren
          val buttons = List.tabulate(actions.size())(index => actions.get(index).asInstanceOf[JavaButton])
          buttons.map(_.getText) shouldBe List("Pass", "Take cards", "Undo", "Redo")
          def fire(index: Int): Unit = buttons(index).fire()

          gui.handBox.delegate.getChildren.get(0).asInstanceOf[JavaButton].fire()
          gui.handBox.children.size shouldBe 1
          game.table shouldBe List(Card(6, "♥") -> Some(Card(8, "♥")))
          fire(2)
          game.table shouldBe List(Card(6, "♥") -> None)
          fire(3)
          game.table shouldBe List(Card(6, "♥") -> Some(Card(8, "♥")))
          val defended = game.createBackup()
          fire(1)
          game.createBackup() shouldBe defended
          fire(0)
          game.discardPile shouldBe List(Card(6, "♥"), Card(8, "♥"))
          val nextAttack = Card(10, "♦")
          game.pendingAttack shouldBe Some(nextAttack)
          val beforeTake = game.createBackup()
          gui.handBox.delegate.getChildren.get(0).asInstanceOf[JavaButton].fire()
          game.createBackup() shouldBe beforeTake
          fire(0)
          game.createBackup() shouldBe beforeTake
          fire(1)
          game.player1.getHand should contain(nextAttack)
          game.pendingAttack shouldBe Some(Card(11, "♦"))
        } finally stage.close()
      }
    }

    "keep the game and history intact when actions are rejected on the bot's turn" in {
      val game = createGame()
      val controller = new GameController(game)
      onFxThread {
        val gui = new GUI(controller)
        val stage = new Stage()
        gui.show(stage)
        try {
          val bottom = gui.root.delegate.getBottom.asInstanceOf[javafx.scene.layout.VBox]
          val actions = bottom.getChildren.get(2).asInstanceOf[javafx.scene.layout.HBox]
          def fire(index: Int): Unit =
            actions.getChildren.get(index).asInstanceOf[JavaButton].fire()

          gui.handBox.delegate.getChildren.getFirst.asInstanceOf[JavaButton].fire()
          val defended = game.table
          fire(2)
          val pendingDefense = game.createBackup()
          game.pendingAttack shouldBe Some(Card(6, "♥"))
          gui.statusLabel.text.value shouldBe "BOT'S TURN"

          fire(0)
          fire(1)
          gui.handBox.delegate.getChildren.getFirst.asInstanceOf[JavaButton].fire()

          game.createBackup() shouldBe pendingDefense
          fire(3)
          game.table shouldBe defended
          gui.statusLabel.text.value shouldBe "YOUR TURN: ATTACK"
        } finally stage.close()
      }
    }

    "play the displayed card when a terminal move has shifted its index" in {
      val first = Card(6, "♥")
      val second = Card(6, "♣")
      val third = Card(9, "♣")
      val defense = Card(8, "♥")
      val game = new Game(
        new Player(List(first, second, third)),
        new Player(List(defense, Card(7, "♣"))),
        new Deck(Nil),
        Card(14, "♠")
      )
      val controller = new GameController(game)
      onFxThread {
        val gui = new GUI(controller)
        val stage = new Stage()
        gui.show(stage)
        try {
          val firstButton = gui.handBox.delegate.getChildren.getFirst.asInstanceOf[JavaButton]
          val secondButton = gui.handBox.delegate.getChildren.get(1).asInstanceOf[JavaButton]
          controller.processPlayingCard(0) shouldBe Some(first)
          controller.processBotMove()
          val beforeStaleClick = game.createBackup()

          firstButton.fire()
          game.createBackup() shouldBe beforeStaleClick
          secondButton.fire()

          game.player1.getHand shouldBe List(third)
          game.table shouldBe List(first -> Some(defense), second -> Some(Card(7, "♣")))
        } finally stage.close()
      }
    }

    "show the game result after victory, defeat and draw" in {
      val attack = Card(6, "♥")
      val defense = Card(8, "♥")
      val spare = Card(7, "♣")
      val cases = List(
        (List(attack), List(defense, spare), GameResult.HumanWon, "YOU WIN!"),
        (List(attack, spare), List(defense), GameResult.BotWon, "YOU LOSE!"),
        (List(attack), List(defense), GameResult.Draw, "DRAW!")
      )
      cases.foreach { case (human, bot, result, message) =>
        onFxThread {
          val game = new Game(new Player(human), new Player(bot), new Deck(Nil), Card(14, "♠"))
          val controller = new GameController(game)
          val gui = new GUI(controller)
          val stage = new Stage()
          gui.show(stage)
          try {
            gui.handBox.delegate.getChildren.getFirst.asInstanceOf[JavaButton].fire()
            val bottom = gui.root.delegate.getBottom.asInstanceOf[javafx.scene.layout.VBox]
            val actions = bottom.getChildren.get(2).asInstanceOf[javafx.scene.layout.HBox]
            actions.getChildren.getFirst.asInstanceOf[JavaButton].fire()

            controller.getResult shouldBe result
            gui.statusLabel.text.value shouldBe message
            gui.tableBox.children.size shouldBe 0
          } finally stage.close()
        }
      }
    }

    "refresh after an observed move and unsubscribe when the stage closes" in {
      val controller = new GameController(createGame())
      val (gui, stage) = onFxThread {
        val gui = new GUI(controller)
        val stage = new Stage()
        gui.show(stage)
        (gui, stage)
      }

      try {
        controller.processPlayingCard(0) shouldBe Some(Card(6, "♥"))
        onFxThread {
          gui.statusLabel.text.value shouldBe "BOT'S TURN"
          gui.handBox.children.size shouldBe 1
          stage.close()
        }
        controller.undo()
        onFxThread { gui.handBox.children.size shouldBe 1 }
      } finally onFxThread { stage.close() }
    }
  }
}
