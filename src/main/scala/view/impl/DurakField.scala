package view.impl

import shared.CardInterface

private[view] object DurakField {
  def displayField(
    trumpCard: CardInterface,
    cardsInDeck: Int,
    opponentCardsCount: Int,
    attackingCard: Option[CardInterface],
    defendingCard: Option[CardInterface],
    playerHand: List[CardInterface]
  ): String = renderField(
    trumpCard, cardsInDeck, opponentCardsCount,
    List(attackingCard -> defendingCard).filterNot(_ == (None -> None)), playerHand
  )

  def displayField(
    trumpCard: CardInterface,
    cardsInDeck: Int,
    opponentCardsCount: Int,
    table: List[(CardInterface, Option[CardInterface])],
    playerHand: List[CardInterface]
  ): String = {
    val pairs = table.map { case (attack, defense) => Some(attack) -> defense }
    renderField(trumpCard, cardsInDeck, opponentCardsCount, pairs, playerHand)
  }

  private def renderField(
    trumpCard: CardInterface,
    cardsInDeck: Int,
    opponentCardsCount: Int,
    table: List[(Option[CardInterface], Option[CardInterface])],
    playerHand: List[CardInterface]
  ): String = {
    def renderRow(cards: List[Option[CardInterface]]): String =
      cards.map { card =>
        val label = card.fold("-")(_.toString)
        f"$label%3s"
      }.mkString("    ")

    val tableStr = if (table.isEmpty) {
      "TABLE: Empty"
    } else {
      val (attacks, defenses) = table.unzip
      s"TABLE:\n\n  Attack:  ${renderRow(attacks)}\n  Defend:  ${renderRow(defenses)}"
    }

    // Combine all cards in the player's hand into a single string
    val handStr = playerHand.map(_.toString).mkString("", " ", " ")
    // Construct the text view of the playing field
    val field = {
      s"""
         |=== CARD GAME: DURAK ===
         |Trump: $trumpCard| Cards left in deck: $cardsInDeck
         |--------------------------------
         |Opponent cards: $opponentCardsCount
         |
         |$tableStr
         |
         |YOUR HAND:
         |  $handStr
         |================================
         |print command:
           """.stripMargin
    }
    // Return field
    field
  }
}
