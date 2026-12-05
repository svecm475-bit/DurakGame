package model

class Game (val player1: Player,
            val player2: Player,
            val deck: Deck,
            val trumpCard: Card,
            var attackingCard: Option[Card]=None,
            var defendingCard: Option[Card]=None
          ) extends GameInterface {
  var state : GameState = new AttackState()
  var discardPile: List[Card] = List.empty[Card]
  var table: List[(Card, Option[Card])] = List.empty
  var attacker : Player = player1
  var defender : Player = player2

  def result: GameResult = state match {
    case GameFinishedState(result) => result
    case _ => GameResult.InProgress
  }

  def isFinished: Boolean = result != GameResult.InProgress

  private[model] def advanceAfterRound(): Unit = {
    val result = if (deck.getSize > 0) {
      GameResult.InProgress
    } else {
      (player1.getHand.isEmpty, player2.getHand.isEmpty) match {
        case (true, true) => GameResult.Draw
        case (true, false) => GameResult.HumanWon
        case (false, true) => GameResult.BotWon
        case (false, false) => GameResult.InProgress
      }
    }

    if (result == GameResult.InProgress) changeState(RoundStarted)
    else state = GameFinishedState(result)
  }

  def playCard(card: Card): Unit = {
    state.playCard(this, card)
  }
  def changeState(event: GameEvent): Unit = {
    state = state.handle(event)
  }
  def finishRound(successfulDefense: Boolean): Unit = {
    val round: RoundTemplate =
      if (successfulDefense) new SuccessfulDefense()
      else new FailedDefense()

    round.finishRound(this)
  }
  def canAttack(card: Card): Boolean = {
    val matchingRank = table.isEmpty || table.exists { case (attack, defense) =>
      attack.rank == card.rank || defense.exists(_.rank == card.rank)
    }

    !isFinished && table.size < 6 && table.count(_._2.isEmpty) < defender.getHandSize &&
      matchingRank
  }

  def pendingAttack: Option[Card] = table.collectFirst { case (attack, None) => attack }

  def createBackup(): GameBackup = {
    GameBackup(
      player1Hand = player1.getHand,
      player2Hand = player2.getHand,
      deckCards = deck.list,
      discardCards = discardPile,
      attacker = attacker,
      defender = defender,
      state = state,
      attackingCard = attackingCard,
      defendingCard = defendingCard,
      table = table
    )
  }
  def restoreBackup(backup: GameBackup): Unit = {
    player1.hand = backup.player1Hand
    player2.hand = backup.player2Hand
    deck.list = backup.deckCards
    discardPile = backup.discardCards
    attacker = backup.attacker
    defender = backup.defender
    state = backup.state
    attackingCard = backup.attackingCard
    defendingCard = backup.defendingCard
    table = backup.table
  }
  def allCardsDefended: Boolean = table.nonEmpty && pendingAttack.isEmpty

  def getPlayer1: Player = player1

  def getPlayer2: Player = player2
  
  def getTrumpCard: Card = trumpCard

  def getCardsInDeck: Int = deck.getSize

  def getTable: List[(Card, Option[Card])] = table

  def getAttackingCard: Option[Card] = attackingCard

  def getDefendingCard: Option[Card] = defendingCard

  def getAttacker: Player = attacker

  def getDefender: Player = defender

  def getCurrentPlayer: Option[Player] =
    state.currentPlayer(this)

  def isAttackState: Boolean =
    state.isInstanceOf[AttackState]

  def isDefendState: Boolean =
    state.isInstanceOf[DefendState]

  def getTrumpSuit: String =
    trumpCard.suit
}

object Game {
  def startGame(): Game = {
    val player1 = new Player(List.empty[Card])
    val player2 = new Player(List.empty[Card])
    val deck = Deck.createFull36Deck()
    deck.shuffle()
    val trumpCard = deck.drawTrumpCard
    player1.drawUpToSix(deck)
    player2.drawUpToSix(deck)

    new Game(player1, player2, deck, trumpCard)
  }
}
