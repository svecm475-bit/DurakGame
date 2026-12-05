package model

trait GameInterface {
  def result: GameResult
  def isFinished: Boolean
  def playCard(card: Card): Unit
  def finishRound(successfulDefense: Boolean): Unit
  def canAttack(card: Card): Boolean
  def pendingAttack: Option[Card]
  def createBackup(): GameBackup
  def restoreBackup(backup: GameBackup): Unit
  def allCardsDefended: Boolean

  def getPlayer1: Player
  def getPlayer2: Player
  def getTrumpCard: Card
  def getCardsInDeck: Int
  def getTable: List[(Card, Option[Card])]
  def getAttackingCard: Option[Card]
  def getDefendingCard: Option[Card]
  def getAttacker: Player
  def getDefender: Player

  def getCurrentPlayer: Option[Player]

  def isAttackState: Boolean
  def isDefendState: Boolean

  def getTrumpSuit: String
}
