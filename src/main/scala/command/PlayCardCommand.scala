package command

import model.{Game, GameBackup, Card, DefendState, AttackState}
import scala.util.{Try, Success, Failure}

class PlayCardCommand(game: Game, index: Int) extends Command{
  private var backup:Option[GameBackup] = None
  private var playedCard:Option[Card] = None

  override def execute(): Option[Unit] = {
    val player = game.state.currentPlayer(game)
      player match {
        case Some(player) =>
          val selectedCard = player.getHand.lift(index)
          if (game.state.isInstanceOf[AttackState]) {
            if (!selectedCard.exists(game.canAttack)) {
              return None
            }
          }

          if (game.state.isInstanceOf[DefendState]) {
            val validDefense = for {
              attack <- game.table.collectFirst {
                case (attack, None) => attack
              }
              defense <- selectedCard
            } yield defense.canBeat(attack, game.trumpCard.suit)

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
