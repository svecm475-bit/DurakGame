package view

import controller.GameController
import util.Observer

import scalafx.application.{JFXApp3,Platform}
import scalafx.scene.Scene
import scalafx.scene.control.{Button,Label}
import scalafx.scene.layout.{BorderPane,HBox,VBox}
import scalafx.scene.paint.Color
import scalafx.geometry.Pos

object GUI extends JFXApp3 with Observer {
  var controller: GameController = null

  var statusLabel: Label = null
  var opponentLabel: Label = null
  var deckLabel: Label = null
  var trumpLabel: Label = null

  var handBox: HBox = null
  var tableBox: HBox = null

  var root: BorderPane = null

  // Set the controller shared with the TUI
  def setController(gameController: GameController): Unit = {
    controller = gameController
  }
  // Initialize the GUI
  override def start(): Unit = {
    // Register the GUI as an observer of the controller
    controller.add(this)

    // Create labels for game information
    statusLabel = new Label()
    opponentLabel = new Label()
    deckLabel = new Label()
    trumpLabel = new Label()

    // Create boxes for the player's hand and game table
    handBox = new HBox()
    tableBox = new HBox()

    handBox.alignment = Pos.Center
    handBox.spacing = 10
    tableBox.alignment = Pos.Center
    tableBox.spacing = 20

    // Create main layout
    root = new BorderPane()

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

    passButton.onAction = _ => {
      controller.pass()
      controller.processBotMove()
      refresh()
    }

    takeButton.onAction = _ => {
      controller.takeCards()
      controller.processBotMove()
      refresh()
    }

    undoButton.onAction = _ => {
      controller.undo()
      refresh()
    }

    redoButton.onAction = _ => {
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

    stage = new JFXApp3.PrimaryStage {
      title = "Durak Game"
      height = 600
      width = 900
      scene = new Scene(root)
    }
    // Display the initial game state
    refresh()
  }

  // Update the displayed information
  def refresh(): Unit = {

    // Update the game status and card counts
    statusLabel.text = controller.getTurnMessage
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

    val hand = controller.getPlayerHand

    // Create a button for each card in the player's hand
    for (index <- hand.indices) {
      val card = hand(index)
      val cardButton = new Button(card.toString)
      cardButton.setPrefSize(75,100)

      cardButton.onAction = _ => {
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
