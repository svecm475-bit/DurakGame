
package view

import javafx.application.Platform
import javafx.stage.Stage

import java.util.concurrent.{CountDownLatch, FutureTask, TimeUnit}

object FxTestRuntime {

  lazy val startupWindow: Stage = {
    System.setProperty("glass.platform", "Headless")
    System.setProperty("prism.order", "sw")

    val initialized = new CountDownLatch(1)

    try {
      Platform.startup(() => {
        Platform.setImplicitExit(false)
        initialized.countDown()
      })
    } catch {
      case _: IllegalStateException =>
        Platform.runLater(() => initialized.countDown())
    }

    initialized.await(45, TimeUnit.SECONDS)

    submit {
      new Stage()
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

