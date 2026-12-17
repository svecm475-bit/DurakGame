package view.impl

import view.*
import controller.ControllerInterface
import shared.{CardInterface, GameResult}
import scalafx.application.Platform
import scalafx.scene.Scene
import scalafx.scene.control.{Button,Label}
import scalafx.scene.layout.{BorderPane,HBox,VBox}
import scalafx.stage.Stage
import scalafx.geometry.Pos
import scalafx.scene.image.{Image,ImageView}
import scalafx.scene.layout.StackPane
import scalafx.scene.shape.Rectangle
import scalafx.scene.paint.Color

private[view] final class GraphicalView(private[view] val controller: ControllerInterface) extends GUI {
  private[view] val statusLabel = new Label()
  private[view] val opponentLabel = new Label()
  private[view] val deckLabel = new Label()
  private[view] val trumpLabel = new Label()

  private[view] val handBox = new HBox()
  private[view] val tableBox = new HBox()
  private[view] val root = new BorderPane()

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
    val gameTableLabel = new Label("Game Table")
    gameTableLabel.textFill = Color.White
    centerArea.children.addAll(gameTableLabel, tableBox)

    // Add the player's hand and action buttons to the bottom area
    bottomArea.children.addAll(new Label("Your Hand"), handBox, actionBox)

    root.top = createZone(topArea,Color.LightGreen)
    root.center = createZone(centerArea,Color.DarkGreen)
    root.bottom = createZone(bottomArea,Color.LightGreen)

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
  private[view] def refresh(): Unit = controller.synchronized {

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
    getTableImagePaths.foreach { pair =>
      val attackingCard = createCardImage(pair._1)

      val defendingCard = pair._2 match {
        case Some(path) => createCardImage(path)
        case None => new Label("-")
      }


      tableBox.children.addAll(attackingCard, defendingCard)
    }

    // Clear the previous cards from the player's hand
    handBox.children.clear()


    // Resolve the card against the current hand when the button is clicked.
    var index = 0
    getPlayerHandImagePaths.foreach { path =>
      val cardImage = createCardImage(path)

      val cardIndex = index

      cardImage.onMouseClicked = _ => controller.synchronized {
        controller.processPlayingCard(cardIndex).foreach { _ =>
          controller.processBotMove()
        }
        // Refresh the interface after the move
        refresh()
      }
      handBox.children.add(cardImage)

      index += 1
    }

  }
  private def createCardImage(path: String): ImageView = {
    val image = new Image(getClass.getResource(path).toExternalForm)

    val imageView = new ImageView(image)
    imageView.fitWidth = 64
    imageView.fitHeight = 96
    imageView.preserveRatio = true

    imageView
  }
  private def createZone(content: VBox, color: Color): StackPane ={
    val zone = new StackPane()
    val background = new Rectangle()

    background.width <== zone.width
    background.height <== zone.height

    background.fill = color

    zone.children.addAll(background,content)

    zone
  }
  override def update(): Unit = {
    Platform.runLater{
      refresh()
    }
  }

  private def getCardImagePath(card: CardInterface): String = {
    val suitName = card.suit match {
      case "♥" => "hearts"
      case "♦" => "diamonds"
      case "♣" => "clubs"
      case "♠" => "spades"
    }
    val rankName = card.rank match {
      case 11 => "J"
      case 12 => "Q"
      case 13 => "K"
      case 14 => "A"
      case r => r.toString
    }
    s"/cards/${suitName}_${rankName}.png"
  }

  private def getPlayerHandImagePaths: List[String] = {
    controller.getPlayerHand.map(getCardImagePath)
  }

  private def getTableImagePaths: List[(String, Option[String])] = {
    controller.getTable.map { case (attack, defend) =>
      (getCardImagePath(attack), defend.map(getCardImagePath))
    }
  }
}
