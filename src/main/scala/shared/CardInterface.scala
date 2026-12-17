package shared

trait CardInterface {
  def rank: Int
  def suit: String
}

object CardInterface {
  def apply(rank: Int, suit: String): CardInterface = impl.Card(rank, suit)
}
