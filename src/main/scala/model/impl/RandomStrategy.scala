package model.impl

import model.*
import shared.CardInterface as Card
import scala.util.Random

private[model] final class RandomStrategy extends BotStrategy {
  override def chooseCard(hand: List[Card],
                          attackingCard: Option[Card],
                          trumpSuit: String
                         ): Option[Card] = {
    val possibleCards = attackingCard match {
      case Some(card) => hand.filter(_.canBeat(card,trumpSuit))
      case None => hand
    }
    Random.shuffle(possibleCards).headOption
  }
}
