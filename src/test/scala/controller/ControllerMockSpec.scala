package controller

import shared.CardInterface as Card
import model.*
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import util.Observer

class ControllerMockSpec extends AnyWordSpec with Matchers with MockFactory {
  "GameController" should {
    "return the selected card and restore the same memento on undo" in {
      val game = mock[GameInterface]
      val observer = mock[Observer]
      val controller = ControllerInterface(game, mock[BotStrategy], command.History.empty(), util.ObservableInterface.empty())
      controller.add(observer)
      val card = Card(9, "♦")
      val saved = TestBackup.empty
      inSequence {
        (() => game.isFinished).expects().returning(false)
        (() => game.isHumanTurn).expects().returning(true)
        (() => game.createBackup()).expects().returning(saved)
        (game.playAt).expects(3).returning(Some(card))
        (() => observer.update()).expects()
        (game.restoreBackup).expects(saved)
        (() => observer.update()).expects()
      }
      controller.processPlayingCard(3) shouldBe Some(card)
      controller.undo()
    }

    "use the first matching hand index and skip defense queries when attacking" in {
      val game = mock[GameInterface]
      val strategy = mock[BotStrategy]
      val controller = ControllerInterface(game, strategy, command.History.empty(), util.ObservableInterface.empty())
      val blocked = Card(6, "♥")
      val chosen = Card(9, "♣")
      // Synthetic duplicates distinguish first and last match in the original hand.
      (() => game.isBotTurn).expects().returning(true)
      (() => game.botHand).expects().returning(List(blocked, chosen, chosen))
      (() => game.isDefendState).expects().returning(false)
      (game.canAttack).expects(blocked).returning(false)
      (game.canAttack).expects(chosen).twice().returning(true)
      (() => game.pendingAttack).expects().never()
      (() => game.getTrumpCard).expects().returning(Card(8, "♦"))
      (strategy.chooseCard).expects(List(chosen, chosen), None, "♦").returning(Some(chosen))
      (() => game.createBackup()).expects().returning(TestBackup.empty)
      (game.playAt).expects(1).returning(Some(chosen))
      controller.processBotMove()
    }

    "leave history and observers untouched on rejection" in {
      val game = mock[GameInterface]
      val controller = ControllerInterface(game, mock[BotStrategy], command.History.empty(), util.ObservableInterface.empty())
      (() => game.isFinished).expects().returning(false)
      (() => game.isHumanTurn).expects().returning(true)
      (() => game.createBackup()).expects().returning(TestBackup.empty)
      val observer = mock[Observer]
      controller.add(observer)
      (game.playAt).expects(-1).returning(None)
      controller.processPlayingCard(-1) shouldBe None
      controller.remove(observer)
      val output = new java.io.ByteArrayOutputStream()
      Console.withOut(output)(controller.undo())
      output.toString should include("Nothing to undo")
    }
  }
}
