package model

class Game(val player1: Player,
            val player2: Player,
            val deck: Deck,
            val trumpCard: Card,
            var attackingCard: Option[Card]=None,
            var defendingCard: Option[Card]=None
          ) {
  var state : GameState = new AttackState()
  var discardPile: List[Card] = List.empty[Card]
  var table: List[(Card, Option[Card])] = List.empty
  var attacker : Player = player1
  var defender : Player = player2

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
    if (table.isEmpty) {
      true
    } else {
      val ranksOnTable = table.flatMap { case (attack, defense) =>
        attack.rank :: defense.toList.map(_.rank)
      }

      ranksOnTable.contains(card.rank)
    }
  }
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
  def allCardsDefended: Boolean = {
    // Assume that all attacking cards are defended
    var allDefended = true
    // Check every pair of cards on the table
    for (pair <- table) {
      // Get the defending card from the pair
      if (pair._2.isEmpty){
        // If there is no defending card, not all cards are defended
        allDefended = false
      }
    }
    allDefended
  }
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
