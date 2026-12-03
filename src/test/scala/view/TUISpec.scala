
package view

import controller.GameController
import model.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.TUI

import java.io.{ByteArrayInputStream, ByteArrayOutputStream, PrintStream}

class TUISpec extends AnyWordSpec with Matchers {

  private def createTUI(): (Game, GameController, TUI) = {
    val game = Game.startGame()
    val controller = new GameController(game)
    val tui = new TUI(controller)

    (game, controller, tui)
  }

  private def captureOutput(action: => Unit): String = {
    val output = new ByteArrayOutputStream()
    val stream = new PrintStream(output, true, "UTF-8")

    try {
      Console.withOut(stream) {
        action
      }

      output.toString("UTF-8")
    } finally {
      stream.close()
    }
  }

  private def runCommands(tui: TUI, commands: String): String = {
    val input = new ByteArrayInputStream(commands.getBytes("UTF-8"))

    try {
      captureOutput {
        Console.withIn(input) {
          tui.gameLoop()
        }
      }
    } finally {
      input.close()
    }
  }

  "view.TUI" should {

    "display the current game field" in {
      val (game, _, tui) = createTUI()

      val result = captureOutput {
        tui.displayGame()
      }

      result should include("CARD GAME: DURAK")
      result should include("Opponent cards: 6")
      result should include("TABLE: Empty")
      result should include("YOUR HAND:")
      result should include("[0] show cards")
      result should include("[1] play card")
      result should include("[2] undo last move")
      result should include("[3] redo last move")
      result should include(game.trumpCard.toString)
    }

    "display every table pair in order, including an unanswered attack" in {
      val (game, _, tui) = createTUI()
      game.table = List(
        Card(7, "♥") -> Some(Card(10, "♥")),
        Card(10, "♣") -> Some(Card(11, "♣")),
        Card(11, "♦") -> None
      )

      val result = captureOutput(tui.displayGame())

      result should include(
        "TABLE:\n\n  Attack:   7♥    10♣     J♦\n  Defend:  10♥     J♣      -"
      )
    }

    "reject an early pass and accept command 5 after defense" in {
      val (game, _, tui) = createTUI()
      val attack = Card(7, "♥")
      val defense = Card(10, "♥")
      game.player1.hand = List(attack)
      game.player2.hand = List(defense, Card(8, "♣"))

      val result = runCommands(tui, "pass\n1\n0\n5\nq\n")

      result should include("You cannot pass now")
      game.discardPile shouldBe List(attack, defense)
      game.attacker shouldBe game.player2
      game.table shouldBe List(Card(8, "♣") -> None)

      runCommands(tui, "2\n2\nq\n")
      game.table shouldBe List(attack -> Some(defense))
      game.attacker shouldBe game.player1
      game.discardPile shouldBe empty

      runCommands(tui, "3\n3\nq\n")
      game.table shouldBe List(Card(8, "♣") -> None)
      game.attacker shouldBe game.player2
      game.discardPile shouldBe List(attack, defense)
    }

    "show the outcome and disable game actions while keeping show and exit available" in {
      val attack = Card(7, "♥")
      val defense = Card(10, "♥")
      val human = new Player(List(attack))
      val bot = new Player(List(defense, Card(8, "♣")))
      val game = new Game(human, bot, new Deck(Nil), Card(14, "♠"))
      val controller = new GameController(game)
      val tui = new TUI(controller)
      controller.add(tui)

      val result = runCommands(tui, "play\n0\npass\nshow\n1\n4\n5\nq\n")
      val banner = "========================\n      YOU WIN!\n========================"

      result should include(banner)
      val finishedOutput = result.substring(result.indexOf(banner))
      finishedOutput should include("TABLE: Empty")
      finishedOutput should include("Exiting...")
      finishedOutput.linesIterator.count(_ == "The game is over.") shouldBe 3
      finishedOutput should not include "[1] play card"
      finishedOutput should not include "[4] take cards"
      finishedOutput should not include "[5] pass"
      finishedOutput should not include "Choose index"

      val replay = runCommands(tui, "undo\nredo\nq\n")
      replay.indexOf("YOUR TURN: ATTACK") should be < replay.indexOf(banner)
      replay should include(banner)
    }

    "show the defeat and draw banners" in {
      val attack = Card(7, "♥")
      val defense = Card(10, "♥")
      val trump = Card(14, "♠")
      val defeat = new Game(new Player(List(defense)), new Player(Nil), new Deck(Nil), trump)
      defeat.attacker = defeat.player2
      defeat.defender = defeat.player1
      defeat.table = List(attack -> None)
      defeat.finishRound(successfulDefense = false)

      val draw = new Game(new Player(Nil), new Player(Nil), new Deck(Nil), trump)
      draw.table = List(attack -> Some(defense))
      draw.finishRound(successfulDefense = true)

      runCommands(new TUI(new GameController(defeat)), "show\nq\n") should include(
        "========================\n      YOU LOSE!\n========================"
      )
      runCommands(new TUI(new GameController(draw)), "show\nq\n") should include(
        "========================\n       DRAW!\n========================"
      )
    }

    "display the updated field when notified" in {
      val (_, controller, tui) = createTUI()
      controller.add(tui)

      val result = captureOutput {
        controller.processPlayingCard(0)
      }

      result should include("CARD GAME: DURAK")
    }

    "display the game when the user enters show" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "show\nq\n")

      result should include("CARD GAME: DURAK")
      result should include("YOUR HAND:")
      result should include("Exiting...")
    }

    "process a card when the user enters play" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "play\n0\nq\n")

      result should include("Choose index")
      result should include("Exiting...")
      result should not include "Unknown command"
    }

    "handle an unknown command" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "unknown\nq\n")

      result should include("Unknown command")
      result should include("Exiting...")
    }

    "exit when the user enters exit" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "exit\n")

      result should include("Exiting...")
    }

    "exit when the user enters q" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "q\n")

      result should include("Exiting...")
    }

    "show when the user enters 0" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "0\nq\n")

      result should include("CARD GAME: DURAK")
      result should include("YOUR HAND:")
      result should include("Exiting...")
    }

    "play when the user enters 1" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "1\n0\nq\n")

      result should include("Choose index")
      result should include("Exiting...")
      result should not include "Unknown command"
    }

    "handle undo when the user enters undo" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "undo\nq\n")

      result should not include "Unknown command"
      result should include("Exiting...")
    }

    "handle undo when the user enters 2" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "2\nq\n")

      result should not include "Unknown command"
      result should include("Exiting...")
    }

    "handle redo when the user enters redo" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "redo\nq\n")

      result should not include "Unknown command"
      result should include("Exiting...")
    }

    "handle redo when the user enters 3" in {
      val (_, _, tui) = createTUI()

      val result = runCommands(tui, "3\nq\n")

      result should not include "Unknown command"
      result should include("Exiting...")
    }
  }
}

