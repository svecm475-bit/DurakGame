package command.impl

import command.*
import model.{RoundEnd, GameBackup}

private[command] final class FinishRoundCommand(game: RoundEnd, successfulDefense: Boolean) extends Command[Unit] {
  private var backup: Option[GameBackup] = None

  override def execute(): Option[Unit] = {
    if (game.isFinished) None
    else {
      val savedGame = game.createBackup()
      game.finishRound(successfulDefense)
      backup = Some(savedGame)
      Some(())
    }
  }

  override def undo(): Unit = backup.foreach(game.restoreBackup)
}
