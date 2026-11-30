package model

trait BotStrategy {
  def chooseCard(hand: List[Card], 
                 attackingCard: Option[Card], 
                 trumpSuit: String
                ): Option[Card]
}
