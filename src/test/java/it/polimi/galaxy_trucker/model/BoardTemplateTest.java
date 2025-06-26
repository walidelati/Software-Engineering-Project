package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.enums.BoardLevel;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BoardTemplateTest {
    @Test
    void testTestFlightBoardTemplate() {
        BoardTemplate template = BoardTemplate.TestFlightBoardTemplate();
        assertNotNull(template);
        assertEquals(7, template.getWidth());
        assertEquals(5, template.getHeight());
        assertEquals(new Coordinate(3, 2), template.getStarterCabinPosition());
        assertFalse(template.getValidCells().isEmpty());
        assertTrue(template.getValidCells().contains(new Coordinate(3, 2)));
        assertTrue(template.getValidCells().contains(new Coordinate(3, 0)));
        assertFalse(template.getValidCells().contains(new Coordinate(0, 0)));
    }

    @Test
    void testLevel2BoardTemplate() {
        BoardTemplate template = BoardTemplate.Level2BoardTemplate();
        assertNotNull(template);
        assertEquals(7, template.getWidth());
        assertEquals(5, template.getHeight());
        assertEquals(new Coordinate(3, 2), template.getStarterCabinPosition());
        assertFalse(template.getValidCells().isEmpty());
        assertTrue(template.getValidCells().contains(new Coordinate(3, 2)));
        assertTrue(template.getValidCells().contains(new Coordinate(0, 2)));
        assertFalse(template.getValidCells().contains(new Coordinate(3, 4)),
            "Coordinate (3,4) should not be a valid cell in the Level 2 board template.");
    }

    @Test
    void testGetTemplate() {
        BoardTemplate testFlight = BoardTemplate.getTemplate(BoardLevel.TEST_FLIGHT, PlayerColor.BLUE);
        assertNotNull(testFlight);
        assertEquals(new Coordinate(3, 2), testFlight.getStarterCabinPosition());
        BoardTemplate level2 = BoardTemplate.getTemplate(BoardLevel.LEVEL_2, PlayerColor.RED);
        assertNotNull(level2);
        assertEquals(new Coordinate(3, 2), level2.getStarterCabinPosition());
        assertTrue(level2.getValidCells().contains(new Coordinate(0, 2)));
    }

    @Test
    void testGetCenterCoordinate() {
        BoardTemplate template = BoardTemplate.TestFlightBoardTemplate();
        assertEquals(new Coordinate(3, 2), template.getCenterCoordinate());
    }
}