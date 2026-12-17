package command

import model.{CardInterface, CardPlay, RoundEnd}

trait Command[A] {
  def execute(): Option[A]
  def undo(): Unit
}

object Command {
  def play(game: CardPlay, index: Int): Command[CardInterface] =
    new PlayCardCommand(game, index)

  def finish(game: RoundEnd, successfulDefense: Boolean): Command[Unit] =
    new FinishRoundCommand(game, successfulDefense)
}
