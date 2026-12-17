package controller

import command.History
import model.{BotStrategy, GameInterface}
import shared.{CardInterface, GameResult}
import util.{Observer, ObservableInterface}

trait ControllerInterface extends ObservableInterface {
  def processPlayingCard(index: Int): Option[CardInterface]

  def undo(): Unit
  def redo(): Unit

  def processBotMove(): Unit

  def debugPlayers(): Unit

  def getTurnMessage: String

  def takeCards(): Boolean
  def finishRound(successfulDefense: Boolean): Unit
  def pass(): Boolean

  def isHumanTurn: Boolean

  def getPlayerHand: List[CardInterface]

  def getResult: GameResult
  def isGameFinished: Boolean
  def getTrumpCard: CardInterface
  def getCardsInDeck: Int
  def getOpponentCardsCount: Int
  def getTable: List[(CardInterface, Option[CardInterface])]

  def add(observer: Observer): Unit
  def remove(observer: Observer): Unit
}

object ControllerInterface {
  def apply(game: GameInterface, strategy: BotStrategy, history: History,
            observable: ObservableInterface): ControllerInterface =
    new impl.GameController(game, strategy, history, observable)
}
