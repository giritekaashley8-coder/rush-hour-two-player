package hu.rushhour.engine;

import hu.rushhour.ai.RandomMoveStrategy;
import hu.rushhour.db.BoardRepository;
import hu.rushhour.io.BoardFactory;
import hu.rushhour.model.Board;
import hu.rushhour.model.Move;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.Player;
import hu.rushhour.model.Vehicle;
import hu.rushhour.model.VehicleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JUnit 5 tests for two-player Rush Hour game logic, board editing, AI moves, and SQLite persistence.
 */
class GameEngineTest {

    /**
     * Verifies that the human player starts first and can slide any vehicle along its axis.
     */
    @Test
    void humanAlwaysStartsFirstAndCanSlideAnyVehicleAlongFixedAxis() {
        Board board = new Board(6, 12, 1, 11, 4, 0);
        board.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 0));
        board.addVehicle(new Vehicle("HB", VehicleType.HERO_B, Orientation.HORIZONTAL, 2, 4, 5));
        board.addVehicle(new Vehicle("V1", VehicleType.OBSTACLE, Orientation.VERTICAL, 2, 2, 2));

        GameEngine engine = new GameEngine(board);
        assertEquals(Player.HUMAN, engine.getCurrentTurn());

        assertFalse(engine.applyMove(Player.MACHINE, new Move("HB", 0, -1)));
        assertTrue(engine.applyMove(Player.HUMAN, new Move("HB", 0, -2)));
        assertEquals(Player.MACHINE, engine.getCurrentTurn());
        assertEquals(3, board.findVehicle("HB").orElseThrow().getCol());
    }

    /**
     * Verifies long slides when clear and rejection when blocked, rotated, or out of bounds.
     */
    @Test
    void longSlideSucceedsWhenClearAndFailsWhenBlockedOrOutOfBounds() {
        Board board = new Board(6, 12, 1, 11, 4, 0);
        board.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 1));
        board.addVehicle(new Vehicle("BL", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 2, 1, 6));
        board.addVehicle(new Vehicle("V1", VehicleType.OBSTACLE, Orientation.VERTICAL, 2, 2, 4));

        GameEngine engine = new GameEngine(board);
        assertTrue(engine.applyMove(Player.HUMAN, new Move("HA", 0, 3)));
        assertEquals(4, board.findVehicle("HA").orElseThrow().getCol());

        assertFalse(engine.applyMove(Player.MACHINE, new Move("HA", 0, 1)));
        assertFalse(engine.applyMove(Player.MACHINE, new Move("HA", 1, 0)));
        assertFalse(engine.applyMove(Player.MACHINE, new Move("V1", 0, 1)));
        assertFalse(engine.applyMove(Player.MACHINE, new Move("V1", 4, 0)));
    }

    /**
     * Verifies separate exit conditions for Hero A and Hero B and locks moves after game over.
     */
    @Test
    void independentExitConditionsDeclareWinnerAndLockFurtherMoves() {
        Board boardA = new Board(6, 12, 1, 11, 4, 0);
        boardA.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 8));
        GameEngine engineA = new GameEngine(boardA);

        assertTrue(engineA.applyMove(Player.HUMAN, new Move("HA", 0, 2)));
        assertTrue(engineA.isGameOver());
        assertEquals(Optional.of(Player.HUMAN), engineA.getWinner());
        assertFalse(engineA.applyMove(Player.MACHINE, new Move("HA", 0, -1)));

        Board boardB = new Board(6, 12, 1, 11, 4, 0);
        boardB.addVehicle(new Vehicle("HB", VehicleType.HERO_B, Orientation.HORIZONTAL, 2, 4, 3));
        GameEngine engineB = new GameEngine(boardB);
        assertTrue(engineB.applyMove(Player.HUMAN, new Move("HB", 0, 1)));
        assertTrue(engineB.applyMove(Player.MACHINE, new Move("HB", 0, -4)));
        assertTrue(engineB.isGameOver());
        assertEquals(Optional.of(Player.MACHINE), engineB.getWinner());
    }

    /**
     * Verifies that overlapping and out-of-bounds vehicles are rejected by the board.
     */
    @Test
    void boardRejectsOverlappingAndOutOfBoundsVehicles() {
        Board board = new Board(6, 12, 1, 11, 4, 0);
        board.addVehicle(new Vehicle("V1", VehicleType.OBSTACLE, Orientation.VERTICAL, 3, 1, 3));

        assertThrows(IllegalArgumentException.class,
                () -> board.addVehicle(new Vehicle("H1", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 2, 2, 2)));
        assertThrows(IllegalArgumentException.class,
                () -> board.addVehicle(new Vehicle("H2", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 3, 0, 10)));
    }

    /**
     * Verifies duplicate vehicle IDs are rejected and removing a vehicle frees occupied cells.
     */
    @Test
    void boardRejectsDuplicateIdsAndFreesCellsOnRemoval() {
        Board board = new Board(6, 12, 1, 11, 4, 0);
        board.addVehicle(new Vehicle("V1", VehicleType.OBSTACLE, Orientation.VERTICAL, 2, 1, 3));

        assertThrows(IllegalArgumentException.class,
                () -> board.addVehicle(new Vehicle("V1", VehicleType.OBSTACLE, Orientation.VERTICAL, 2, 3, 5)));

        board.removeVehicle("V1");
        assertTrue(board.findVehicle("V1").isEmpty());
        board.addVehicle(new Vehicle("H1", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 2, 1, 3));
        assertTrue(board.findVehicle("H1").isPresent());
    }

    /**
     * Verifies invalid move deltas, blank vehicle IDs, and invalid vehicle lengths are rejected.
     */
    @Test
    void moveAndVehicleRejectInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new Move("HA", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Move("HA", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Move(" ", 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Vehicle("V1", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 1, 0, 0));
    }

    /**
     * Verifies that the random strategy picks a move from all valid moves and returns empty when blocked.
     */
    @Test
    void randomMoveStrategySelectsFromAllValidMovesAndHandlesDeadlock() {
        Board board = new Board(4, 6, 0, 5, 3, 0);
        board.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 1));
        GameEngine engine = new GameEngine(board);

        List<Move> validMoves = engine.generateValidMoves();
        assertFalse(validMoves.isEmpty());

        RandomMoveStrategy strategy = new RandomMoveStrategy(new Random(123L));
        Optional<Move> chosen = strategy.chooseMove(engine);
        assertTrue(chosen.isPresent());
        assertTrue(validMoves.contains(chosen.get()));

        Board boxedBoard = new Board(2, 2, 0, 1, 1, 0);
        boxedBoard.addVehicle(new Vehicle("H1", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 2, 0, 0));
        boxedBoard.addVehicle(new Vehicle("H2", VehicleType.OBSTACLE, Orientation.HORIZONTAL, 2, 1, 0));
        GameEngine boxedEngine = new GameEngine(boxedBoard);
        assertTrue(boxedEngine.generateValidMoves().isEmpty());
        assertTrue(strategy.chooseMove(boxedEngine).isEmpty());
    }

    /**
     * Verifies level file fallback when missing.
     *
     * @throws Exception if loading the level file fails unexpectedly
     */
    @Test
    void factoryFallsBackToDefaultWhenFileIsMissing() throws Exception {
        BoardFactory factory = new BoardFactory();
        Board defaultBoard = factory.loadFromFile(Path.of("non_existent_level_file.json"));
        assertEquals(6, defaultBoard.getRows());
        assertEquals(12, defaultBoard.getCols());
    }

    /**
     * Verifies saving, overwriting, listing, and loading boards in SQLite.
     *
     * @param tempDir temporary directory created by JUnit for the SQLite database
     */
    @Test
    void sqlRepositorySavesOverwritesAndLoadsBoards(@TempDir Path tempDir) {
        Path dbFile = tempDir.resolve("test_boards.db");
        BoardRepository repository = new BoardRepository("jdbc:sqlite:" + dbFile.toAbsolutePath());

        Board first = new Board(6, 12, 1, 11, 4, 0);
        first.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 4));
        repository.saveBoard("edited_stage", first);

        Board overwritten = new Board(6, 12, 1, 11, 4, 0);
        overwritten.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 7));
        repository.saveBoard("edited_stage", overwritten);

        assertEquals(1, repository.listBoardNames().size());
        assertTrue(repository.listBoardNames().contains("edited_stage"));
        assertTrue(repository.loadBoard("missing_stage").isEmpty());

        Optional<Board> reloaded = repository.loadBoard("edited_stage");
        assertTrue(reloaded.isPresent());
        assertEquals(7, reloaded.get().findVehicle("HA").orElseThrow().getCol());
        assertTrue(Files.exists(dbFile));
    }
}