package model.impl


private[model] class FailedDefense extends RoundTemplate {

  override protected def processCards(game: Game): Unit = {
    val cards = game.table.flatMap { case (attack, defense) =>
      attack :: defense.toList
    }

    cards.foreach(game.defender.addCard)
  }
}
