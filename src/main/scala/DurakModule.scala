import com.google.inject.{AbstractModule, Provides, Singleton}
import command.History
import controller.ControllerInterface
import model.{BotStrategy, GameInterface}
import net.codingwell.scalaguice.ScalaModule
import util.ObservableInterface
import view.{GUI, TUI}

// Each injector owns a separate session.
final class DurakModule extends AbstractModule with ScalaModule {
  override def configure(): Unit = {
    bind[GameInterface].toInstance(GameInterface.startGame())
    bind[BotStrategy].toInstance(BotStrategy.easy())
    bind[History].toInstance(History.empty())
    bind[ObservableInterface].toInstance(ObservableInterface.empty())
  }

  @Provides @Singleton
  def controllerFor(game: GameInterface, strategy: BotStrategy, history: History,
                    observable: ObservableInterface): ControllerInterface =
    ControllerInterface(game, strategy, history, observable)

  @Provides @Singleton
  def terminal(controller: ControllerInterface): TUI = {
    val tui = TUI(controller)
    controller.add(tui)
    tui
  }

  @Provides @Singleton
  def window(controller: ControllerInterface): GUI = GUI(controller)
}
