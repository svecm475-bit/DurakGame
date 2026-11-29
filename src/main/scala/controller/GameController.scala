package controller

import command.{PlayCardCommand, UndoMechanism}
import model.{Card, Game}
import util.Observable

import scala.util.{Failure, Success, Try}

class GameController (game: Game) extends Observable{
  private val undoMechanism = new UndoMechanism()
  def processPlayingCard(index: Int): Option[Card] = {
    val command = new PlayCardCommand(game, index)

    Try(undoMechanism.doStep(command)) match {
      case Success(Some(_)) =>
        notifyObservers()
        command.getPlayedCard
      case Success(None) =>
        println("Cannot play card")
        None

      case Failure(_) =>
        println("Something went wrong")
        None
    }
  }

  def undo(): Unit = {
    Try {
      undoMechanism.undoStep()
      notifyObservers()
    } match {
      case Success(_) => ()
      case Failure(_) => println("Undo failed")
    }
  }

  def redo(): Unit = {
    Try {
      undoMechanism.redoStep()
      notifyObservers()
    } match {
      case Success(_) => ()
      case Failure(_) => println("Redo failed")
    }
  }

  def getPlayerHand: List[Card] = {
    game.player1.getHand
  }

  def finishRound(successfulDefense: Boolean): Unit = {
    game.finishRound(successfulDefense)
    notifyObservers()
  }
  def getTrumpCard: Card = game.trumpCard

  def getCardsInDeck: Int = game.deck.getSize

  def getOpponentCardsCount: Int = game.player2.getHandSize

  def getAttackingCard: Option[Card] = game.attackingCard

  def getDefendingCard: Option[Card] = game.defendingCard
}
