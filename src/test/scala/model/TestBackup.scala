package model

import model.impl.*

object TestBackup {
  def empty: GameBackup = Snapshot(Nil, Nil, Nil, Nil, new Player(Nil), new Player(Nil),
    new AttackState, None, None, Nil)
}
