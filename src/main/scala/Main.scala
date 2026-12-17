import controller.{ControllerInterface, GameController}
import model.{EasyStrategy, Game}
import scalafx.stage.Stage
import view.{GUI, TUI}

object DurakApplication {
  def open(stage: Stage): TUI = {
    val controller: ControllerInterface = new GameController(Game.startGame(), new EasyStrategy)
    val tui = new TUI(controller)
    controller.add(tui)
    new GUI(controller).show(stage)
    tui
  }

  def startTui(tui: TUI): Thread = {
    Thread.startVirtualThread(() => {
      tui.displayGame()
      tui.gameLoop()
    })
  }
}


@main def main(): Unit = {
  javafx.application.Platform.startup(() => {
    val tui = DurakApplication.open(new Stage())
    DurakApplication.startTui(tui)
  })
}
