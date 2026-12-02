package model

import scala.util.Random

class RandomStrategy extends BotStrategy {
  override def chooseCard(hand: List[model.Card],
                          attackingCard: Option[Card],
                          trumpSuit: String
                         ): Option[model.Card] = {
    val possibleCards = attackingCard match {
      case Some(card) => hand.filter(_.canBeat(card,trumpSuit))
      case None => hand
    }
    Random.shuffle(possibleCards).headOption
  }
}
