import controller.GameController
import model.Game
import view.{TUI,GUI}

@main def main(): Unit = {
  // Create game and controller
  val game = Game.startGame()
  val controller = new GameController(game)

  // Create TUI and register it as observer
  val tui = new TUI(controller)
  controller.add(tui)

  // Give the same controller to GUI
  GUI.setController(controller)

  // Create a separate thread for the TUI
  val tuiThread = new Thread(() => {
    tui.displayGame()
    tui.gameLoop()
  })

  // Make the TUI thread a background thread
  tuiThread.setDaemon(true)
  tuiThread.start()

  GUI.main(Array.empty[String])
}

