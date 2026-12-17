package view

import shared.CardInterface as Card
import view.impl.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class DurakFieldSpec extends  AnyWordSpec with Matchers {
  "Deck field" should {
    "return the playing field" in {
      val trumpCard = Card(13, "Spades")
      val card1 = Card(14, "Spades")
      val card2 = Card(13, "Spades")
      val card3 = Card(12, "Spades")

      val lst = List(card1, card2, card3)
      val field = DurakField.displayField(trumpCard, 24, 3, None, None, lst)

      field should include("CARD GAME: DURAK")
    }
    "display attacking and defending cards" in {
      val trump = Card(14, "♠")
      val attack = Card(7, "♥")
      val defend = Card(10, "♥")
      val hand = List(Card(6, "♣"), Card(13, "♦"))

      val field = DurakField.displayField(
        trump, 24, 5, Some(attack), Some(defend), hand
      )

      field should include("Attack:   7♥")
      field should include("Defend:  10♥")
      field should include("6♣")
      field should include("K♦")
      field should include("Opponent cards: 5")
      field should include("Cards left in deck: 24")
      field should include("6♣ K♦ ")
    }

    "display empty hand and no defending card" in {
      val trump = Card(14, "♠")
      val attack = Card(9, "♣")

      val field = DurakField.displayField(
        trump, 0, 0, Some(attack), None, List.empty[Card]
      )

      field should include("Attack:   9♣")
      field should include("Defend:    -")
      field should include("Opponent cards: 0")
      field should include("Cards left in deck: 0")
    }
    "display an empty table on one line" in {
      val trump = Card(14, "♠")
      val field = DurakField.displayField(
        trump, 0, 0, Nil, Nil
      )

      field.linesIterator.filter(_.startsWith("TABLE:")).toList shouldBe List("TABLE: Empty")
      field should not include "Attack:"
      field should not include "Defend:"
    }

    "align one to six attack and defense cards in matching columns" in {
      val trump = Card(14, "♠")
      val table = List(
        Card(12, "♠") -> Some(Card(11, "♦")),
        Card(11, "♠") -> Some(Card(14, "♠")),
        Card(7, "♥") -> Some(Card(9, "♥")),
        Card(10, "♦") -> None,
        Card(13, "♣") -> Some(Card(10, "♠")),
        Card(14, "♥") -> None
      )
      val attacks = "  Attack:   Q♠     J♠     7♥    10♦     K♣     A♥"
      val defenses = "  Defend:   J♦     A♠     9♥      -    10♠      -"

      for (size <- 1 to table.size) {
        withClue(s"With $size pairs: ") {
          val field = DurakField.displayField(trump, 24, 6, table.take(size), Nil)
          val tableLines = field.linesIterator.dropWhile(_ != "TABLE:").take(5).toList
          val rowLength = "  Attack:   Q♠".length + (size - 1) * 7

          tableLines shouldBe List("TABLE:", "", attacks.take(rowLength), defenses.take(rowLength), "")
        }
      }
    }
    "not add unexpected text after the player's hand" in {
      val trump = Card(14, "Spades")
      val hand = List(Card(6, "Clubs"), Card(13, "Hearts"))

      val field = DurakField.displayField(
        trump, 24, 6, None, None, hand
      )

      field should include(s"  ${hand.map(_.toString).mkString(" ")} \n")
    }
  }
}
