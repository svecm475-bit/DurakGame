package command.impl

import command.*
import shared.CardInterface
import model.{CardPlay, GameBackup}

private[command] final class PlayCardCommand(game: CardPlay, index: Int) extends Command[CardInterface] {
  private var backup: Option[GameBackup] = None

  override def execute(): Option[CardInterface] = {
    val saved = game.createBackup()
    game.playAt(index).map { card =>
      backup = Some(saved)
      card
    }
  }

  override def undo(): Unit = {
    backup match {
      case Some(savedGame) => game.restoreBackup(savedGame)
      case None => println("Command was not executed")
    }
  }
}
