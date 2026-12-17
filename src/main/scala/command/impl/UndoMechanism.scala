package command.impl

import command.*

private[command] final class UndoMechanism extends History {
  // Stores commands that can be undone
  private var undoStack: List[Command[?]] = List()
  private var redoStack: List[Command[?]] = List()
  // Executes a command and saves it in the undo history
  def doStep[A](command: Command[A]): Option[A] = {
    val result = command.execute()

    result match {
      case Some(_) =>
        undoStack = command :: undoStack
        // Clear redo history after a new action
        redoStack = List()

      case None =>
        ()
    }

    result
  }
  // Undoes the last executed command
  def undoStep() : Unit = {
    undoStack match {
      case head :: tail =>
        head.undo()
        undoStack = tail
        redoStack = head :: redoStack

      case Nil =>
        println("Nothing to undo")
    }
  }
  def redoStep() : Unit = {
    redoStack match {
      case head :: tail =>
        head.execute() match {
          case Some(_) =>
            redoStack = tail
            undoStack = head :: undoStack

          case None => ()
        }
      case Nil => println("Nothing to redo")
    }
  }

}
