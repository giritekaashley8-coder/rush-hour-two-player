package hu.rushhour.ai;

import hu.rushhour.engine.GameEngine;
import hu.rushhour.model.Move;

import java.util.Optional;

/**
 * Strategy interface for selecting a move for the machine opponent.
 */
public interface MoveStrategy {
    /**
     * Selects a move based on the current game engine state.
     *
     * @param engine active game engine
     * @return chosen move, or empty if no valid move exists
     */
    Optional<Move> chooseMove(GameEngine engine);
}