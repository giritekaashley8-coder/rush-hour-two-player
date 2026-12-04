package hu.rushhour.model;

/**
 * Identifies the role of a vehicle in two-player Rush Hour.
 */
public enum VehicleType {
    /** Target vehicle controlled by the Human player. */
    HERO_A,
    /** Target vehicle controlled by the Machine player. */
    HERO_B,
    /** Neutral blocking vehicle. */
    OBSTACLE
}