package model

import shared.CardInterface as Card
import model.impl.*
import command.Command
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

class PlayCardCommandSpec extends AnyWordSpec with Matchers {

  private def createGame(): Game = {
    val human = new Player(List(Card(10, "♥"), Card(6, "♣")))
    val bot = new Player(List(Card(7, "♥"), Card(8, "♦")))
    val trump = Card(14, "♠")
    new Game(human, bot, new Deck(List(trump)), trump)
  }

  "PlayCardCommand" should {

    "reject defense without a pending attack and preserve the hand" in {
      val game = createGame()
      game.state = new DefendState()
      val before = game.createBackup()
      Command.play(game, 0).execute() shouldBe None
      game.createBackup() shouldBe before
    }

    "play a card successfully" in {
      val game = createGame()
      val firstCard = game.attacker.getHand.head
      val command = Command.play(game, 0)

      command.execute() shouldBe Some(firstCard)
      game.attackingCard shouldBe Some(firstCard)
      game.attacker.getHand should not contain firstCard
      game.state shouldBe a[DefendState]
    }

    "restore the game after undo" in {
      val game = createGame()
      val command = Command.play(game, 0)

      val originalHand = game.player1.getHand
      val originalState = game.state
      val originalDeck = game.deck.list

      command.execute() shouldBe Some(Card(10, "♥"))

      game.player1.getHand should not be originalHand
      game.state shouldBe a[DefendState]

      command.undo()

      game.player1.getHand shouldBe originalHand
      game.state shouldBe originalState
      game.deck.list shouldBe originalDeck
      game.attackingCard shouldBe None
      game.defendingCard shouldBe None
    }

    "return None when card index is invalid" in {
      val game = createGame()
      val originalHand = game.player1.getHand
      val command = Command.play(game, 100)

      val output = new java.io.ByteArrayOutputStream()
      val result = Console.withOut(output)(command.execute())

      result shouldBe None
      output.toString("UTF-8") shouldBe empty
      game.player1.getHand shouldBe originalHand
      game.attackingCard shouldBe None
      game.state shouldBe a[AttackState]
    }

    "not restore the game when undo is called before execute" in {
      val game = createGame()
      val command = Command.play(game, 0)

      val originalHand = game.player1.getHand

      val output = new java.io.ByteArrayOutputStream()
      Console.withOut(output)(command.undo())

      output.toString("UTF-8") should include("Command was not executed")
      game.player1.getHand shouldBe originalHand
      game.state shouldBe a[AttackState]
    }

    "return None when no player is active" in {
      val game = createGame()
      game.state = new RoundFinishedState()

      val command = Command.play(game, 0)
      val result = command.execute()

      result shouldBe None
    }

    "reject an out-of-range index while defending" in {
      val game = createGame()
      Command.play(game, 0).execute() shouldBe Some(Card(10, "♥"))
      val before = game.createBackup()
      val command = Command.play(game, -1)

      command.execute() shouldBe None
      game.createBackup() shouldBe before
    }

    "return None when the player cannot play the selected card" in {
      val player = new Player(List(Card(7, "♥"))) {
        override def playCard(index: Int): Option[Card] = None
      }

      val baseGame = createGame()

      val game = new Game(
        player,
        baseGame.player2,
        baseGame.deck,
        baseGame.trumpCard
      )

      val command = Command.play(game, 0)
      val result = command.execute()

      result shouldBe None
      game.attackingCard shouldBe None
    }
    "reject a card that cannot beat the attacking card" in {
      val game = createGame()
      Command.play(game, 0).execute() shouldBe Some(Card(10, "♥"))
      val before = game.createBackup()
      val weakCard = Card(7, "♥")

      val command = Command.play(game, 0)

      command.execute() shouldBe None

      game.defender.getHand.head shouldBe weakCard
      game.createBackup() shouldBe before
      game.attackingCard shouldBe Some(Card(10, "♥"))
      game.defendingCard shouldBe None
      game.state shouldBe a[DefendState]
    }
  }
}
