package model.impl


private[model] abstract class RoundTemplate {

  final def finishRound(game: Game): Unit = {
    if (!game.isFinished) {
      game.changeState(RoundFinished)
      processCards(game)
      drawCards(game)
      updateRoles(game)
      clearTable(game)
      game.advanceAfterRound()
    }
  }

  protected def processCards(game: Game): Unit

  private def drawCards(game: Game): Unit = {
    game.attacker.drawUpToSix(game.deck)
    game.defender.drawUpToSix(game.deck)
  }

  private def clearTable(game: Game): Unit = {
    game.table = List.empty
    game.attackingCard = None
    game.defendingCard = None
  }

  protected def updateRoles(game: Game): Unit = {
    // pass
  }
}
