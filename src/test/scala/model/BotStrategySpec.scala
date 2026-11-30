package model

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

class BotStrategySpec extends AnyWordSpec with Matchers {

  "EasyStrategy" should {
    val strategy = new EasyStrategy()

    "choose the first card when attacking" in {
      val hand = List(Card(7, "♥"), Card(8, "♠"))

      strategy.chooseCard(hand, None, "♣") shouldBe Some(hand.head)
    }

    "choose a card when defending" in {
      val hand = List(Card(7, "♥"), Card(10, "♥"))
      val attack = Card(8, "♥")

      strategy.chooseCard(hand, Some(attack), "♣") shouldBe Some(Card(10, "♥"))
    }

    "return a card from the hand when no card can defend" in {
      val hand = List(Card(7, "♥"), Card(8, "♠"))
      val attack = Card(10, "♥")

      val result = strategy.chooseCard(hand, Some(attack), "♣") shouldBe None

    }
  }

  "RandomStrategy" should {
    val strategy = new RandomStrategy()

    "choose a card from the hand when attacking" in {
      val hand = List(Card(7, "♥"), Card(8, "♠"))

      val result = strategy.chooseCard(hand, None, "♣")

      result should not be empty
      hand should contain(result.get)
    }

    "choose a card from the hand when defending" in {
      val hand = List(Card(7, "♥"), Card(8, "♠"))
      val attack = Card(10, "♥")

      val result = strategy.chooseCard(hand, Some(attack), "♣")

      result should not be empty
      hand should contain(result.get)
    }
  }
}
