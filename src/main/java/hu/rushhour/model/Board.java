package hu.rushhour.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Represents an N-by-M rectangular Rush Hour board with two hero exit coordinates and vehicles.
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
     * Creates a new board with given dimensions and exit coordinates for Hero A and Hero B.
     *
     * @param rows     number of rows (N, positive)
     * @param cols     number of columns (M, positive)
     * @param exitRowA target exit row for Hero Car A
     * @param exitColA target exit column for Hero Car A
     * @param exitRowB target exit row for Hero Car B
     * @param exitColB target exit column for Hero Car B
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
     * Returns the number of rows on the board.
     *
     * @return row count
     */
    public int getRows() {
        return rows;
    }

    /**
     * Returns the number of columns on the board.
     *
     * @return column count
     */
    public int getCols() {
        return cols;
    }

    /**
     * Returns the exit row for Hero Car A.
     *
     * @return exit row for Hero A
     */
    public int getExitRowA() {
        return exitRowA;
    }

    /**
     * Returns the exit column for Hero Car A.
     *
     * @return exit column for Hero A
     */
    public int getExitColA() {
        return exitColA;
    }

    /**
     * Returns the exit row for Hero Car B.
     *
     * @return exit row for Hero B
     */
    public int getExitRowB() {
        return exitRowB;
    }

    /**
     * Returns the exit column for Hero Car B.
     *
     * @return exit column for Hero B
     */
    public int getExitColB() {
        return exitColB;
    }

    /**
     * Checks whether cell (r, c) lies inside the rectangular grid.
     *
     * @param r 0-based row index
     * @param c 0-based column index
     * @return {@code true} if inside bounds
     */
    public boolean isWithinBounds(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }

    /**
     * Adds a vehicle to the board after validating its bounds and collision-free placement.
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
     * Removes a vehicle by its identifier if present.
     *
     * @param vehicleId identifier of the vehicle to remove
     */
    public void removeVehicle(String vehicleId) {
        vehicles.remove(vehicleId);
    }

    /**
     * Finds a vehicle by identifier.
     *
     * @param vehicleId vehicle identifier
     * @return optional matching vehicle
     */
    public Optional<Vehicle> findVehicle(String vehicleId) {
        return Optional.ofNullable(vehicles.get(vehicleId));
    }

    /**
     * Returns an unmodifiable snapshot list of all vehicles on the board.
     *
     * @return list of vehicles
     */
    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(new ArrayList<>(vehicles.values()));
    }

    /**
     * Finds the first vehicle matching the specified hero type.
     *
     * @param type hero car type
     * @return optional hero vehicle
     */
    public Optional<Vehicle> getHeroCar(VehicleType type) {
        return vehicles.values().stream().filter(v -> v.getType() == type).findFirst();
    }

    /**
     * Validates that placing a candidate vehicle at (targetRow, targetCol) stays in bounds and does not overlap.
     *
     * @param candidate vehicle being checked
     * @param targetRow candidate 0-based row
     * @param targetCol candidate 0-based column
     * @param ignoreId  optional vehicle id to ignore during occupancy checks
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
     * Returns the vehicle occupying cell (r, c), or {@code null} if the cell is empty.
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
     * Checks whether the specified hero vehicle has reached its assigned exit coordinate.
     *
     * @param heroType {@code HERO_A} or {@code HERO_B}
     * @return {@code true} if the hero car is at its winning exit position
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
     * @return copied board
     */
    public Board copy() {
        Board copy = new Board(rows, cols, exitRowA, exitColA, exitRowB, exitColB);
        for (Vehicle v : vehicles.values()) {
            copy.vehicles.put(v.getId(), v.copy());
        }
        return copy;
    }

    /**
     * Renders the board as an ASCII grid with lettered columns (a, b, ...) and numbered rows (1..N).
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
            for (int i = 0; i < v.getLength(); i++) {
                int r = v.getOrientation() == Orientation.HORIZONTAL ? v.getRow() : v.getRow() + i;
                int c = v.getOrientation() == Orientation.HORIZONTAL ? v.getCol() + i : v.getCol();
                grid[r][c] = v.getId();
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("    ");
        for (int c = 0; c < cols; c++) {
            sb.append((char) ('a' + c)).append("  ");
        }
        sb.append("\n");
        for (int r = 0; r < rows; r++) {
            sb.append(String.format("%2d  ", r + 1));
            for (int c = 0; c < cols; c++) {
                sb.append(String.format("%-2s ", grid[r][c]));
            }
            if (r == exitRowA) {
                sb.append("=> EXIT A");
            }
            if (r == exitRowB) {
                sb.append("<= EXIT B");
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}