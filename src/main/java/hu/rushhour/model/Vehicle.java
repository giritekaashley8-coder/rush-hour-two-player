package hu.rushhour.model;

import java.util.Objects;

/**
 * Represents a sliding block (hero car or obstacle) with a fixed orientation and length.
 */
public class Vehicle {
    private final String id;
    private final VehicleType type;
    private final Orientation orientation;
    private final int length;
    private int row;
    private int col;

    /**
     * Constructs a new vehicle at the given top-left/anchor grid coordinate.
     *
     * @param id          unique vehicle identifier
     * @param type        role of the vehicle (hero or obstacle)
     * @param orientation fixed movement axis (horizontal or vertical)
     * @param length      length in cells (must be at least 2)
     * @param row         initial 0-based row index
     * @param col         initial 0-based column index
     */
    public Vehicle(String id, VehicleType type, Orientation orientation, int length, int row, int col) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Vehicle id must not be blank");
        }
        if (type == null || orientation == null) {
            throw new IllegalArgumentException("Type and orientation must not be null");
        }
        if (length < 2) {
            throw new IllegalArgumentException("Vehicle length must be at least 2");
        }
        this.id = id.trim();
        this.type = type;
        this.orientation = orientation;
        this.length = length;
        this.row = row;
        this.col = col;
    }

    /**
     * Returns the unique identifier of this vehicle.
     *
     * @return vehicle identifier
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the role type of this vehicle.
     *
     * @return vehicle type
     */
    public VehicleType getType() {
        return type;
    }

    /**
     * Returns the fixed movement orientation of this vehicle.
     *
     * @return vehicle orientation
     */
    public Orientation getOrientation() {
        return orientation;
    }

    /**
     * Returns the length of this vehicle in grid cells.
     *
     * @return vehicle length
     */
    public int getLength() {
        return length;
    }

    /**
     * Returns the current 0-based row index of this vehicle.
     *
     * @return current row
     */
    public int getRow() {
        return row;
    }

    /**
     * Returns the current 0-based column index of this vehicle.
     *
     * @return current column
     */
    public int getCol() {
        return col;
    }

    /**
     * Updates the current 0-based position of this vehicle.
     *
     * @param row new row index
     * @param col new column index
     */
    public void setPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /**
     * Checks whether this vehicle occupies the specified cell on the board.
     *
     * @param r 0-based row index
     * @param c 0-based column index
     * @return {@code true} if cell (r, c) is covered by this vehicle
     */
    public boolean occupies(int r, int c) {
        if (orientation == Orientation.HORIZONTAL) {
            return r == row && c >= col && c < col + length;
        }
        return c == col && r >= row && r < row + length;
    }

    /**
     * Creates an independent deep copy of this vehicle.
     *
     * @return copied vehicle
     */
    public Vehicle copy() {
        return new Vehicle(id, type, orientation, length, row, col);
    }

    /**
     * Compares this vehicle with another object for structural equality.
     *
     * @param o object to compare against
     * @return {@code true} if all fields match
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle vehicle)) return false;
        return length == vehicle.length
                && row == vehicle.row
                && col == vehicle.col
                && id.equals(vehicle.id)
                && type == vehicle.type
                && orientation == vehicle.orientation;
    }

    /**
     * Computes the hash code based on all vehicle attributes.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, type, orientation, length, row, col);
    }
}