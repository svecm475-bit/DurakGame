package controller

import command.{FinishRoundCommand, PlayCardCommand, UndoMechanism}
import model.{AttackState, BotStrategy, Card, DefendState, EasyStrategy, GameInterface, GameResult}
import util.Observable

import scala.util.{Failure, Success, Try}

class GameController (game: GameInterface,
                      botStrategy: BotStrategy = new EasyStrategy) extends Observable with ControllerInterface {
  private val undoMechanism = new UndoMechanism()

  private def executeCardMove(index: Int): Option[Card] = {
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

  def processPlayingCard(index: Int): Option[Card] = {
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
    if (game.getCurrentPlayer.contains(game.getPlayer2)) {
      val hand = game.getPlayer2.getHand
      val isDefending = game.isDefendState
      val legalCards = if (isDefending) hand else hand.filter(game.canAttack)
      val attack = if (isDefending) game.pendingAttack else None

      botStrategy.chooseCard(legalCards, attack, game.getTrumpSuit) match {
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
    println(s"Human hand: ${game.getPlayer1.getHand}")
    println(s"Bot hand: ${game.getPlayer2.getHand}")
    println(s"Current player is human: $isHumanTurn")
    println(s"Attacker is human: ${game.getAttacker == game.getPlayer1}")
  }

  def getTurnMessage: String = {
    if (game.getCurrentPlayer.contains(game.getPlayer1)) {
      if (game.isDefendState)
        "YOUR TURN: DEFEND"
      else
        "YOUR TURN: ATTACK"
    } else {
      "BOT'S TURN"
    }
  }

  def takeCards(): Boolean = {
    val canTake = game.isDefendState &&
      game.getDefender == game.getPlayer1 && game.pendingAttack.isDefined

    if (canTake) finishRound(false)
    canTake
  }

  def pass(): Boolean = {
    val canPass = game.isAttackState &&
      game.getAttacker == game.getPlayer1 && game.allCardsDefended

    if (canPass) finishRound(true)
    canPass
  }

  def isHumanTurn: Boolean = {
    game.getCurrentPlayer.contains(game.getPlayer1)
  }

  def getPlayerHand: List[Card] = {
    game.getPlayer1.getHand
  }

  def finishRound(successfulDefense: Boolean): Unit = {
    undoMechanism.doStep(new FinishRoundCommand(game, successfulDefense)).foreach { _ =>
      notifyObservers()
    }
  }

  def getResult: GameResult = game.result

  def isGameFinished: Boolean = game.isFinished

  def getTrumpCard: Card = game.getTrumpCard

  def getCardsInDeck: Int = game.getCardsInDeck

  def getOpponentCardsCount: Int = game.getPlayer2.getHandSize

  def getTable: List[(Card, Option[Card])] = game.getTable

  def getAttackingCard: Option[Card] = game.getAttackingCard

  def getDefendingCard: Option[Card] = game.getDefendingCard

  private def getCardImagePath(card: Card): String = {
    val suitName = card.suit match {
      case "♥" => "hearts"
      case "♦" => "diamonds"
      case "♣" => "clubs"
      case "♠" => "spades"
    }
    val rankName = card.rank match {
      case 11 => "J"
      case 12 => "Q"
      case 13 => "K"
      case 14 => "A"
      case r => r.toString
    }
    s"/cards/${suitName}_${rankName}.png"
  }

  def getPlayerHandImagePaths: List[String] = {
    game.getPlayer1.getHand.map(getCardImagePath)
  }

  def getTableImagePaths: List[(String, Option[String])] = {
    game.getTable.map { case (attack, defend) =>
      (getCardImagePath(attack), defend.map(getCardImagePath))
    }
  }
}