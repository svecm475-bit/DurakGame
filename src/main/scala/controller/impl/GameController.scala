package controller.impl

import controller.*
import command.{Command, History}
import model.{BotStrategy, GameInterface}
import shared.{CardInterface, GameResult}
import util.{ObservableInterface, Observer}
import scala.util.{Failure, Success, Try}

private[controller] final class GameController(
  game: GameInterface,
  botStrategy: BotStrategy,
  undoMechanism: History,
  observable: ObservableInterface
) extends ControllerInterface {

  def add(observer: Observer): Unit =
    observable.add(observer)

  def remove(observer: Observer): Unit =
    observable.remove(observer)

  def notifyObservers(): Unit =
    observable.notifyObservers()

  private def executeCardMove(index: Int): Option[CardInterface] = {
    val command = Command.play(game, index)

    Try(undoMechanism.doStep(command)) match {
      case Success(played @ Some(_)) =>
        notifyObservers()
        played
      case Success(None) =>
        println("Cannot play card")
        None

      case Failure(_) =>
        println("Something went wrong")
        None
    }
  }

  def processPlayingCard(index: Int): Option[CardInterface] = {
    if (game.isFinished) {
      None
    } else if (isHumanTurn) {
      executeCardMove(index)
    } else {
      println("It's the bot's turn!")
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

  def processBotMove(): Unit = {
    if (game.isBotTurn) {
      val hand = game.botHand
      val isDefending = game.isDefendState
      val legalCards = if (isDefending) hand else hand.filter(game.canAttack)
      val attack = if (isDefending) game.pendingAttack else None

      botStrategy.chooseCard(legalCards, attack, game.getTrumpCard.suit) match {
        case Some(card) if legalCards.contains(card) =>
          executeCardMove(hand.indexOf(card))
        case None if isDefending && attack.isDefined =>
          finishRound(false)
        case None if game.allCardsDefended =>
          finishRound(true)
        case _ => ()
      }
    }
  }

  def debugPlayers(): Unit = {
    println(s"Human hand: ${game.humanHand}")
    println(s"Bot hand: ${game.botHand}")
    println(s"Current player is human: $isHumanTurn")
    println(s"Attacker is human: ${game.humanAttacks}")
  }

  def getTurnMessage: String = {
    if (game.isHumanTurn) {
      if (game.isDefendState)
        "YOUR TURN: DEFEND"
      else
        "YOUR TURN: ATTACK"
    } else {
      "BOT'S TURN"
    }
  }

  def takeCards(): Boolean = {
    val canTake = game.canTake

    if (canTake) finishRound(false)
    canTake
  }

  def pass(): Boolean = {
    val canPass = game.canPass

    if (canPass) finishRound(true)
    canPass
  }

  def isHumanTurn: Boolean = {
    game.isHumanTurn
  }

  def getPlayerHand: List[CardInterface] = {
    game.humanHand
  }

  def finishRound(successfulDefense: Boolean): Unit = {
    undoMechanism.doStep(Command.finish(game, successfulDefense)).foreach { _ =>
      notifyObservers()
    }
  }

  def getResult: GameResult = game.result

  def isGameFinished: Boolean = game.isFinished

  def getTrumpCard: CardInterface = game.getTrumpCard

  def getCardsInDeck: Int = game.getCardsInDeck

  def getOpponentCardsCount: Int = game.botHand.size

  def getTable: List[(CardInterface, Option[CardInterface])] = game.getTable
}
