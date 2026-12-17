package view

import shared.{CardInterface as Card, GameResult}
import view.impl.*
import controller.ControllerInterface
import org.scalamock.scalatest.MockFactory
import org.scalatest.wordspec.AnyWordSpec

class ViewMockSpec extends AnyWordSpec with MockFactory {
  "TUI" should {
    "forward the selected index and request a bot response only after success" in {
      val controller = mock[ControllerInterface]
      inSequence {
        (() => controller.isGameFinished).expects().returning(false)
        (() => controller.isHumanTurn).expects().returning(true)
        (controller.processPlayingCard).expects(2).returning(Some(Card(9, "♥")))
        (() => controller.processBotMove()).expects()
        (() => controller.isGameFinished).expects().returning(false)
        (() => controller.isHumanTurn).expects().returning(true)
        (controller.processPlayingCard).expects(8).returning(None)
      }
      Console.withIn(new java.io.ByteArrayInputStream("play\n2\nplay\n8\nq\n".getBytes)) {
        TUI(controller).gameLoop()
      }
    }
  }

  "GUI" should {
    "subscribe, display face cards and unsubscribe on close" in {
      val controller = mock[ControllerInterface]
      val cards = List(Card(11, "♠"), Card(12, "♥"), Card(13, "♦"), Card(14, "♣"))
      FxTestRuntime.run {
        val gui = new GraphicalView(controller)
        val stage = new scalafx.stage.Stage()
        (controller.add).expects(gui)
        (() => controller.getResult).expects().returning(GameResult.InProgress)
        (() => controller.getTurnMessage).expects().returning("Ready")
        (() => controller.getOpponentCardsCount).expects().returning(3)
        (() => controller.getCardsInDeck).expects().returning(10)
        (() => controller.getTrumpCard).expects().returning(cards.head)
        (() => controller.getTable).expects().returning(Nil)
        (() => controller.getPlayerHand).expects().returning(cards)
        (controller.remove).expects(gui)
        gui.show(stage)
        try {
          assert(gui.statusLabel.text.value == "Ready")
          val paths = gui.handBox.delegate.getChildren.toArray.toList.map {
            case image: javafx.scene.image.ImageView => image.getImage.getUrl.split("/").last
          }
          assert(paths == List("spades_J.png", "hearts_Q.png", "diamonds_K.png", "clubs_A.png"))
        } finally stage.close()
      }
    }
  }
}
