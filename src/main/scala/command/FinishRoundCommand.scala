package command

import model.{GameInterface, GameBackup}

class FinishRoundCommand(game: GameInterface, successfulDefense: Boolean) extends Command {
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
