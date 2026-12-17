package model.impl

import shared.{CardInterface as Card, GameResult}

private[model] final case class GameFinishedState(result: GameResult) extends GameState {
  override def handle(event: GameEvent): GameState = this

  override def playCard(game: Game, card: Card): Unit = ()

  override def currentPlayer(game: Game): Option[Player] = None
}
