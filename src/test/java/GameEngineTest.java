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
 * Tests JUnit 5 pour la logique du jeu Rush Hour 2 joueurs, l'editeur, l'IA et la base SQL.
 */
class GameEngineTest {

    /**
     * Verifie que l'humain joue en premier et peut deplacer n'importe quel vehicule sur son axe.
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
     * Verifie les glissades longues et le blocage en cas d'obstacle, rotation ou sortie de grille.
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
     * Verifie les conditions de victoire separees pour Hero A (Humain) et Hero B (Machine).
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
     * Verifie qu'on ne peut pas ajouter un vehicule qui chevauche un autre ou sort du plateau.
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
     * Verifie que la strategie aleatoire choisit bien un coup parmi les coups valides.
     */
    @Test
    void randomMoveStrategySelectsFromAllValidMoves() {
        Board board = new Board(4, 6, 0, 5, 3, 0);
        board.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 1));
        GameEngine engine = new GameEngine(board);

        List<Move> validMoves = engine.generateValidMoves();
        assertFalse(validMoves.isEmpty());

        RandomMoveStrategy strategy = new RandomMoveStrategy(new Random(123L));
        Optional<Move> chosen = strategy.chooseMove(engine);
        assertTrue(chosen.isPresent());
        assertTrue(validMoves.contains(chosen.get()));
    }

    /**
     * Verifie le plateau par defaut quand le fichier est absent et la sauvegarde/chargement SQLite.
     *
     * @param tempDir dossier temporaire cree par JUnit pour la base de test
     * @throws Exception en cas d'erreur d'entree/sortie
     */
    @Test
    void factoryFallbackAndSqlRepositorySaveAndLoadWork(@TempDir Path tempDir) throws Exception {
        BoardFactory factory = new BoardFactory();
        Board defaultBoard = factory.loadFromFile(Path.of("non_existent_level_file.json"));
        assertEquals(6, defaultBoard.getRows());
        assertEquals(12, defaultBoard.getCols());

        Path dbFile = tempDir.resolve("test_boards.db");
        BoardRepository repository = new BoardRepository("jdbc:sqlite:" + dbFile.toAbsolutePath());
        Board edited = new Board(6, 12, 1, 11, 4, 0);
        edited.addVehicle(new Vehicle("HA", VehicleType.HERO_A, Orientation.HORIZONTAL, 2, 1, 4));
        repository.saveBoard("edited_stage", edited);

        assertTrue(repository.listBoardNames().contains("edited_stage"));
        Optional<Board> reloaded = repository.loadBoard("edited_stage");
        assertTrue(reloaded.isPresent());
        assertEquals(4, reloaded.get().findVehicle("HA").orElseThrow().getCol());
        assertTrue(Files.exists(dbFile));
    }
}