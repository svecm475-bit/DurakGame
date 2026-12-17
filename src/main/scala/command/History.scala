package command

trait History {
  def doStep[A](command: Command[A]): Option[A]
  def undoStep(): Unit
  def redoStep(): Unit
}

object History {
  def empty(): History = new impl.UndoMechanism()
}
