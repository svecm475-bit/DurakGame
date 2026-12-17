package model

import shared.CardInterface as Card
import model.impl.*

object GuiGames {
  def endgame(human: List[Card], bot: List[Card]): GameInterface =
    new Game(new Player(human), new Player(bot), new Deck(Nil), Card(14, "♠"))

  def discarded(game: GameInterface): List[Card] = game.createBackup() match {
    case snapshot: Snapshot => snapshot.discardCards
  }

  def createGame(): GameInterface = {
    val player1 = new Player(List(
      Card(6, "♥"),
      Card(7, "♣")
    ))

    val player2 = new Player(List(
      Card(8, "♥")
    ))

    val deck = new Deck(List(
      Card(9, "♣"),
      Card(10, "♣"),
      Card(11, "♠"),
      Card(12, "♣"),
      Card(13, "♣"),
      Card(10, "♦"),
      Card(11, "♦"),
      Card(12, "♦")
    ))

    new Game(player1, player2, deck, Card(14, "♠"))
  }

}
