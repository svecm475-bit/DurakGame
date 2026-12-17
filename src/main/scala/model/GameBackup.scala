package model

import shared.CardInterface as Card

sealed trait GameBackup

// A sealed trait and its subtype must share a source file in Scala.
package impl {
  private[model] final case class Snapshot(
    player1Hand: List[Card],
    player2Hand: List[Card],
    deckCards: List[Card],
    discardCards: List[Card],
    attacker: Player,
    defender: Player,
    state: GameState,
    attackingCard: Option[Card],
    defendingCard: Option[Card],
    table: List[(Card, Option[Card])]
  ) extends GameBackup
}
