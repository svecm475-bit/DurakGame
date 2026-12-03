package view

import controller.GameController
import model.GameResult
import util.Observer

import scala.io.StdIn.readLine
class TUI(val controller: GameController) extends Observer{

  def displayGame() : Unit = {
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
  
  def gameLoop(): Unit =
    val input = readLine()

    input match {
      case "exit" | "q" =>
        println("Exiting...")

      case "show" | "0" =>
        displayGame()
        if (!controller.isGameFinished) controller.debugPlayers()

      case "play" | "1" | "take" | "4" | "pass" | "5" if controller.isGameFinished =>
        println("The game is over.")

      case "play" | "1" =>
        if (controller.isHumanTurn) {
          println("Choose index of the card you want to play:")
          val index = readLine().toInt

          val playedCard = controller.processPlayingCard(index)

          if (playedCard.isDefined) {
            controller.processBotMove()
          }
        } else {
          println("It's the bot's turn!")
        }
      case "undo" | "2" =>
        controller.undo()
      case "redo" | "3" =>
        controller.redo()
      case "take" | "4" =>
        val success = controller.takeCards()

        if (success){
          controller.processBotMove()
        } else {
          println("You cannot take cards now")
        }
      case "pass" | "5" =>
        val success = controller.pass()
        if(success){
          controller.processBotMove()
        } else {
          println("You cannot pass now")
        }
      case _ =>
        println("Unknown command")
    }

    if input != "exit" && input != "q" then gameLoop()

  def update(): Unit =
    displayGame()
}
