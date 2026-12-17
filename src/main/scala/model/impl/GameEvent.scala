package model.impl


// Represents an event that can occur during the game.
private[model] trait GameEvent

// Fired when the attacking player plays a card.
private[model] case object CardAttacked extends GameEvent
// Fired when the defending player beats an attacking card.
private[model] case object CardDefended extends GameEvent
// Fired when the current round is finished.
private[model] case object RoundFinished extends GameEvent

private[model] case object RoundStarted extends GameEvent
