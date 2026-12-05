package view

import controller.ControllerInterface
import model.GameResult
import util.Observer

import scalafx.application.Platform
import scalafx.scene.Scene
import scalafx.scene.control.{Button,Label}
import scalafx.scene.layout.{BorderPane,HBox,VBox}
import scalafx.stage.Stage
import scalafx.geometry.Pos

final class GUI(val controller: ControllerInterface) extends Observer {
  val statusLabel = new Label()
  val opponentLabel = new Label()
  val deckLabel = new Label()
  val trumpLabel = new Label()
  val handBox = new HBox()
  val tableBox = new HBox()
  val root = new BorderPane()

  def show(stage: Stage): Unit = {
    handBox.alignment = Pos.Center
    handBox.spacing = 10
    tableBox.alignment = Pos.Center
    tableBox.spacing = 20

    // Create separate areas for the game interface
    val topArea = new VBox()
    val centerArea = new VBox()
    val bottomArea = new VBox()

    topArea.spacing = 10
    centerArea.spacing = 20
    centerArea.alignment = Pos.Center
    bottomArea.spacing = 10
    bottomArea.alignment = Pos.Center

    // Create buttons for game actions
    val actionBox = new HBox()
    val passButton = new Button("Pass")
    val takeButton = new Button("Take cards")
    val undoButton = new Button("Undo")
    val redoButton = new Button("Redo")

    passButton.setPrefSize(110, 40)
    takeButton.setPrefSize(110, 40)
    undoButton.setPrefSize(110, 40)
    redoButton.setPrefSize(110, 40)

    passButton.onAction = _ => controller.synchronized {
      if (controller.pass()) controller.processBotMove()
      refresh()
    }

    takeButton.onAction = _ => controller.synchronized {
      if (controller.takeCards()) controller.processBotMove()
      refresh()
    }

    undoButton.onAction = _ => controller.synchronized {
      controller.undo()
      refresh()
    }

    redoButton.onAction = _ => controller.synchronized {
      controller.redo()
      refresh()
    }

    actionBox.children.addAll(passButton,takeButton,undoButton,redoButton)


    // Add game information to the top area
    topArea.children.addAll(statusLabel,opponentLabel,deckLabel,trumpLabel)

    // Add the game table to the center area
    centerArea.children.addAll(new Label("Game Table"), tableBox)

    // Add the player's hand and action buttons to the bottom area
    bottomArea.children.addAll(new Label("Your Hand"), handBox, actionBox)

    root.top = topArea
    root.center = centerArea
    root.bottom = bottomArea

    stage.title = "Durak Game"
    stage.height = 600
    stage.width = 900
    stage.scene = new Scene(root)
    stage.onHidden = _ => controller.synchronized {
      controller.remove(this)
    }
    controller.synchronized {
      controller.add(this)
      refresh()
    }
    stage.show()
  }

  // Update the displayed information
  def refresh(): Unit = controller.synchronized {

    // Update the game status and card counts
    statusLabel.text = controller.getResult match {
      case GameResult.InProgress => controller.getTurnMessage
      case GameResult.HumanWon => "YOU WIN!"
      case GameResult.BotWon => "YOU LOSE!"
      case GameResult.Draw => "DRAW!"
    }
    opponentLabel.text = s"Opponent cards:  ${controller.getOpponentCardsCount}"
    deckLabel.text = s"Cards in deck: ${controller.getCardsInDeck}"
    trumpLabel.text = s"Trump: ${controller.getTrumpCard}"

    // Clear the previous cards from the game table
    tableBox.children.clear()

    // Display all attacking and defending cards
    controller.getTable.foreach { pair =>
      val attackLabel = new Label(pair._1.toString)
      val defendLabel = new Label(pair._2.map(_.toString).getOrElse("-"))

      tableBox.children.addAll(attackLabel, defendLabel)
    }

    // Clear the previous cards from the player's hand
    handBox.children.clear()

    // Resolve the card against the current hand when the button is clicked.
    for (card <- controller.getPlayerHand) {
      val cardButton = new Button(card.toString)
      cardButton.setPrefSize(75,100)

      cardButton.onAction = _ => controller.synchronized {
        val index = controller.getPlayerHand.indexOf(card)
        controller.processPlayingCard(index).foreach { _ =>
          controller.processBotMove()
        }
        // Refresh the interface after the move
        refresh()
      }
      handBox.children.add(cardButton)
    }

  }
  override def update(): Unit = {
    Platform.runLater{
      refresh()
    }
  }

}
