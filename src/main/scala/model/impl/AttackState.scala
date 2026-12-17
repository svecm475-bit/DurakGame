package model.impl

import shared.CardInterface as Card

private[model] class AttackState extends GameState {
  override def handle(event: GameEvent): GameState = {
    event match {
      case CardAttacked => new DefendState()
      case RoundFinished => new RoundFinishedState()
      case _ => this
    }
  }

  override def playCard(game: Game, card: Card): Unit = {
    game.table = game.table :+ (card, None)
    game.attackingCard = Some(card)
    game.defendingCard = None
    game.changeState(CardAttacked)
  }

  override def currentPlayer(game: Game): Option[Player] = {
    Some(game.attacker)
  }
}
