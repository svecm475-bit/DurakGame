package model.impl

import shared.CardInterface

extension (card: CardInterface)
  private[model] def canBeat(other: CardInterface, trumpSuit: String): Boolean =
    (other.suit == card.suit && other.rank < card.rank) ||
      (card.suit == trumpSuit && other.suit != trumpSuit)
