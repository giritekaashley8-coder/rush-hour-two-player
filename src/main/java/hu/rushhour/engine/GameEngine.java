package hu.rushhour.engine;

import hu.rushhour.model.Board;
import hu.rushhour.model.Move;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.Player;
import hu.rushhour.model.Vehicle;
import hu.rushhour.model.VehicleType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Manages turn-based gameplay, move validation, reachable move generation, and win detection
 * for two-player Rush Hour.
 */
public class GameEngine {
    private static final Logger log = LoggerFactory.getLogger(GameEngine.class);

    private Board board;
    private Player currentTurn;
    private Player winner;

    /**
     * Initializes a new game engine on the given board with {@link Player#HUMAN} moving first.
     *
     * @param board initial validated board state
     */
    public GameEngine(Board board) {
        if (board == null) {
            throw new IllegalArgumentException("Board must not be null");
        }
        this.board = board;
        this.currentTurn = Player.HUMAN;
        this.winner = null;
        log.info("Game initialized. First turn: {}", currentTurn);
    }

    /**
     * Returns the current board instance used by the engine.
     *
     * @return current board
     */
    public Board getBoard() {
        return board;
    }

    /**
     * Returns the player whose turn is currently active.
     *
     * @return current player turn
     */
    public Player getCurrentTurn() {
        return currentTurn;
    }

    /**
     * Returns the winning player if the game has reached a terminal state.
     *
     * @return optional winner
     */
    public Optional<Player> getWinner() {
        return Optional.ofNullable(winner);
    }

    /**
     * Indicates whether a player has already won the game.
     *
     * @return {@code true} if the game is over
     */
    public boolean isGameOver() {
        return winner != null;
    }

    /**
     * Generates all legal sliding moves reachable in one turn from the current board state.
     *
     * @return list of valid moves
     */
    public List<Move> generateValidMoves() {
        List<Move> moves = new ArrayList<>();
        for (Vehicle v : board.getVehicles()) {
            if (v.getOrientation() == Orientation.HORIZONTAL) {
                for (int c = v.getCol() - 1; c >= 0; c--) {
                    if (board.occupantAt(v.getRow(), c, v.getId()) != null) {
                        break;
                    }
                    moves.add(new Move(v.getId(), 0, c - v.getCol()));
                }
                for (int c = v.getCol() + v.getLength(); c < board.getCols(); c++) {
                    if (board.occupantAt(v.getRow(), c, v.getId()) != null) {
                        break;
                    }
                    moves.add(new Move(v.getId(), 0, c - (v.getCol() + v.getLength()) + 1));
                }
            } else {
                for (int r = v.getRow() - 1; r >= 0; r--) {
                    if (board.occupantAt(r, v.getCol(), v.getId()) != null) {
                        break;
                    }
                    moves.add(new Move(v.getId(), r - v.getRow(), 0));
                }
                for (int r = v.getRow() + v.getLength(); r < board.getRows(); r++) {
                    if (board.occupantAt(r, v.getCol(), v.getId()) != null) {
                        break;
                    }
                    moves.add(new Move(v.getId(), r - (v.getRow() + v.getLength()) + 1, 0));
                }
            }
        }
        return moves;
    }

    /**
     * Validates and applies a player's move, checks win conditions, and advances the turn.
     *
     * @param player player attempting the move
     * @param move   requested vehicle displacement
     * @return {@code true} if the move was valid and applied, {@code false} otherwise
     */
    public boolean applyMove(Player player, Move move) {
        if (isGameOver()) {
            log.warn("Move rejected: game is already over. Winner: {}", winner);
            return false;
        }
        if (player != currentTurn) {
            log.warn("Move rejected: expected turn {}, got {}", currentTurn, player);
            return false;
        }

        Optional<Vehicle> vehicleOpt = board.findVehicle(move.vehicleId());
        if (vehicleOpt.isEmpty()) {
            log.warn("Move rejected: unknown vehicle {}", move.vehicleId());
            return false;
        }

        Vehicle v = vehicleOpt.get();
        if (v.getOrientation() == Orientation.HORIZONTAL && move.deltaRow() != 0) {
            log.warn("Move rejected: horizontal vehicle {} cannot move vertically", v.getId());
            return false;
        }
        if (v.getOrientation() == Orientation.VERTICAL && move.deltaCol() != 0) {
            log.warn("Move rejected: vertical vehicle {} cannot move horizontally", v.getId());
            return false;
        }

        int newRow = v.getRow() + move.deltaRow();
        int newCol = v.getCol() + move.deltaCol();

        if (v.getOrientation() == Orientation.HORIZONTAL) {
            if (newCol < 0 || newCol + v.getLength() > board.getCols()) {
                log.warn("Move rejected: {} exceeds column bounds", v.getId());
                return false;
            }
            int start = Math.min(v.getCol(), newCol);
            int end = Math.max(v.getCol() + v.getLength() - 1, newCol + v.getLength() - 1);
            for (int c = start; c <= end; c++) {
                if (c >= v.getCol() && c < v.getCol() + v.getLength()) {
                    continue;
                }
                if (board.occupantAt(v.getRow(), c, v.getId()) != null) {
                    log.warn("Move rejected: path blocked at ({}, {})", v.getRow(), c);
                    return false;
                }
            }
        } else {
            if (newRow < 0 || newRow + v.getLength() > board.getRows()) {
                log.warn("Move rejected: {} exceeds row bounds", v.getId());
                return false;
            }
            int start = Math.min(v.getRow(), newRow);
            int end = Math.max(v.getRow() + v.getLength() - 1, newRow + v.getLength() - 1);
            for (int r = start; r <= end; r++) {
                if (r >= v.getRow() && r < v.getRow() + v.getLength()) {
                    continue;
                }
                if (board.occupantAt(r, v.getCol(), v.getId()) != null) {
                    log.warn("Move rejected: path blocked at ({}, {})", r, v.getCol());
                    return false;
                }
            }
        }

        v.setPosition(newRow, newCol);
        log.info("Player {} moved {} by (dRow={}, dCol={}) to ({}, {})",
                player, v.getId(), move.deltaRow(), move.deltaCol(), newRow, newCol);

        if (player == Player.HUMAN && board.isHeroAtExit(VehicleType.HERO_A)) {
            winner = Player.HUMAN;
            log.info("Game over: HUMAN won with HERO_A at exit.");
            return true;
        }
        if (player == Player.MACHINE && board.isHeroAtExit(VehicleType.HERO_B)) {
            winner = Player.MACHINE;
            log.info("Game over: MACHINE won with HERO_B at exit.");
            return true;
        }

        currentTurn = (currentTurn == Player.HUMAN) ? Player.MACHINE : Player.HUMAN;
        return true;
    }
}