package model

import shared.{CardInterface as Card, GameResult}
import model.impl.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class GameResultSpec extends AnyWordSpec with Matchers {
  private val attack = Card(7, "♥")
  private val defense = Card(10, "♥")
  private val spare = Card(8, "♣")
  private val trump = Card(14, "♠")

  private def createGame(human: List[Card], bot: List[Card], deck: List[Card] = Nil): Game =
    new Game(new Player(human), new Player(bot), new Deck(deck), trump)

  "Resolving the result after a round" should {
    "give the human a win after a successful defense leaves only the bot with cards" in {
      val game = createGame(List(attack), List(defense, spare))
      game.playCard(game.player1.playCard(0).get)
      game.playCard(game.player2.playCard(0).get)

      game.deck.getSize shouldBe 0
      game.player1.getHand shouldBe empty
      game.allCardsDefended shouldBe true
      game.result shouldBe GameResult.InProgress

      game.finishRound(successfulDefense = true)

      game.result shouldBe GameResult.HumanWon
      game.discardPile shouldBe List(attack, defense)
      game.table shouldBe empty
      game.state.currentPlayer(game) shouldBe None
    }

    "give the bot a win after the human takes the bot's last card" in {
      val game = createGame(List(spare), List(attack))
      game.attacker = game.player2
      game.defender = game.player1
      game.playCard(game.player2.playCard(0).get)

      game.result shouldBe GameResult.InProgress
      game.pendingAttack shouldBe Some(attack)

      game.finishRound(successfulDefense = false)

      game.result shouldBe GameResult.BotWon
      game.player1.getHand shouldBe List(spare, attack)
      game.table shouldBe empty
    }

    "declare a draw after both players use their last card in a successful defense" in {
      val game = createGame(List(attack), List(defense))
      game.playCard(game.player1.playCard(0).get)
      game.playCard(game.player2.playCard(0).get)

      game.result shouldBe GameResult.InProgress
      game.finishRound(successfulDefense = true)

      game.result shouldBe GameResult.Draw
      game.table shouldBe empty
      game.state.currentPlayer(game) shouldBe None
    }

    "keep playing after an empty hand is refilled and cards remain in the deck" in {
      val stock = (6 to 13).map(Card(_, "♦")).toList
      val game = createGame(List(attack), List(defense, spare, Card(9, "♣"), Card(10, "♣"),
        Card(11, "♣"), Card(12, "♣")), stock)
      game.playCard(game.player1.playCard(0).get)
      game.playCard(game.player2.playCard(0).get)

      game.player1.getHand shouldBe empty
      game.result shouldBe GameResult.InProgress
      game.finishRound(successfulDefense = true)

      game.player1.getHand shouldBe stock.take(6)
      game.deck.list shouldBe stock.drop(7)
      game.result shouldBe GameResult.InProgress
      game.state.currentPlayer(game) shouldBe Some(game.player2)
    }

    "keep playing when the last draw gives an empty-handed player a card" in {
      val game = createGame(List(attack), List(defense, spare), List(trump))
      game.playCard(game.player1.playCard(0).get)
      game.playCard(game.player2.playCard(0).get)

      game.finishRound(successfulDefense = true)

      game.deck.getSize shouldBe 0
      game.player1.getHand shouldBe List(trump)
      game.player2.getHand shouldBe List(spare)
      game.result shouldBe GameResult.InProgress
      game.state.currentPlayer(game) shouldBe Some(game.player2)
    }

    "keep a settled game in progress while the deck still contains a card" in {
      val game = createGame(Nil, List(spare), List(trump))
      game.state = new RoundFinishedState()

      game.advanceAfterRound()

      game.result shouldBe GameResult.InProgress
      game.state.currentPlayer(game) shouldBe Some(game.player1)
      game.deck.list shouldBe List(trump)
    }

    "start another round with an empty deck when both players still have cards" in {
      val game = createGame(List(attack, spare), List(defense))
      game.playCard(game.player1.playCard(0).get)
      game.finishRound(successfulDefense = false)

      game.result shouldBe GameResult.InProgress
      game.state.currentPlayer(game) shouldBe Some(game.player1)
      game.table shouldBe empty
    }

    "keep the terminal state when asked to play or restart the round" in {
      val game = createGame(List(attack), List(spare))
      game.playCard(game.player1.playCard(0).get)
      game.finishRound(successfulDefense = false)
      val finished = game.createBackup()

      game.changeState(RoundStarted)
      game.playCard(spare)
      game.finishRound(successfulDefense = true)

      game.canAttack(spare) shouldBe false
      game.createBackup() shouldBe finished
      game.result shouldBe GameResult.HumanWon
    }
  }
}
