package hu.rushhour.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Represents the two-player Rush Hour rectangular grid, placed vehicles, and exit coordinates.
 */
public class Board {
    private final int rows;
    private final int cols;
    private final int exitRowA;
    private final int exitColA;
    private final int exitRowB;
    private final int exitColB;
    private final Map<String, Vehicle> vehicles = new LinkedHashMap<>();

    /**
     * Creates a new board with the specified dimensions and hero exit coordinates.
     *
     * @param rows     number of rows on the grid
     * @param cols     number of columns on the grid
     * @param exitRowA 0-based exit row for Hero Car A
     * @param exitColA 0-based exit column for Hero Car A
     * @param exitRowB 0-based exit row for Hero Car B
     * @param exitColB 0-based exit column for Hero Car B
     */
    public Board(int rows, int cols, int exitRowA, int exitColA, int exitRowB, int exitColB) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("Board dimensions must be positive");
        }
        this.rows = rows;
        this.cols = cols;
        this.exitRowA = exitRowA;
        this.exitColA = exitColA;
        this.exitRowB = exitRowB;
        this.exitColB = exitColB;
    }

    /**
     * Returns the number of rows on this board.
     *
     * @return row count
     */
    public int getRows() {
        return rows;
    }

    /**
     * Returns the number of columns on this board.
     *
     * @return column count
     */
    public int getCols() {
        return cols;
    }

    /**
     * Returns the 0-based exit row index for Hero Car A.
     *
     * @return exit row for A
     */
    public int getExitRowA() {
        return exitRowA;
    }

    /**
     * Returns the 0-based exit column index for Hero Car A.
     *
     * @return exit column for A
     */
    public int getExitColA() {
        return exitColA;
    }

    /**
     * Returns the 0-based exit row index for Hero Car B.
     *
     * @return exit row for B
     */
    public int getExitRowB() {
        return exitRowB;
    }

    /**
     * Returns the 0-based exit column index for Hero Car B.
     *
     * @return exit column for B
     */
    public int getExitColB() {
        return exitColB;
    }

    /**
     * Checks whether a cell lies inside the grid boundaries.
     *
     * @param r 0-based row index
     * @param c 0-based column index
     * @return {@code true} if (r, c) is within bounds
     */
    public boolean isWithinBounds(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }

    /**
     * Validates and adds a vehicle to the board.
     *
     * @param vehicle vehicle to add
     */
    public void addVehicle(Vehicle vehicle) {
        if (vehicles.containsKey(vehicle.getId())) {
            throw new IllegalArgumentException("Duplicate vehicle id: " + vehicle.getId());
        }
        validatePlacement(vehicle, vehicle.getRow(), vehicle.getCol(), null);
        vehicles.put(vehicle.getId(), vehicle);
    }

    /**
     * Removes a vehicle from the board by its identifier.
     *
     * @param vehicleId identifier of the vehicle to remove
     */
    public void removeVehicle(String vehicleId) {
        vehicles.remove(vehicleId);
    }

    /**
     * Finds a vehicle on the board by its identifier.
     *
     * @param vehicleId vehicle identifier
     * @return an {@link Optional} containing the vehicle if present
     */
    public Optional<Vehicle> findVehicle(String vehicleId) {
        return Optional.ofNullable(vehicles.get(vehicleId));
    }

    /**
     * Returns an unmodifiable snapshot list of all vehicles currently on the board.
     *
     * @return list of vehicles
     */
    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(new ArrayList<>(vehicles.values()));
    }

    /**
     * Returns the first vehicle matching the requested hero type.
     *
     * @param type hero vehicle type to look up
     * @return an {@link Optional} containing the hero vehicle if present
     */
    public Optional<Vehicle> getHeroCar(VehicleType type) {
        return vehicles.values().stream().filter(v -> v.getType() == type).findFirst();
    }

    /**
     * Verifies that placing a vehicle at the target anchor cell stays in bounds and does not overlap other vehicles.
     *
     * @param candidate candidate vehicle
     * @param targetRow target 0-based row index
     * @param targetCol target 0-based column index
     * @param ignoreId  optional vehicle id to ignore during collision checks
     */
    public void validatePlacement(Vehicle candidate, int targetRow, int targetCol, String ignoreId) {
        if (candidate.getOrientation() == Orientation.HORIZONTAL) {
            if (targetRow < 0 || targetRow >= rows || targetCol < 0 || targetCol + candidate.getLength() > cols) {
                throw new IllegalArgumentException("Vehicle out of bounds");
            }
            for (int c = targetCol; c < targetCol + candidate.getLength(); c++) {
                Vehicle occupant = occupantAt(targetRow, c, ignoreId);
                if (occupant != null) {
                    throw new IllegalArgumentException("Cell occupied by " + occupant.getId());
                }
            }
        } else {
            if (targetCol < 0 || targetCol >= cols || targetRow < 0 || targetRow + candidate.getLength() > rows) {
                throw new IllegalArgumentException("Vehicle out of bounds");
            }
            for (int r = targetRow; r < targetRow + candidate.getLength(); r++) {
                Vehicle occupant = occupantAt(r, targetCol, ignoreId);
                if (occupant != null) {
                    throw new IllegalArgumentException("Cell occupied by " + occupant.getId());
                }
            }
        }
    }

    /**
     * Returns the vehicle occupying cell (r, c), or {@code null} if the cell is free.
     *
     * @param r        0-based row index
     * @param c        0-based column index
     * @param ignoreId optional vehicle id to skip
     * @return occupying vehicle or {@code null}
     */
    public Vehicle occupantAt(int r, int c, String ignoreId) {
        for (Vehicle v : vehicles.values()) {
            if (ignoreId != null && ignoreId.equals(v.getId())) {
                continue;
            }
            if (v.occupies(r, c)) {
                return v;
            }
        }
        return null;
    }

    /**
     * Checks whether the specified hero car has reached its designated exit position.
     *
     * @param heroType hero vehicle type (HERO_A or HERO_B)
     * @return {@code true} if the hero car is at its exit
     */
    public boolean isHeroAtExit(VehicleType heroType) {
        Optional<Vehicle> heroOpt = getHeroCar(heroType);
        if (heroOpt.isEmpty()) {
            return false;
        }
        Vehicle hero = heroOpt.get();
        if (heroType == VehicleType.HERO_A) {
            return hero.getOrientation() == Orientation.HORIZONTAL
                    && hero.getRow() == exitRowA
                    && hero.getCol() + hero.getLength() - 1 == exitColA;
        }
        return hero.getOrientation() == Orientation.HORIZONTAL
                && hero.getRow() == exitRowB
                && hero.getCol() == exitColB;
    }

    /**
     * Creates a deep copy of this board and all its vehicles.
     *
     * @return cloned board instance
     */
    public Board copy() {
        Board copy = new Board(rows, cols, exitRowA, exitColA, exitRowB, exitColB);
        for (Vehicle v : vehicles.values()) {
            copy.vehicles.put(v.getId(), v.copy());
        }
        return copy;
    }

    /**
     * Renders the board as a human-readable ASCII grid with row/column headers and exit markers.
     *
     * @return formatted grid string
     */
    public String toGridString() {
        String[][] grid = new String[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = ".";
            }
        }
        for (Vehicle v : vehicles.values()) {
            String symbol = toDisplaySymbol(v);
            for (int i = 0; i < v.getLength(); i++) {
                int r = v.getOrientation() == Orientation.HORIZONTAL ? v.getRow() : v.getRow() + i;
                int c = v.getOrientation() == Orientation.HORIZONTAL ? v.getCol() + i : v.getCol();
                grid[r][c] = symbol;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("      ");
        for (int c = 0; c < cols; c++) {
            sb.append((char) ('a' + c)).append(" ");
        }
        sb.append("\n");

        sb.append("    +");
        for (int c = 0; c < cols; c++) {
            sb.append("--");
        }
        sb.append("-+\n");

        for (int r = 0; r < rows; r++) {
            char leftMarker = (r == exitRowB) ? '<' : ' ';
            sb.append(String.format("%d %c | ", r + 1, leftMarker));
            for (int c = 0; c < cols; c++) {
                sb.append(grid[r][c]).append(" ");
            }
            char rightMarker = (r == exitRowA) ? '>' : ' ';
            sb.append(String.format("| %c", rightMarker));
            if (r == exitRowA) {
                sb.append(String.format(" <-- Exit A (%c%d)", (char) ('a' + exitColA), exitRowA + 1));
            }
            if (r == exitRowB) {
                sb.append(String.format(" <-- Exit B (%c%d)", (char) ('a' + exitColB), exitRowB + 1));
            }
            sb.append("\n");
        }

        sb.append("    +");
        for (int c = 0; c < cols; c++) {
            sb.append("--");
        }
        sb.append("-+\n");
        sb.append("Legend: A = Human Hero Car | B = Machine Hero Car | C-G, O-P = Obstacle\n");
        return sb.toString();
    }

    /**
     * Resolves the display character for a vehicle on the ASCII grid.
     *
     * @param v vehicle to display
     * @return single display symbol
     */
    private String toDisplaySymbol(Vehicle v) {
        if (v.getType() == VehicleType.HERO_A) {
            return "A";
        }
        if (v.getType() == VehicleType.HERO_B) {
            return "B";
        }
        String id = v.getId();
        if (id != null && !id.isEmpty()) {
            return id.substring(0, 1).toUpperCase();
        }
        return "X";
    }
}