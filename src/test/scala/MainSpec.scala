import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

import scalafx.application.Platform
import view.GUI

import java.io.ByteArrayInputStream

class MainSpec extends AnyWordSpec with Matchers {

  "Main" should {

    "start the game, initialize the GUI and start the TUI thread" in {
      val oldInput = System.in

      
      System.setIn(new ByteArrayInputStream("q\n".getBytes("UTF-8")))

      val applicationThread = new Thread(() => main())
      applicationThread.setDaemon(true)

      try {
        applicationThread.start()

        
        val deadline = System.currentTimeMillis() + 15000

        while (GUI.statusLabel == null &&
          System.currentTimeMillis() < deadline) {
          Thread.sleep(100)
        }

        GUI.controller should not be null
        GUI.statusLabel should not be null
        GUI.opponentLabel should not be null
        GUI.deckLabel should not be null
        GUI.trumpLabel should not be null
        GUI.handBox should not be null
        GUI.tableBox should not be null
        GUI.root should not be null

        GUI.controller.getPlayerHand should not be null
        GUI.controller.getTrumpCard should not be null
      } finally {
        Platform.exit()
        System.setIn(oldInput)
      }
    }
  }
}


