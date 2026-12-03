package controller

import command.{FinishRoundCommand, PlayCardCommand, UndoMechanism}
import model.{AttackState, BotStrategy, Card, DefendState, EasyStrategy, Game, GameResult}
import util.Observable

import scala.util.{Failure, Success, Try}

class GameController (game: Game,
                      botStrategy: BotStrategy = new EasyStrategy) extends Observable{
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
    if (game.state.currentPlayer(game).contains(game.player2)) {
      val hand = game.player2.getHand
      val isDefending = game.state.isInstanceOf[DefendState]
      val legalCards = if (isDefending) hand else hand.filter(game.canAttack)
      val attack = if (isDefending) game.pendingAttack else None

      botStrategy.chooseCard(legalCards, attack, game.trumpCard.suit) match {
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
    println(s"Human hand: ${game.player1.getHand}")
    println(s"Bot hand: ${game.player2.getHand}")
    println(s"Current player is human: $isHumanTurn")
    println(s"Attacker is human: ${game.attacker == game.player1}")
  }

  def getTurnMessage: String = {
    if (game.state.currentPlayer(game).contains(game.player1)) {
      if (game.state.isInstanceOf[DefendState])
        "YOUR TURN: DEFEND"
      else
        "YOUR TURN: ATTACK"
    } else {
      "BOT'S TURN"
    }
  }

  def takeCards(): Boolean = {
    val canTake = game.state.isInstanceOf[DefendState] &&
      game.defender == game.player1 && game.pendingAttack.isDefined

    if (canTake) finishRound(false)
    canTake
  }

  def pass(): Boolean = {
    val canPass = game.state.isInstanceOf[AttackState] &&
      game.attacker == game.player1 && game.allCardsDefended

    if (canPass) finishRound(true)
    canPass
  }

  def isHumanTurn: Boolean = {
    game.state.currentPlayer(game).contains(game.player1)
  }

  def getPlayerHand: List[Card] = {
    game.player1.getHand
  }

  def finishRound(successfulDefense: Boolean): Unit = {
    undoMechanism.doStep(new FinishRoundCommand(game, successfulDefense)).foreach { _ =>
      notifyObservers()
    }
  }
  def getResult: GameResult = game.result

  def isGameFinished: Boolean = game.isFinished

  def getTrumpCard: Card = game.trumpCard

  def getCardsInDeck: Int = game.deck.getSize

  def getOpponentCardsCount: Int = game.player2.getHandSize

  def getTable: List[(Card, Option[Card])] = game.table

  def getAttackingCard: Option[Card] = game.attackingCard

  def getDefendingCard: Option[Card] = game.defendingCard
}
