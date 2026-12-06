package hu.rushhour.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Board {
    private final int rows;
    private final int cols;
    private final int exitRowA;
    private final int exitColA;
    private final int exitRowB;
    private final int exitColB;
    private final Map<String, Vehicle> vehicles = new LinkedHashMap<>();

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

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int getExitRowA() {
        return exitRowA;
    }

    public int getExitColA() {
        return exitColA;
    }

    public int getExitRowB() {
        return exitRowB;
    }

    public int getExitColB() {
        return exitColB;
    }

    public boolean isWithinBounds(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }

    public void addVehicle(Vehicle vehicle) {
        if (vehicles.containsKey(vehicle.getId())) {
            throw new IllegalArgumentException("Duplicate vehicle id: " + vehicle.getId());
        }
        validatePlacement(vehicle, vehicle.getRow(), vehicle.getCol(), null);
        vehicles.put(vehicle.getId(), vehicle);
    }

    public void removeVehicle(String vehicleId) {
        vehicles.remove(vehicleId);
    }

    public Optional<Vehicle> findVehicle(String vehicleId) {
        return Optional.ofNullable(vehicles.get(vehicleId));
    }

    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(new ArrayList<>(vehicles.values()));
    }

    public Optional<Vehicle> getHeroCar(VehicleType type) {
        return vehicles.values().stream().filter(v -> v.getType() == type).findFirst();
    }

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

    public Board copy() {
        Board copy = new Board(rows, cols, exitRowA, exitColA, exitRowB, exitColB);
        for (Vehicle v : vehicles.values()) {
            copy.vehicles.put(v.getId(), v.copy());
        }
        return copy;
    }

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