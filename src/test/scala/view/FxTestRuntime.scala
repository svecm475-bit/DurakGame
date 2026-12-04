package view

import javafx.application.Platform
import javafx.stage.{Stage, Window}

import java.io.ByteArrayInputStream
import java.util.concurrent.{FutureTask, TimeUnit}

object FxTestRuntime {
  lazy val startupWindow: Stage = {
    System.setProperty("glass.platform", "Headless")
    System.setProperty("prism.order", "sw")
    Console.withIn(new ByteArrayInputStream(Array.emptyByteArray)) {
      durak.main()
    }
    submit {
      Platform.setImplicitExit(false)
      Window.getWindows.getFirst.asInstanceOf[Stage]
    }
  }

  private def submit[A](body: => A): A = {
    val task = new FutureTask[A](() => body)
    Platform.runLater(task)
    task.get(45, TimeUnit.SECONDS)
  }

  def run[A](body: => A): A = {
    startupWindow
    submit(body)
  }
}
