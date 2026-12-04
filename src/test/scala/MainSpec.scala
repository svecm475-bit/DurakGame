import durak.DurakApplication
import javafx.scene.control.Label
import javafx.scene.layout.{BorderPane, HBox, VBox}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import scalafx.stage.Stage
import view.FxTestRuntime

class MainSpec extends AnyWordSpec with Matchers {
  "DurakApplication" should {
    "open the primary game window from the entry point" in {
      val stage = FxTestRuntime.startupWindow
      FxTestRuntime.run {
        stage.isShowing shouldBe true
        stage.getTitle shouldBe "Durak Game"
        stage.getWidth shouldBe 900.0
        stage.getHeight shouldBe 600.0
        stage.getScene.getRoot shouldBe a[BorderPane]
      }
    }

    "open a window using the same game as the terminal view" in {
      val (stage, root, card) = FxTestRuntime.run {
        val stage = new Stage()
        val tui = DurakApplication.open(stage)
        val root = stage.delegate.getScene.getRoot.asInstanceOf[BorderPane]
        try {
          stage.showing.value shouldBe true
          stage.title.value shouldBe "Durak Game"
          tui.controller.getPlayerHand should have size 6
          val top = root.getTop.asInstanceOf[VBox]
          top.getChildren.get(3).asInstanceOf[Label].getText shouldBe
            s"Trump: ${tui.controller.getTrumpCard}"
          val card = tui.controller.getPlayerHand.head
          tui.controller.processPlayingCard(0) shouldBe Some(card)
          (stage, root, card)
        } catch {
          case error: Throwable =>
            stage.close()
            throw error
        }
      }

      FxTestRuntime.run {
        try {
          val center = root.getCenter.asInstanceOf[VBox]
          val table = center.getChildren.get(1).asInstanceOf[HBox]
          table.getChildren.getFirst.asInstanceOf[Label].getText shouldBe card.toString
        } finally stage.close()
      }
    }
  }
}
