package model.impl

import shared.CardInterface as Card

private[model] class DefendState extends GameState {
  override def handle(event: GameEvent): GameState =
    event match {
      case CardDefended => new AttackState()
      case RoundFinished => new RoundFinishedState()
      case _ => this
    }
  override def playCard(game: Game, card: Card): Unit = {
    val index = game.table.indexWhere(_._2.isEmpty)

    if (index >= 0) {
      val attackCard = game.table(index)._1

      game.table = game.table.updated(
        index,
        (attackCard, Some(card))
      )

      game.defendingCard = Some(card)
      if (game.allCardsDefended) game.changeState(CardDefended)
    }
  }

  override def currentPlayer(game: Game): Option[Player] = {
    Some(game.defender)
  }
}
