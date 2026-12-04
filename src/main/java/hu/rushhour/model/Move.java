package hu.rushhour.model;

/**
 * Represents a sliding displacement of a single vehicle along one axis.
 *
 * @param vehicleId identifier of the vehicle to move
 * @param deltaRow  row displacement (negative = up, positive = down)
 * @param deltaCol  column displacement (negative = left, positive = right)
 */
public record Move(String vehicleId, int deltaRow, int deltaCol) {
    /**
     * Validates that the move targets a vehicle and displaces it along a single axis.
     */
    public Move {
        if (vehicleId == null || vehicleId.isBlank()) {
            throw new IllegalArgumentException("vehicleId must not be blank");
        }
        if (deltaRow == 0 && deltaCol == 0) {
            throw new IllegalArgumentException("Move must displace the vehicle by at least one cell");
        }
        if (deltaRow != 0 && deltaCol != 0) {
            throw new IllegalArgumentException("Move cannot change both row and column");
        }
    }
}