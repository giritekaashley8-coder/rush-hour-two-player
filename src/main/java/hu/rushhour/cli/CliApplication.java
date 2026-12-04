package hu.rushhour.cli;

import hu.rushhour.ai.MoveStrategy;
import hu.rushhour.ai.RandomMoveStrategy;
import hu.rushhour.db.BoardRepository;
import hu.rushhour.engine.GameEngine;
import hu.rushhour.io.BoardFactory;
import hu.rushhour.model.Board;
import hu.rushhour.model.Move;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.Player;
import hu.rushhour.model.Vehicle;
import hu.rushhour.model.VehicleType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.Optional;
import java.util.Scanner;

/**
 * Command-line interface providing a two-player Rush Hour board editor,
 * SQLite board loader/saver, and human-vs-machine gameplay loop.
 */
public class CliApplication {
    private static final Logger log = LoggerFactory.getLogger(CliApplication.class);

    /**
     * Entry point of the command-line Rush Hour application.
     *
     * @param args optional path to an initial level file (.txt, .json, or .xml)
     * @throws Exception if loading the initial level file fails
     */
    public static void main(String[] args) throws Exception {
        BoardFactory factory = new BoardFactory();
        Board board = args.length > 0 ? factory.loadFromFile(Path.of(args[0])) : factory.createDefaultBoard();
        BoardRepository repository = new BoardRepository("jdbc:sqlite:rush_hour.db");
        MoveStrategy machineStrategy = new RandomMoveStrategy();

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.println("\n=== TWO-PLAYER RUSH HOUR ===");
                System.out.println("1. Edit Board");
                System.out.println("2. Play vs Machine");
                System.out.println("3. Load Saved Board from SQL");
                System.out.println("4. Exit");
                System.out.print("> ");
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> board = editBoard(scanner, board, repository);
                    case "2" -> playGame(scanner, board.copy(), machineStrategy);
                    case "3" -> board = loadFromDb(scanner, repository, board);
                    case "4" -> {
                        log.info("Exiting application.");
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            }
        }
    }

    /**
     * Runs the interactive command-line board editor allowing vehicle addition,
     * removal, and persistence to the SQL database.
     *
     * @param scanner    console input reader
     * @param board      current board to edit
     * @param repository SQL repository for saving boards
     * @return updated board instance
     */
    private static Board editBoard(Scanner scanner, Board board, BoardRepository repository) {
        Board editable = board.copy();
        while (true) {
            System.out.println("\n--- BOARD EDITOR ---");
            System.out.println(editable.toGridString());
            System.out.println("Commands: add <id> <HERO_A|HERO_B|OBSTACLE> <H|V> <len> <colLetter> <rowNum> | remove <id> | save <name> | back");
            System.out.print("edit> ");
            String line = scanner.nextLine().trim();
            if (line.equalsIgnoreCase("back")) {
                return editable;
            }
            String[] tokens = line.split("\\s+");
            try {
                if (tokens[0].equalsIgnoreCase("add") && tokens.length == 7) {
                    String id = tokens[1];
                    VehicleType type = VehicleType.valueOf(tokens[2].toUpperCase());
                    Orientation ori = tokens[3].equalsIgnoreCase("H") ? Orientation.HORIZONTAL : Orientation.VERTICAL;
                    int len = Integer.parseInt(tokens[4]);
                    int col = Character.toLowerCase(tokens[5].charAt(0)) - 'a';
                    int row = Integer.parseInt(tokens[6]) - 1;
                    editable.addVehicle(new Vehicle(id, type, ori, len, row, col));
                    System.out.println("Added " + id);
                } else if (tokens[0].equalsIgnoreCase("remove") && tokens.length == 2) {
                    editable.removeVehicle(tokens[1]);
                    System.out.println("Removed " + tokens[1]);
                } else if (tokens[0].equalsIgnoreCase("save") && tokens.length == 2) {
                    repository.saveBoard(tokens[1], editable);
                    System.out.println("Saved board '" + tokens[1] + "' to SQL database.");
                } else {
                    System.out.println("Unrecognized editor command.");
                }
            } catch (RuntimeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    /**
     * Prompts the user to select and load a saved board from the SQL database.
     *
     * @param scanner    console input reader
     * @param repository SQL repository
     * @param current    fallback board if loading fails or is not found
     * @return loaded board or current board
     */
    private static Board loadFromDb(Scanner scanner, BoardRepository repository, Board current) {
        System.out.println("Saved boards: " + repository.listBoardNames());
        System.out.print("Enter board name: ");
        String name = scanner.nextLine().trim();
        Optional<Board> loaded = repository.loadBoard(name);
        if (loaded.isPresent()) {
            System.out.println("Loaded '" + name + "'.");
            return loaded.get();
        }
        System.out.println("Board not found.");
        return current;
    }

    /**
     * Runs a full two-player game loop between the human player (first move) and
     * the machine opponent until a winner is determined or the user quits.
     *
     * @param scanner         console input reader
     * @param board           board copy used for the match
     * @param machineStrategy strategy used to select the machine's move
     */
    private static void playGame(Scanner scanner, Board board, MoveStrategy machineStrategy) {
        GameEngine engine = new GameEngine(board);
        while (!engine.isGameOver()) {
            System.out.println("\n" + engine.getBoard().toGridString());
            if (engine.getCurrentTurn() == Player.HUMAN) {
                System.out.println("Human turn. Enter move: <vehicleId> <deltaCol> <deltaRow> (or 'quit')");
                System.out.print("move> ");
                String input = scanner.nextLine().trim();
                if (input.equalsIgnoreCase("quit")) {
                    return;
                }
                String[] parts = input.split("\\s+");
                if (parts.length != 3) {
                    System.out.println("Format: <vehicleId> <deltaCol> <deltaRow>");
                    continue;
                }
                try {
                    int dCol = Integer.parseInt(parts[1]);
                    int dRow = Integer.parseInt(parts[2]);
                    Move move = new Move(parts[0], dRow, dCol);
                    if (!engine.applyMove(Player.HUMAN, move)) {
                        System.out.println("Illegal move.");
                    }
                } catch (IllegalArgumentException e) {
                    System.out.println("Invalid move: " + e.getMessage());
                }
            } else {
                Optional<Move> aiMove = machineStrategy.chooseMove(engine);
                if (aiMove.isEmpty()) {
                    System.out.println("Machine has no valid moves.");
                    return;
                }
                Move chosen = aiMove.get();
                engine.applyMove(Player.MACHINE, chosen);
                System.out.println("Machine moved " + chosen.vehicleId() + " (dCol=" + chosen.deltaCol() + ", dRow=" + chosen.deltaRow() + ")");
            }
        }
        System.out.println("\nWinner: " + engine.getWinner().orElseThrow());
        System.out.println(engine.getBoard().toGridString());
    }
}