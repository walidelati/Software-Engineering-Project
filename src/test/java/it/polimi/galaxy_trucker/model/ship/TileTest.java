package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConcreteTile extends Tile {
    public ConcreteTile(int x, int y, Orientation initialOrientation, Connector top, Connector right, Connector bottom,
                        Connector left, String image) {
        super(x, y, initialOrientation, top, right, bottom, left);
        setImage(image);
    }

    @Override
    public TileType getType() {
        return TileType.LINKTILE;
    }
}

public class TileTest {
    private ConcreteTile tile;

    @BeforeEach
    void setUp() {
        tile = new ConcreteTile(1, 1, Orientation.UP, Connector.SINGLE, Connector.DOUBLE, Connector.UNIVERSAL,
            Connector.NONE, "test.png");
    }

    @Test
    void testConstructorAndGetters() {
        assertEquals(1, tile.getX());
        assertEquals(1, tile.getY());
        assertEquals(Orientation.UP, tile.getOrientation());
        assertEquals(Connector.SINGLE, tile.getTopConnector());
        assertEquals(Connector.DOUBLE, tile.getRightConnector());
        assertEquals(Connector.UNIVERSAL, tile.getBottomConnector());
        assertEquals(Connector.NONE, tile.getLeftConnector());
        assertEquals("test.png", tile.getImage());
        assertFalse(tile.isDestroyed());
    }

    @Test
    void testSetOrientationAndRotateClockwise() {
        tile.setOrientation(Orientation.RIGHT);
        assertEquals(Orientation.RIGHT, tile.getOrientation());
        assertEquals(Connector.NONE, tile.getTopConnector());
        assertEquals(Connector.SINGLE, tile.getRightConnector());
        assertEquals(Connector.DOUBLE, tile.getBottomConnector());
        assertEquals(Connector.UNIVERSAL, tile.getLeftConnector());
        tile.rotateClockwise();
        assertEquals(Orientation.DOWN, tile.getOrientation());
        assertEquals(Connector.UNIVERSAL, tile.getTopConnector());
        assertEquals(Connector.NONE, tile.getRightConnector());
        assertEquals(Connector.SINGLE, tile.getBottomConnector());
        assertEquals(Connector.DOUBLE, tile.getLeftConnector());
        tile.setOrientation(Orientation.UP);
        assertEquals(Orientation.UP, tile.getOrientation());
        assertEquals(Connector.SINGLE, tile.getTopConnector());
        assertEquals(Connector.DOUBLE, tile.getRightConnector());
        assertEquals(Connector.UNIVERSAL, tile.getBottomConnector());
        assertEquals(Connector.NONE, tile.getLeftConnector());
    }

    @Test
    void testGetConnectorTowards() {
        ConcreteTile topNeighbor = new ConcreteTile(1, 0, Orientation.UP, Connector.NONE, Connector.NONE,
            Connector.SINGLE, Connector.NONE, "n.png");
        ConcreteTile rightNeighbor = new ConcreteTile(2, 1, Orientation.UP, Connector.NONE, Connector.NONE,
            Connector.NONE, Connector.DOUBLE, "n.png");
        ConcreteTile bottomNeighbor = new ConcreteTile(1, 2, Orientation.UP, Connector.UNIVERSAL, Connector.NONE,
            Connector.NONE, Connector.NONE, "n.png");
        ConcreteTile leftNeighbor = new ConcreteTile(0, 1, Orientation.UP, Connector.NONE, Connector.NONE,
            Connector.NONE, Connector.SINGLE, "n.png");
        ConcreteTile diagonalNeighbor = new ConcreteTile(2, 2, Orientation.UP, Connector.NONE, Connector.NONE,
            Connector.NONE, Connector.NONE, "n.png");
        assertEquals(Connector.SINGLE, tile.getConnectorTowards(topNeighbor));
        assertEquals(Connector.DOUBLE, tile.getConnectorTowards(rightNeighbor));
        assertEquals(Connector.UNIVERSAL, tile.getConnectorTowards(bottomNeighbor));
        assertEquals(Connector.NONE, tile.getConnectorTowards(leftNeighbor));
        assertEquals(Connector.NONE, tile.getConnectorTowards(diagonalNeighbor));
        assertEquals(Connector.NONE, tile.getConnectorTowards(null));
    }

    @Test
    void testGetConnector_OrientationAndDirection() {
        assertEquals(Connector.SINGLE, tile.getConnector(Orientation.UP));
        assertEquals(Connector.DOUBLE, tile.getConnector(Orientation.RIGHT));
        assertEquals(Connector.UNIVERSAL, tile.getConnector(Orientation.DOWN));
        assertEquals(Connector.NONE, tile.getConnector(Orientation.LEFT));
        assertEquals(Connector.SINGLE, tile.getConnector(Direction.TOP));
        assertEquals(Connector.DOUBLE, tile.getConnector(Direction.RIGHT));
        assertEquals(Connector.UNIVERSAL, tile.getConnector(Direction.BOTTOM));
        assertEquals(Connector.NONE, tile.getConnector(Direction.LEFT));
    }

    @Test
    void testSetDestroyed() {
        assertFalse(tile.isDestroyed());
        tile.setDestroyed(true);
        assertTrue(tile.isDestroyed());
    }

    @Test
    void testIsExposed_IsFalseForBaseTile() {
        assertFalse(tile.isExposed());
    }
}