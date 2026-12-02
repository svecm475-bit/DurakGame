package controller

import command.{PlayCardCommand, UndoMechanism}
import model.{AttackState, BotStrategy, Card, DefendState, EasyStrategy, Game}
import util.Observable

import scala.util.{Failure, Success, Try}

class GameController (game: Game,
                      botStrategy: BotStrategy = new EasyStrategy) extends Observable{
  private val undoMechanism = new UndoMechanism()
  private def executeCardMove(index: Int): Option[Card] = {
    val isHumanDefending =
      game.state.isInstanceOf[DefendState] &&
        game.defender == game.player1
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
    if (isHumanTurn) {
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
    // Get the player whose turn it is
    val currentPlayer = game.state.currentPlayer(game)
    currentPlayer match {
      // Check if it is the bot's turn
      case Some(player) if player == game.player2 =>
        // Check if the bot is defending
        val isDefending = game.state.isInstanceOf[DefendState]
        // Let the bot strategy choose a card
        val botCard = botStrategy.chooseCard(
          player.getHand,
          if (isDefending) game.attackingCard else None,
          game.trumpCard.suit
        )
        botCard match {
          // If a card was chosen, find its index
          case Some(card) =>
            val index = game.player2.getHand.indexOf(card)
            val result = executeCardMove(index)
            result match {
              case Some(_) =>
                ()
              case None => ()
            }
          // If the bot cannot defend, it takes the cards
          case None =>
            if(isDefending) {
              finishRound(false)
            }
        }
      // Do nothing if it is not the bot's turn
      case _ => ()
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
    val isHumanDefending =
      game.state.isInstanceOf[DefendState] &&
        game.defender == game.player1 &&
        game.attackingCard.isDefined

    if (isHumanDefending) {
      game.finishRound(false)
      notifyObservers()
      true
    } else {
      false
    }
  }
  def pass(): Boolean = {
    if(
      game.state.isInstanceOf[AttackState] &&
        game.attacker == game.player1 &&
        game.table.nonEmpty && game.allCardsDefended)
      {
        game.finishRound(true)
        notifyObservers()
        true
      } else {
      false
    }
  }
  
  def isHumanTurn: Boolean = {
    game.state.currentPlayer(game).contains(game.player1)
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
