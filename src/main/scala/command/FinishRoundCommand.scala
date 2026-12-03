package command

import model.{Game, GameBackup}

class FinishRoundCommand(game: Game, successfulDefense: Boolean) extends Command {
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
