package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.AlienColor;
import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AlienCabinTest {
    @Test
    void constructorAndGetters_BrownAlien() {
        AlienCabin alienCabin = new AlienCabin(1, 2, Orientation.UP, Connector.SINGLE, Connector.DOUBLE, Connector.NONE,
            Connector.UNIVERSAL, AlienColor.BROWN, "alien_brown.png");
        assertEquals(1, alienCabin.getX());
        assertEquals(2, alienCabin.getY());
        assertEquals(Orientation.UP, alienCabin.getOrientation());
        assertEquals(Connector.SINGLE, alienCabin.getTopConnector());
        assertEquals(Connector.DOUBLE, alienCabin.getRightConnector());
        assertEquals(Connector.NONE, alienCabin.getBottomConnector());
        assertEquals(Connector.UNIVERSAL, alienCabin.getLeftConnector());
        assertEquals(AlienColor.BROWN, alienCabin.getProvidesSupportForColor());
        assertEquals("alien_brown.png", alienCabin.getImage());
        assertEquals(TileType.ALIENCABIN, alienCabin.getType());
    }

    @Test
    void constructorAndGetters_PurpleAlien() {
        AlienCabin alienCabin = new AlienCabin(3, 4, Orientation.LEFT, Connector.UNIVERSAL, Connector.NONE,
            Connector.SINGLE, Connector.DOUBLE, AlienColor.PURPLE, "alien_purple.png");
        alienCabin.rotateClockwise();
        assertEquals(Orientation.UP, alienCabin.getOrientation());
        assertEquals(Connector.UNIVERSAL, alienCabin.getTopConnector());
        assertEquals(Connector.NONE, alienCabin.getRightConnector());
        assertEquals(Connector.SINGLE, alienCabin.getBottomConnector());
        assertEquals(Connector.DOUBLE, alienCabin.getLeftConnector());
        assertEquals(AlienColor.PURPLE, alienCabin.getProvidesSupportForColor());
        assertEquals("alien_purple.png", alienCabin.getImage());
        assertEquals(TileType.ALIENCABIN, alienCabin.getType());
    }
}