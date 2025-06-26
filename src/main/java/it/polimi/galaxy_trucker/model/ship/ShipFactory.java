package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.BoardLevel;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;

/**
 * The ShipFactory class serves as a factory for creating Ship instances.
 * It provides a method to create a starter ship tailored to a specific board level
 * and player color.
 */
public class ShipFactory {
    public static Ship createStarterShip(BoardLevel level, PlayerColor color) {
        Ship ship = new Ship();
        ship.generateStarterShip(level, color);
        return ship;
    }
}