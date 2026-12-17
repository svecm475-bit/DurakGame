
package command

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class UndoMechanismSpec extends AnyWordSpec with Matchers {

  "UndoMechanism" should {

    "execute a command and undo it" in {
      val undoMechanism = new UndoMechanism()
      var value = 0

      val command = new Command[Unit] {
        override def execute(): Option[Unit] = {
          value += 1
          Some(())
        }

        override def undo(): Unit = {
          value -= 1
        }
      }

      undoMechanism.doStep(command) shouldBe Some(())
      value shouldBe 1

      undoMechanism.undoStep()
      value shouldBe 0
    }

    "not save a failed command in undo history" in {
      val undoMechanism = new UndoMechanism()
      var undoCalled = false

      val command = new Command[Unit] {
        override def execute(): Option[Unit] = None

        override def undo(): Unit = {
          undoCalled = true
        }
      }

      undoMechanism.doStep(command) shouldBe None

      undoMechanism.undoStep()

      undoCalled shouldBe false
    }

    "handle undo when history is empty" in {
      val undoMechanism = new UndoMechanism()
      val output = new java.io.ByteArrayOutputStream()

      Console.withOut(output) {
        undoMechanism.undoStep()
      }

      output.toString("UTF-8") should include("Nothing to undo")
    }
    "do nothing when redo stack is empty" in {
      val undoMechanism = new UndoMechanism()

      val output = new java.io.ByteArrayOutputStream()
      Console.withOut(output)(undoMechanism.redoStep())
      output.toString("UTF-8") should include("Nothing to redo")
    }
    "should do nothing when undo stack is empty" in {
      val undo = new UndoMechanism()
      undo.undoStep()
    }
    "should handle failed redo" in {
      val undo = new UndoMechanism()
      var count = 0

      val command = new Command[Unit] {
        override def execute(): Option[Unit] = {
          count += 1
          if (count == 1) Some(()) else None
        }

        override def undo(): Unit = ()
      }

      undo.doStep(command)
      undo.undoStep()
      undo.redoStep()

      count shouldBe 2
    }

    }
  }

