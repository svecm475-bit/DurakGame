package model

import shared.{CardInterface as Card, GameResult}

trait ReversibleGame {
  def createBackup(): GameBackup
  def restoreBackup(backup: GameBackup): Unit
}

trait CardPlay extends ReversibleGame {
  def playAt(index: Int): Option[Card]
}

trait RoundEnd extends ReversibleGame {
  def isFinished: Boolean
  def finishRound(successfulDefense: Boolean): Unit
}

trait GameInterface extends CardPlay with RoundEnd {
  def result: GameResult
  def humanHand: List[Card]
  def botHand: List[Card]
  def isHumanTurn: Boolean
  def isBotTurn: Boolean
  def humanAttacks: Boolean
  def isDefendState: Boolean
  def canTake: Boolean
  def canPass: Boolean
  def canAttack(card: Card): Boolean
  def pendingAttack: Option[Card]
  def allCardsDefended: Boolean
  def getTrumpCard: Card
  def getCardsInDeck: Int
  def getTable: List[(Card, Option[Card])]
}

object GameInterface {
  def startGame(): GameInterface = impl.Game.deal()
}
