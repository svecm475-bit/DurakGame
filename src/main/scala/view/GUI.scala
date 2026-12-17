package view

import controller.ControllerInterface
import util.Observer
import scalafx.stage.Stage

trait GUI extends Observer {
  def show(stage: Stage): Unit
}

object GUI {
  def apply(controller: ControllerInterface): GUI = new impl.GraphicalView(controller)
}
