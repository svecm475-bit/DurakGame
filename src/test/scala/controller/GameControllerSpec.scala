
package controller

import model.{AttackState, Card, Deck, DefendState, Game, Player}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import util.Observer

import java.io.ByteArrayOutputStream

class GameControllerSpec extends AnyWordSpec with Matchers {

  // Creates a predictable game for testing
  private def createGame(): Game = {
    val player1 = new Player(List(
      Card(7, "♥"),
      Card(8, "♣"),
      Card(9, "♦")
    ))

    val player2 = new Player(List(
      Card(6, "♠"),
      Card(10, "♥")
    ))

    val deck = Deck.createFull36Deck()
    val trumpCard = Card(14, "♠")

    new Game(player1, player2, deck, trumpCard)
  }

  "GameController" should {

    "return the player's hand" in {
      val game = createGame()
      val controller = new GameController(game)

      controller.getPlayerHand shouldBe List(
        Card(7, "♥"),
        Card(8, "♣"),
        Card(9, "♦")
      )
    }

    "return the trump card" in {
      val game = createGame()
      val controller = new GameController(game)

      controller.getTrumpCard shouldBe game.trumpCard
    }

    "return the number of cards in the deck" in {
      val game = createGame()
      val controller = new GameController(game)

      controller.getCardsInDeck shouldBe game.deck.getSize
    }

    "return the number of opponent cards" in {
      val game = createGame()
      val controller = new GameController(game)

      controller.getOpponentCardsCount shouldBe 2
    }

    "return an empty attacking card initially" in {
      val controller = new GameController(createGame())

      controller.getAttackingCard shouldBe None
    }

    "return an empty defending card initially" in {
      val controller = new GameController(createGame())

      controller.getDefendingCard shouldBe None
    }

    "return the attacking card after it changes" in {
      val game = createGame()
      val controller = new GameController(game)

      val card = Card(7, "♥")
      game.attackingCard = Some(card)

      controller.getAttackingCard shouldBe Some(card)
    }

    "return the defending card after it changes" in {
      val game = createGame()
      val controller = new GameController(game)

      val card = Card(8, "♥")
      game.defendingCard = Some(card)

      controller.getDefendingCard shouldBe Some(card)
    }

    "play a valid card and update the game" in {
      val game = createGame()
      val controller = new GameController(game)

      val result = controller.processPlayingCard(0)

      result shouldBe Some(Card(7, "♥"))
      controller.getAttackingCard shouldBe Some(Card(7, "♥"))
      controller.getPlayerHand shouldBe List(
        Card(8, "♣"),
        Card(9, "♦")
      )
    }

    "play a valid card when the game is in DefendState" in {
      val game = createGame()
      val controller = new GameController(game)

      game.state = new DefendState()

      val expectedCard = game.defender.getHand.head
      val result = controller.processPlayingCard(0)

      result shouldBe Some(expectedCard)
      controller.getDefendingCard shouldBe Some(expectedCard)
      game.defender.getHand should not contain expectedCard
      game.state shouldBe a[AttackState]
    }

    "notify observers after a successful move" in {
      val controller = new GameController(createGame())

      var notificationCount = 0

      val observer = new Observer {
        override def update(): Unit = {
          notificationCount += 1
        }
      }

      controller.add(observer)
      controller.processPlayingCard(0)

      notificationCount shouldBe 1
    }

    "not change the game when the card index is invalid" in {
      val game = createGame()
      val controller = new GameController(game)

      val originalHand = controller.getPlayerHand

      val result = controller.processPlayingCard(99)

      result shouldBe None
      controller.getPlayerHand shouldBe originalHand
      controller.getAttackingCard shouldBe None
    }

    "not notify observers after an invalid move" in {
      val controller = new GameController(createGame())

      var notificationCount = 0

      val observer = new Observer {
        override def update(): Unit = {
          notificationCount += 1
        }
      }

      controller.add(observer)
      controller.processPlayingCard(99)

      notificationCount shouldBe 0
    }

    "finish a round and notify observers" in {
      val game = createGame()
      val controller = new GameController(game)

      game.attackingCard = Some(Card(7, "♥"))
      game.defendingCard = Some(Card(8, "♥"))

      controller.finishRound(true)

      game.discardPile should contain(Card(7, "♥"))
      game.discardPile should contain(Card(8, "♥"))

      game.attackingCard shouldBe None
      game.defendingCard shouldBe None
      game.state shouldBe a[AttackState]
    }

    "undo the last played card" in {
      val game = createGame()
      val controller = new GameController(game)

      val originalHand = game.player1.getHand

      controller.processPlayingCard(0)

      game.player1.getHand.size shouldBe originalHand.size - 1
      game.state shouldBe a[DefendState]

      controller.undo()

      game.player1.getHand shouldBe originalHand
      game.attackingCard shouldBe None
      game.state shouldBe a[AttackState]
    }

    "redo the last undone card" in {
      val game = createGame()
      val controller = new GameController(game)

      controller.processPlayingCard(0)
      controller.undo()
      controller.redo()

      game.player1.getHand.size shouldBe 2
      game.attackingCard shouldBe Some(Card(7, "♥"))
      game.state shouldBe a[DefendState]
    }

    "print an error message for an invalid card" in {
      val game = createGame()
      val controller = new GameController(game)

      val output = new java.io.ByteArrayOutputStream()

      Console.withOut(output) {
        controller.processPlayingCard(100)
      }

      output.toString("UTF-8") should include("Cannot play card")
    }
    "should handle undo failure" in {
      val game = Game.startGame()
      val controller = new GameController(game)

      controller.processPlayingCard(0)

      controller.add(new Observer {
        override def update(): Unit = {
          throw new RuntimeException()
        }
      })

      controller.undo()
    }
    "should handle redo failure" in {
      val game = Game.startGame()
      val controller = new GameController(game)

      controller.processPlayingCard(0)
      controller.undo()

      controller.add(new Observer {
        override def update(): Unit = {
          throw new RuntimeException()
        }
      })

      controller.redo()
    }
    "should handle playing card failure" in {
      val controller = new GameController(null)

      val output = new ByteArrayOutputStream()
      Console.withOut(output) {
        val result = controller.processPlayingCard(0)
        result shouldBe None
      }

      output.toString("UTF-8") should include("Something went wrong")
    }
  }
}

