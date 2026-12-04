package hu.rushhour.ai;

import hu.rushhour.engine.GameEngine;
import hu.rushhour.model.Move;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Uniformly random move strategy over all valid one-step moves.
 */
public class RandomMoveStrategy implements MoveStrategy {
    private final Random random;

    /**
     * Creates a random move strategy using a default {@link Random} instance.
     */
    public RandomMoveStrategy() {
        this(new Random());
    }

    /**
     * Creates a random move strategy using an injected {@link Random} instance (useful for deterministic tests).
     *
     * @param random pseudo-random generator
     */
    public RandomMoveStrategy(Random random) {
        this.random = random;
    }

    /**
     * Generates all valid moves and selects one uniformly at random.
     *
     * @param engine active game engine
     * @return randomly selected valid move, or empty if none are available
     */
    @Override
    public Optional<Move> chooseMove(GameEngine engine) {
        List<Move> validMoves = engine.generateValidMoves();
        if (validMoves.isEmpty()) {
            return Optional.empty();
        }
        int index = random.nextInt(validMoves.size());
        return Optional.of(validMoves.get(index));
    }
}