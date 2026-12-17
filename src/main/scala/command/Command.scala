package command

import shared.CardInterface
import model.{CardPlay, RoundEnd}

trait Command[A] {
  def execute(): Option[A]
  def undo(): Unit
}

object Command {
  def play(game: CardPlay, index: Int): Command[CardInterface] =
    new impl.PlayCardCommand(game, index)

  def finish(game: RoundEnd, successfulDefense: Boolean): Command[Unit] =
    new impl.FinishRoundCommand(game, successfulDefense)
}
