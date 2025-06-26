package it.polimi.galaxy_trucker.model.ship;

import it.polimi.galaxy_trucker.model.enums.Connector;
import it.polimi.galaxy_trucker.model.enums.Orientation;
import it.polimi.galaxy_trucker.model.enums.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LinkTileTest {
    @Test
    void testLinkTileProperties() {
        LinkTile link = new LinkTile(1, 1, Orientation.UP, Connector.SINGLE, Connector.UNIVERSAL, Connector.DOUBLE,
            Connector.NONE, "link.png");
        assertEquals(1, link.getX());
        assertEquals(1, link.getY());
        assertEquals(Orientation.UP, link.getOrientation());
        assertEquals(Connector.SINGLE, link.getTopConnector());
        assertEquals(Connector.UNIVERSAL, link.getRightConnector());
        assertEquals(Connector.DOUBLE, link.getBottomConnector());
        assertEquals(Connector.NONE, link.getLeftConnector());
        assertEquals(TileType.LINKTILE, link.getType());
    }
}