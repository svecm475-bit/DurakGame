package util

trait ObservableInterface {
  def add(observer: Observer): Unit

  def remove(observer: Observer): Unit

  def notifyObservers(): Unit
}
object ObservableInterface {
  def empty(): ObservableInterface = new impl.Observable()
}
