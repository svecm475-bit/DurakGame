package model

import shared.CardInterface as Card

trait BotStrategy {
  def chooseCard(hand: List[Card],
                 attackingCard: Option[Card],
                 trumpSuit: String
                ): Option[Card]
}

object BotStrategy {
  def easy(): BotStrategy = new impl.EasyStrategy
  def random(): BotStrategy = new impl.RandomStrategy
}
