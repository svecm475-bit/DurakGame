package model

import shared.{CardInterface as Card, GameResult}
import model.impl.*
import controller.ControllerInterface
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import util.Observer

import java.io.ByteArrayOutputStream

class GameControllerSpec extends AnyWordSpec with Matchers {

  // Creates a predictable game for testing
  private def createGame(): Game = {
    val player1 = new Player(List(
      Card(7, "♥"),
      Card(8, "♣"),
      Card(9, "♦")
    ))

    val player2 = new Player(List(
      Card(6, "♠"),
      Card(10, "♥")
    ))

    val deck = Deck.createFull36Deck()
    val trumpCard = Card(14, "♠")

    new Game(player1, player2, deck, trumpCard)
  }

  private def captureOutput(action: => Unit): String = {
    val output = new ByteArrayOutputStream()
    Console.withOut(output)(action)
    output.toString("UTF-8")
  }

  "GameController" should {

    "report whose turn it is and reject the human playing or taking on the bot's turn" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      controller.getTurnMessage shouldBe "YOUR TURN: ATTACK"
      controller.processPlayingCard(0) shouldBe Some(Card(7, "♥"))
      val botTurn = game.createBackup()

      controller.getTurnMessage shouldBe "BOT'S TURN"
      captureOutput {
        controller.processPlayingCard(0) shouldBe None
      } should include("It's the bot's turn!")
      controller.takeCards() shouldBe false
      game.createBackup() shouldBe botTurn

      game.attacker = game.player2
      game.defender = game.player1
      controller.getTurnMessage shouldBe "YOUR TURN: DEFEND"
    }

    "show the actual hands and roles in the diagnostic output" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      captureOutput(controller.debugPlayers()).linesIterator.toList shouldBe List(
        "Human hand: List(7♥, 8♣, 9♦)",
        "Bot hand: List(6♠, 10♥)",
        "Current player is human: true",
        "Attacker is human: true"
      )
    }

    "report a failed card command without saving it or notifying observers" in {
      val game = createGame()
      val player = new Player(game.player1.getHand) {
        override def playCard(index: Int): Option[Card] = throw new IllegalStateException("Card unavailable")
      }
      val failingGame = new Game(player, game.player2, game.deck, game.trumpCard)
      val controller = ControllerInterface(failingGame, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      val before = failingGame.createBackup()
      var updates = 0
      controller.add(new Observer {
        override def update(): Unit = { updates += 1 }
      })

      captureOutput {
        controller.processPlayingCard(0) shouldBe None
      } should include("Something went wrong")
      updates shouldBe 0
      captureOutput(controller.undo()) should include("Nothing to undo")
      failingGame.createBackup() shouldBe before
    }

    "consult the bot only on its turn and restrict its offer to legal throw-ins" in {
      val game = createGame()
      val strategy = new model.BotStrategy {
        override def chooseCard(hand: List[Card], attack: Option[Card], trump: String): Option[Card] = {
          hand shouldBe List(Card(10, "♥"))
          attack shouldBe None
          trump shouldBe "♠"
          hand.headOption
        }
      }
      val controller = ControllerInterface(game, strategy, command.History.empty(), util.ObservableInterface.empty())

      val before = game.createBackup()
      controller.processBotMove()
      game.createBackup() shouldBe before

      game.attacker = game.player2
      game.defender = game.player1
      game.table = List(Card(6, "♥") -> Some(Card(10, "♣")))
      // Remove the other matching card from the bot's hand.
      game.player2.hand = List(Card(9, "♠"), Card(10, "♥"))
      controller.processBotMove()
      game.pendingAttack shouldBe Some(Card(10, "♥"))
    }

    "reject an in-hand throw-in of the wrong rank without replacing redo history" in {
      val attack = Card(7, "♥")
      val defense = Card(10, "♥")
      val illegalThrowIn = Card(9, "♠")
      val replacement = Card(10, "♣")
      val game = createGame()
      game.attacker = game.player2
      game.defender = game.player1
      game.player1.hand = List(defense, Card(8, "♦"))
      game.player2.hand = List(attack, illegalThrowIn, replacement)
      val strategy = new model.BotStrategy {
        override def chooseCard(hand: List[Card], pending: Option[Card], trump: String): Option[Card] =
          if (hand.contains(attack)) Some(attack) else Some(illegalThrowIn)
      }
      val controller = ControllerInterface(game, strategy, command.History.empty(), util.ObservableInterface.empty())

      controller.processBotMove()
      controller.processPlayingCard(0) shouldBe Some(defense)
      val defended = game.createBackup()
      controller.finishRound(successfulDefense = true)
      val finished = game.createBackup()
      controller.undo()

      captureOutput(controller.processBotMove()) shouldBe empty

      game.createBackup() shouldBe defended
      controller.redo()
      game.createBackup() shouldBe finished.copy(state = game.state)
      game.state shouldBe a[AttackState]
    }

    "leave an empty table alone when the strategy declines to open a round" in {
      val game = createGame()
      game.attacker = game.player2
      game.defender = game.player1
      val strategy = new model.BotStrategy {
        override def chooseCard(hand: List[Card], attack: Option[Card], trump: String): Option[Card] = None
      }
      val controller = ControllerInterface(game, strategy, command.History.empty(), util.ObservableInterface.empty())
      val before = game.createBackup()

      controller.processBotMove()

      game.createBackup() shouldBe before
    }

    "reject take and skip bot resolution when there is no attack to answer" in {
      val game = createGame()
      game.state = new DefendState()
      game.attacker = game.player2
      game.defender = game.player1
      val strategy = new model.BotStrategy {
        override def chooseCard(hand: List[Card], attack: Option[Card], trump: String): Option[Card] = None
      }
      val controller = ControllerInterface(game, strategy, command.History.empty(), util.ObservableInterface.empty())
      val before = game.createBackup()
      controller.takeCards() shouldBe false
      game.createBackup() shouldBe before

      game.attacker = game.player1
      game.defender = game.player2
      val beforeBot = game.createBackup()
      controller.processBotMove()
      game.createBackup() shouldBe beforeBot
    }

    "return the player's hand" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.getPlayerHand shouldBe List(
        Card(7, "♥"),
        Card(8, "♣"),
        Card(9, "♦")
      )
    }

    "return the trump card" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.getTrumpCard shouldBe game.trumpCard
    }

    "return the number of cards in the deck" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.getCardsInDeck shouldBe game.deck.getSize
    }

    "return the number of opponent cards" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.getOpponentCardsCount shouldBe 2
    }

    "return an empty attacking card initially" in {
      val controller = ControllerInterface(createGame(), BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.getTable.lastOption.map(_._1) shouldBe None
    }

    "return an empty defending card initially" in {
      val controller = ControllerInterface(createGame(), BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.getTable.lastOption.flatMap(_._2) shouldBe None
    }

    "return the attacking card after it changes" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val card = Card(7, "♥")
      game.playCard(card)

      controller.getTable.lastOption.map(_._1) shouldBe Some(card)
    }

    "return the defending card after it changes" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val card = Card(8, "♥")
      game.playCard(Card(6, "♥"))
      game.playCard(card)

      controller.getTable.lastOption.flatMap(_._2) shouldBe Some(card)
    }

    "play a valid card and update the game" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val result = controller.processPlayingCard(0)

      result shouldBe Some(Card(7, "♥"))
      controller.getTable.lastOption.map(_._1) shouldBe Some(Card(7, "♥"))
      controller.getPlayerHand shouldBe List(
        Card(8, "♣"),
        Card(9, "♦")
      )
    }

    "play a valid card when the game is in DefendState" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val attackCard = Card(7, "♥")
      val defendCard = Card(10, "♥")

      game.attacker = game.player2
      game.defender = game.player1
      game.player1.hand = List(defendCard)
      game.playCard(attackCard)

      val result = controller.processPlayingCard(0)

      result shouldBe Some(defendCard)
      controller.getTable.lastOption.flatMap(_._2) shouldBe Some(defendCard)
      game.defender.getHand shouldBe empty
      game.state shouldBe a[AttackState]
    }

    "notify observers after a successful move" in {
      val controller = ControllerInterface(createGame(), BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      var notificationCount = 0

      val observer = new Observer {
        override def update(): Unit = {
          notificationCount += 1
        }
      }

      controller.add(observer)
      controller.processPlayingCard(0)

      notificationCount shouldBe 1
    }

    "not change the game when the card index is invalid" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val originalHand = controller.getPlayerHand

      val result = controller.processPlayingCard(99)

      result shouldBe None
      controller.getPlayerHand shouldBe originalHand
      controller.getTable.lastOption.map(_._1) shouldBe None
    }

    "not notify observers after an invalid move" in {
      val controller = ControllerInterface(createGame(), BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      var notificationCount = 0

      val observer = new Observer {
        override def update(): Unit = {
          notificationCount += 1
        }
      }

      controller.add(observer)
      controller.processPlayingCard(99)

      notificationCount shouldBe 0
    }

    "finish a round and notify observers" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      game.table = List(Card(7, "♥") -> Some(Card(8, "♥")))

      controller.finishRound(true)

      game.discardPile should contain(Card(7, "♥"))
      game.discardPile should contain(Card(8, "♥"))

      game.attackingCard shouldBe None
      game.defendingCard shouldBe None
      game.state shouldBe a[AttackState]
    }

    "undo the last played card" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val originalHand = game.player1.getHand

      controller.processPlayingCard(0)

      game.player1.getHand.size shouldBe originalHand.size - 1
      game.state shouldBe a[DefendState]

      controller.undo()

      game.player1.getHand shouldBe originalHand
      game.attackingCard shouldBe None
      game.state shouldBe a[AttackState]
    }

    "redo the last undone card" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.processPlayingCard(0)
      controller.undo()
      controller.redo()

      game.player1.getHand.size shouldBe 2
      game.attackingCard shouldBe Some(Card(7, "♥"))
      game.state shouldBe a[DefendState]
    }

    "print an error message for an invalid card" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val output = new java.io.ByteArrayOutputStream()

      Console.withOut(output) {
        controller.processPlayingCard(100)
      }

      output.toString("UTF-8") should include("Cannot play card")
    }
    "should handle undo failure" in {
      val game = GameInterface.startGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.processPlayingCard(0)

      controller.add(new Observer {
        override def update(): Unit = {
          throw new RuntimeException()
        }
      })

      captureOutput(controller.undo()) should include("Undo failed")
    }
    "should handle redo failure" in {
      val game = GameInterface.startGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      controller.processPlayingCard(0)
      controller.undo()

      controller.add(new Observer {
        override def update(): Unit = {
          throw new RuntimeException()
        }
      })

      captureOutput(controller.redo()) should include("Redo failed")
    }
    "should handle playing card failure" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val originalHand = game.player1.getHand

      val result = controller.processPlayingCard(100)

      result shouldBe None
      game.player1.getHand shouldBe originalHand
      game.attackingCard shouldBe None
      game.state shouldBe a[AttackState]
    }
    "undo a successful human defense and restore the round" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val attackCard = Card(7, "♥")
      val defendCard = Card(10, "♥")

      game.attacker = game.player2
      game.defender = game.player1
      game.player1.hand = List(defendCard)
      game.playCard(attackCard)

      val originalBackup = game.createBackup()

      controller.processPlayingCard(0) shouldBe Some(defendCard)

      game.table shouldBe List(attackCard -> Some(defendCard))
      game.discardPile shouldBe empty
      game.attacker shouldBe game.player2
      game.state shouldBe a[AttackState]

      controller.undo()

      game.createBackup() shouldBe originalBackup
    }
    "bot should defend against a human attack" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val attackCard = Card(7, "♥")
      val defendCard = Card(10, "♥")

      game.player1.hand = List(attackCard)
      game.player2.hand = List(defendCard)

      game.attacker = game.player1
      game.defender = game.player2
      game.state = new AttackState()

      controller.processPlayingCard(0) shouldBe Some(attackCard)

      game.state shouldBe a[DefendState]

      controller.processBotMove()

      game.table shouldBe List(attackCard -> Some(defendCard))
      game.discardPile shouldBe empty
      game.attacker shouldBe game.player1
      game.state shouldBe a[AttackState]
    }
    "bot should take cards when it cannot defend" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val attackCard = Card(14, "♥")

      game.player1.hand = List(attackCard)
      game.player2.hand = List(Card(6, "♥"), Card(8, "♥"))

      game.attacker = game.player1
      game.defender = game.player2
      game.state = new AttackState()

      controller.processPlayingCard(0) shouldBe Some(attackCard)

      game.state shouldBe a[DefendState]

      val beforeTake = game.createBackup()
      controller.processBotMove()

      game.player2.getHand should contain(attackCard)

      game.attackingCard shouldBe None
      game.defendingCard shouldBe None

      game.attacker shouldBe game.player1
      game.defender shouldBe game.player2

      game.state shouldBe a[AttackState]

      controller.undo()
      game.createBackup() shouldBe beforeTake
      controller.redo()
      game.player2.getHand should contain(attackCard)
      game.table shouldBe empty
    }
    "let the bot open the next round after the human passes" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val attackCard = Card(7, "♥")
      val defendCard = Card(10, "♥")
      val nextAttack = Card(8, "♠")

      game.player1.hand = List(attackCard)
      game.player2.hand = List(defendCard, nextAttack)

      game.attacker = game.player1
      game.defender = game.player2
      game.state = new AttackState()

      controller.processPlayingCard(0) shouldBe Some(attackCard)
      controller.processBotMove()

      controller.pass() shouldBe true
      controller.processBotMove()

      game.discardPile should contain(attackCard)
      game.discardPile should contain(defendCard)

      game.attacker shouldBe game.player2
      game.defender shouldBe game.player1

      game.attackingCard shouldBe Some(nextAttack)
      game.state shouldBe a[DefendState]
    }
    "allow successive throw-ins matching either card in a defended pair and require a pass" in {
      val first = Card(7, "♥")
      val second = Card(10, "♣")
      val third = Card(7, "♦")
      val unrelated = Card(9, "♠")
      val defenses = List(Card(10, "♥"), Card(11, "♣"), Card(8, "♦"))
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      game.player1.hand = List(first, unrelated, second, third)
      game.player2.hand = defenses

      controller.pass() shouldBe false
      controller.processPlayingCard(0) shouldBe Some(first)
      controller.pass() shouldBe false
      controller.processBotMove()
      val firstPair = first -> Some(defenses(0))

      val defended = game.createBackup()
      controller.processPlayingCard(0) shouldBe None
      game.createBackup() shouldBe defended

      controller.processPlayingCard(1) shouldBe Some(second)
      controller.pass() shouldBe false
      controller.processBotMove()
      controller.processPlayingCard(1) shouldBe Some(third)
      controller.processBotMove()

      val pairs = List(firstPair, second -> Some(defenses(1)), third -> Some(defenses(2)))
      controller.getTable shouldBe pairs
      game.discardPile shouldBe empty
      val beforePass = game.createBackup()

      controller.pass() shouldBe true
      game.table shouldBe empty
      game.discardPile shouldBe List(first, defenses(0), second, defenses(1), third, defenses(2))
      game.attacker shouldBe game.player2
      val afterPass = game.createBackup()

      controller.undo()
      game.createBackup() shouldBe beforePass
      controller.redo()
      game.createBackup() shouldBe afterPass.copy(state = game.state)
      game.state shouldBe a[AttackState]
    }

    "let the bot throw in a legal card and pass when its remaining cards cannot be played" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      val first = Card(7, "♥")
      val second = Card(10, "♣")
      val unrelated = Card(9, "♠")
      val firstDefense = Card(10, "♥")
      val secondDefense = Card(11, "♣")
      game.attacker = game.player2
      game.defender = game.player1
      game.player2.hand = List(first, unrelated, second)
      game.player1.hand = List(firstDefense, secondDefense, Card(14, "♦"))

      controller.processBotMove()
      controller.processPlayingCard(0) shouldBe Some(firstDefense)
      controller.pass() shouldBe false
      controller.processBotMove()
      game.table shouldBe List(first -> Some(firstDefense), second -> None)

      controller.processPlayingCard(0) shouldBe Some(secondDefense)
      val beforePass = game.createBackup()
      controller.processBotMove()
      game.attacker shouldBe game.player1
      game.discardPile shouldBe List(first, firstDefense, second, secondDefense)
      game.player2.getHand should contain(unrelated)

      controller.undo()
      game.createBackup() shouldBe beforePass
      controller.redo()
      game.attacker shouldBe game.player1
      game.table shouldBe empty
    }

    "record taking an entire table as one undoable round action" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      val first = Card(7, "♥")
      val defense = Card(10, "♥")
      val second = Card(10, "♣")
      game.attacker = game.player2
      game.defender = game.player1
      game.player1.hand = List(defense, Card(8, "♦"))
      game.player2.hand = List(first, second)

      controller.takeCards() shouldBe false
      controller.processBotMove()
      controller.processPlayingCard(0) shouldBe Some(defense)
      controller.takeCards() shouldBe false
      controller.processBotMove()
      val beforeTake = game.createBackup()

      controller.takeCards() shouldBe true
      game.player1.getHand should contain allOf (first, defense, second)
      game.attacker shouldBe game.player2
      game.table shouldBe empty
      val afterTake = game.createBackup()

      controller.undo()
      game.createBackup() shouldBe beforeTake
      controller.redo()
      game.createBackup() shouldBe afterTake.copy(state = game.state)
      game.state shouldBe a[AttackState]
    }

    "block game actions after victory and notify observers on undo and redo" in {
      val attack = Card(7, "♥")
      val defense = Card(10, "♥")
      val human = new Player(List(attack))
      val bot = new Player(List(defense, Card(8, "♣")))
      val game = new Game(human, bot, new Deck(Nil), Card(14, "♠"))
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      controller.processPlayingCard(0) shouldBe Some(attack)
      controller.processBotMove()
      val beforeVictory = game.createBackup()
      val results = scala.collection.mutable.ListBuffer.empty[GameResult]
      controller.add(new Observer {
        override def update(): Unit = {
          results += controller.getResult
        }
      })

      controller.pass() shouldBe true
      controller.getResult shouldBe GameResult.HumanWon
      controller.isGameFinished shouldBe true
      val victory = game.createBackup()

      controller.isHumanTurn shouldBe false
      captureOutput {
        controller.processPlayingCard(0) shouldBe None
      } shouldBe empty
      controller.processBotMove()
      controller.takeCards() shouldBe false
      controller.pass() shouldBe false
      controller.finishRound(successfulDefense = false)
      game.createBackup() shouldBe victory
      results.toList shouldBe List(GameResult.HumanWon)

      controller.undo()
      controller.getResult shouldBe GameResult.InProgress
      controller.isHumanTurn shouldBe true
      game.createBackup() shouldBe beforeVictory
      controller.redo()
      controller.getResult shouldBe GameResult.HumanWon
      game.createBackup() shouldBe victory
      results.toList shouldBe List(GameResult.HumanWon, GameResult.InProgress, GameResult.HumanWon)
    }

    "undo and redo a terminal take by the human" in {
      val attack = Card(7, "♥")
      val human = new Player(List(Card(8, "♣")))
      val bot = new Player(List(attack))
      val game = new Game(human, bot, new Deck(Nil), Card(14, "♠"))
      game.attacker = bot
      game.defender = human
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())
      controller.processBotMove()
      val beforeTake = game.createBackup()

      controller.takeCards() shouldBe true
      controller.getResult shouldBe GameResult.BotWon
      val defeat = game.createBackup()

      controller.undo()
      controller.getResult shouldBe GameResult.InProgress
      game.createBackup() shouldBe beforeTake
      controller.redo()
      controller.getResult shouldBe GameResult.BotWon
      game.createBackup() shouldBe defeat
    }

    "human should attack again after bot takes cards" in {
      val game = createGame()
      val controller = ControllerInterface(game, BotStrategy.easy(), command.History.empty(), util.ObservableInterface.empty())

      val firstAttack = Card(14, "♥")
      val secondAttack = Card(9, "♣")

      game.player1.hand = List(firstAttack, secondAttack)
      game.player2.hand = List(Card(6, "♥"), Card(8, "♥"))

      game.attacker = game.player1
      game.defender = game.player2
      game.state = new AttackState()

      controller.processPlayingCard(0) shouldBe Some(firstAttack)
      controller.processBotMove()

      game.player2.getHand should contain(firstAttack)
      game.attacker shouldBe game.player1
      game.state shouldBe a[AttackState]

      controller.processPlayingCard(0) shouldBe Some(secondAttack)

      game.attackingCard shouldBe Some(secondAttack)
      game.state shouldBe a[DefendState]
    }
  }
}
