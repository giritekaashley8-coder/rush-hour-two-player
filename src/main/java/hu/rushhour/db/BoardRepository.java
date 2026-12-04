package hu.rushhour.db;

import hu.rushhour.model.Board;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.Vehicle;
import hu.rushhour.model.VehicleType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Relational database repository (SQLite via JDBC) for persisting and loading edited boards.
 */
public class BoardRepository {
    private static final Logger log = LoggerFactory.getLogger(BoardRepository.class);
    private final String jdbcUrl;

    /**
     * Creates a repository bound to the specified JDBC URL and initializes required tables.
     *
     * @param jdbcUrl JDBC connection string (for example {@code jdbc:sqlite:rush_hour.db})
     */
    public BoardRepository(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        initSchema();
    }

    /**
     * Creates the {@code saved_boards} and {@code board_vehicles} tables if they do not exist.
     */
    private void initSchema() {
        String createBoards = """
                CREATE TABLE IF NOT EXISTS saved_boards (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    board_name TEXT UNIQUE NOT NULL,
                    rows INTEGER NOT NULL,
                    cols INTEGER NOT NULL,
                    exit_row_a INTEGER NOT NULL,
                    exit_col_a INTEGER NOT NULL,
                    exit_row_b INTEGER NOT NULL,
                    exit_col_b INTEGER NOT NULL
                )
                """;
        String createVehicles = """
                CREATE TABLE IF NOT EXISTS board_vehicles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    board_id INTEGER NOT NULL,
                    vehicle_id TEXT NOT NULL,
                    vehicle_type TEXT NOT NULL,
                    orientation TEXT NOT NULL,
                    length INTEGER NOT NULL,
                    row_pos INTEGER NOT NULL,
                    col_pos INTEGER NOT NULL,
                    FOREIGN KEY(board_id) REFERENCES saved_boards(id) ON DELETE CASCADE
                )
                """;
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute(createBoards);
            st.execute(createVehicles);
            log.info("SQL schema initialized at {}", jdbcUrl);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize database schema", e);
        }
    }

    /**
     * Saves or replaces a named board configuration and all its vehicles inside a transaction.
     *
     * @param boardName unique name of the saved board
     * @param board     board state to persist
     * @return generated primary key id of the saved board
     */
    public int saveBoard(String boardName, Board board) {
        String deleteExisting = "DELETE FROM saved_boards WHERE board_name = ?";
        String insertBoard = """
                INSERT INTO saved_boards(board_name, rows, cols, exit_row_a, exit_col_a, exit_row_b, exit_col_b)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        String insertVehicle = """
                INSERT INTO board_vehicles(board_id, vehicle_id, vehicle_type, orientation, length, row_pos, col_pos)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            conn.setAutoCommit(false);
            try (PreparedStatement del = conn.prepareStatement(deleteExisting)) {
                del.setString(1, boardName);
                del.executeUpdate();
            }

            int boardId;
            try (PreparedStatement ps = conn.prepareStatement(insertBoard, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, boardName);
                ps.setInt(2, board.getRows());
                ps.setInt(3, board.getCols());
                ps.setInt(4, board.getExitRowA());
                ps.setInt(5, board.getExitColA());
                ps.setInt(6, board.getExitRowB());
                ps.setInt(7, board.getExitColB());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Failed to retrieve generated board id");
                    }
                    boardId = keys.getInt(1);
                }
            }

            try (PreparedStatement vs = conn.prepareStatement(insertVehicle)) {
                for (Vehicle v : board.getVehicles()) {
                    vs.setInt(1, boardId);
                    vs.setString(2, v.getId());
                    vs.setString(3, v.getType().name());
                    vs.setString(4, v.getOrientation().name());
                    vs.setInt(5, v.getLength());
                    vs.setInt(6, v.getRow());
                    vs.setInt(7, v.getCol());
                    vs.addBatch();
                }
                vs.executeBatch();
            }

            conn.commit();
            log.info("Saved board '{}' (id={}) with {} vehicles", boardName, boardId, board.getVehicles().size());
            return boardId;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save board to SQL database", e);
        }
    }

    /**
     * Loads a previously saved board by name from the SQL database.
     *
     * @param boardName name of the board to load
     * @return optional reconstructed board if found
     */
    public Optional<Board> loadBoard(String boardName) {
        String selectBoard = """
                SELECT id, rows, cols, exit_row_a, exit_col_a, exit_row_b, exit_col_b
                FROM saved_boards WHERE board_name = ?
                """;
        String selectVehicles = """
                SELECT vehicle_id, vehicle_type, orientation, length, row_pos, col_pos
                FROM board_vehicles WHERE board_id = ?
                """;

        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement ps = conn.prepareStatement(selectBoard)) {
            ps.setString(1, boardName);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                int boardId = rs.getInt("id");
                Board board = new Board(
                        rs.getInt("rows"),
                        rs.getInt("cols"),
                        rs.getInt("exit_row_a"),
                        rs.getInt("exit_col_a"),
                        rs.getInt("exit_row_b"),
                        rs.getInt("exit_col_b")
                );

                try (PreparedStatement vs = conn.prepareStatement(selectVehicles)) {
                    vs.setInt(1, boardId);
                    try (ResultSet vrs = vs.executeQuery()) {
                        while (vrs.next()) {
                            board.addVehicle(new Vehicle(
                                    vrs.getString("vehicle_id"),
                                    VehicleType.valueOf(vrs.getString("vehicle_type")),
                                    Orientation.valueOf(vrs.getString("orientation")),
                                    vrs.getInt("length"),
                                    vrs.getInt("row_pos"),
                                    vrs.getInt("col_pos")
                            ));
                        }
                    }
                }
                return Optional.of(board);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load board from SQL database", e);
        }
    }

    /**
     * Lists all saved board names stored in the database in alphabetical order.
     *
     * @return list of saved board names
     */
    public List<String> listBoardNames() {
        List<String> names = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT board_name FROM saved_boards ORDER BY board_name")) {
            while (rs.next()) {
                names.add(rs.getString("board_name"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to list boards", e);
        }
        return names;
    }
}