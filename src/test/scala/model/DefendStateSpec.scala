package model

import shared.CardInterface as Card
import model.impl.*
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers.*

class DefendStateSpec extends AnyFunSuite {

  test("should switch to AttackState when CardDefended event occurs") {
    val state = new DefendState

    state.handle(CardDefended) shouldBe a[AttackState]
  }

  test("should switch to RoundFinishedState when RoundFinished event occurs") {
    val state = new DefendState

    state.handle(RoundFinished) shouldBe a[RoundFinishedState]
  }

  test("should remain in DefendState for an unsupported event") {
    val state = new DefendState

    state.handle(CardAttacked) shouldBe state
  }

  test("should set the defending card when playing a card") {
    val game = Game.deal()
    val state = new DefendState
    val card = game.player1.getHand.head

    game.playCard(game.attacker.getHand.head)
    state.playCard(game, card)

    game.defendingCard shouldBe Some(card)
  }

  test("defend the first pending card and keep the defender active until all pairs are covered") {
    val first = Card(7, "♥")
    val second = Card(7, "♣")
    val firstDefense = Card(9, "♥")
    val secondDefense = Card(9, "♣")
    val game = new Game(new Player(Nil), new Player(List(firstDefense, secondDefense)),
      new Deck(Nil), Card(14, "♠"))
    game.state = new DefendState()
    game.table = List(first -> None, second -> None)

    game.playCard(firstDefense)

    game.table shouldBe List(first -> Some(firstDefense), second -> None)
    game.pendingAttack shouldBe Some(second)
    game.state.currentPlayer(game) shouldBe Some(game.defender)
    game.canAttack(Card(12, "♦")) shouldBe false

    game.playCard(secondDefense)
    game.table shouldBe List(first -> Some(firstDefense), second -> Some(secondDefense))
    game.state.currentPlayer(game) shouldBe Some(game.attacker)
  }

  test("leave the table and state unchanged when there is no pending attack") {
    val game = Game.deal()
    game.state = new DefendState()
    val before = game.createBackup()

    game.playCard(game.defender.getHand.head)

    game.createBackup() shouldBe before
  }
}
