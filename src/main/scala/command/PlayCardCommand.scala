package command

import model.{GameInterface, GameBackup, Card, DefendState, AttackState}

class PlayCardCommand(game: GameInterface, index: Int) extends Command{
  private var backup:Option[GameBackup] = None
  private var playedCard:Option[Card] = None

  override def execute(): Option[Unit] = {
    val player = game.getCurrentPlayer
      player match {
        case Some(player) =>
          val selectedCard = player.getHand.lift(index)
          if (game.isAttackState) {
            if (!selectedCard.exists(game.canAttack)) {
              return None
            }
          }

          if (game.isDefendState) {
            val validDefense = for {
              attack <- game.pendingAttack
              defense <- selectedCard
            } yield defense.canBeat(attack, game.getTrumpSuit)

            if (!validDefense.contains(true)) {
              return None
            }
          }
          val savedGame = game.createBackup()
          val card = player.playCard(index)
          card match {
            case Some(card) =>
              game.playCard(card)
              backup = Some(savedGame)
              playedCard = Some(card)
              Some(())
            case None => None
          }
        case None => None
      }
  }

  override def undo(): Unit = {
    backup match {
      case Some(savedGame) => game.restoreBackup(savedGame)
      case None => println("Command was not executed")
    }
  }

  def getPlayedCard: Option[Card] = playedCard

}
