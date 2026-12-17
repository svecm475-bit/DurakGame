package view

import controller.ControllerInterface
import util.Observer

trait TUI extends Observer {
  def displayGame(): Unit
  def gameLoop(): Unit
}

object TUI {
  def apply(controller: ControllerInterface): TUI = new impl.TerminalView(controller)
}
