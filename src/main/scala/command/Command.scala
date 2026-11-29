package command
import scala.util.Try

trait Command {
  def execute(): Option[Unit]
  def undo(): Unit
}
