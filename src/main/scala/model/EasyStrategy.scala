package model

class EasyStrategy extends BotStrategy {
  override def chooseCard(hand: List[Card],
                          attackingCard: Option[Card],
                          trumpSuit: String
                         ): Option[Card] = {
    attackingCard match {
      case Some(card) => hand.find(_.canBeat(card, trumpSuit))
      case None => hand.headOption
    }
  }
}
