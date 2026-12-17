package model.impl


private[model] class SuccessfulDefense extends RoundTemplate {
  override protected def processCards(game: Game): Unit = {
    val cards = game.table.flatMap { case (attack, defense) =>
      attack :: defense.toList
    }

    game.discardPile = game.discardPile ++ cards
  }

  override protected def updateRoles(game: Game): Unit = {
    val previousAttacker = game.attacker

    game.attacker = game.defender
    game.defender = previousAttacker
  }
}
