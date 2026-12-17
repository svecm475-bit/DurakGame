package view.impl

import view.*
import controller.ControllerInterface
import shared.GameResult
import scala.annotation.tailrec
import scala.io.StdIn.readLine

private[view] final class TerminalView(controller: ControllerInterface) extends TUI{

  def displayGame(): Unit = controller.synchronized {
    print("\u001b[H\u001b[2J")
    Console.flush()

    println(DurakField.displayField(
      trumpCard = controller.getTrumpCard,
      cardsInDeck = controller.getCardsInDeck,
      opponentCardsCount = controller.getOpponentCardsCount,
      table = controller.getTable,
      playerHand = controller.getPlayerHand
    ))
    controller.getResult match {
      case GameResult.InProgress =>
        println(controller.getTurnMessage)
        println("[0] show cards\n[1] play card\n[2] undo last move\n[3] redo last move\n[4] take cards\n[5] pass\n")
      case GameResult.HumanWon => displayResult("      YOU WIN!")
      case GameResult.BotWon => displayResult("      YOU LOSE!")
      case GameResult.Draw => displayResult("       DRAW!")
    }
  }

  private def displayResult(message: String): Unit = {
    println(s"========================\n$message\n========================")
    println("[0] show cards\n[2] undo last move\n[3] redo last move\n[q] exit\n")
  }
  
  @tailrec
  final def gameLoop(): Unit =
    readLine() match {
      case null => ()

      case "exit" | "q" =>
        println("Exiting...")

      case input =>
        processCommand(input)
        gameLoop()
    }

  private def processCommand(input: String): Unit =
    input match {
      case "show" | "0" =>
        displayGame()
        if (!controller.isGameFinished) controller.debugPlayers()

      case "play" | "1" | "take" | "4" | "pass" | "5" if controller.isGameFinished =>
        println("The game is over.")

      case "play" | "1" =>
        if (controller.isHumanTurn) {
          println("Choose index of the card you want to play:")
          Option(readLine()).flatMap(_.trim.toIntOption) match {
            case Some(index) => controller.synchronized {
              if (controller.processPlayingCard(index).isDefined) {
                controller.processBotMove()
              }
            }
            case None => println("Enter a valid card index")
          }
        } else {
          println("It's the bot's turn!")
        }
      case "undo" | "2" => controller.synchronized {
        controller.undo()
      }
      case "redo" | "3" => controller.synchronized {
        controller.redo()
      }
      case "take" | "4" => controller.synchronized {
        val success = controller.takeCards()

        if (success){
          controller.processBotMove()
        } else {
          println("You cannot take cards now")
        }
      }
      case "pass" | "5" => controller.synchronized {
        val success = controller.pass()
        if(success){
          controller.processBotMove()
        } else {
          println("You cannot pass now")
        }
      }
      case _ =>
        println("Unknown command")
    }

  def update(): Unit =
    displayGame()
}
