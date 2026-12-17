import com.google.inject.Guice
import net.codingwell.scalaguice.InjectorExtensions.*
import scalafx.stage.Stage
import view.{GUI, TUI}

object DurakApplication {
  def open(stage: Stage): TUI = {
    val injector = Guice.createInjector(new DurakModule)
    val tui = injector.instance[TUI]
    injector.instance[GUI].show(stage)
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
