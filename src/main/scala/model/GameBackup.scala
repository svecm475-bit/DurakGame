package model

sealed trait GameBackup

private[model] final case class Snapshot (player1Hand: List[Card],
                  player2Hand: List[Card],
                  deckCards: List[Card],
                  discardCards: List[Card],
                  attacker: Player,
                  defender: Player,
                  state: GameState,
                  attackingCard: Option[Card],
                  defendingCard: Option[Card],
                  table: List[(Card, Option[Card])]) extends GameBackup
