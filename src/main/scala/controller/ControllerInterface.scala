package controller

import model.{Card,GameResult}
import util.Observer


trait ControllerInterface {
  def processPlayingCard(index: Int): Option[Card]

  def undo(): Unit
  def redo(): Unit

  def processBotMove(): Unit

  def debugPlayers(): Unit

  def getTurnMessage: String


  def takeCards(): Boolean
  def pass(): Boolean

  def isHumanTurn: Boolean

  def getPlayerHand: List[Card]

  def finishRound(successfulDefense: Boolean): Unit

  def getResult: GameResult
  def isGameFinished: Boolean
  def getTrumpCard: Card
  def getCardsInDeck: Int
  def getOpponentCardsCount: Int
  def getTable: List[(Card, Option[Card])]
  def getAttackingCard: Option[Card]
  def getDefendingCard: Option[Card]

  def getPlayerHandImagePaths: List[String]
  def getTableImagePaths: List[(String, Option[String])]

  def add(observer: Observer): Unit
  def remove(observer: Observer): Unit
}
