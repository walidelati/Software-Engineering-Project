package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.enums.BoardLevel;
import it.polimi.galaxy_trucker.model.enums.PlayerColor;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents a template for a game board. This class defines the board's dimensions, valid cells on the board,
 * and the position of the starter cabin. It can generate predefined board templates for different levels or configurations.
 */
public class BoardTemplate {
    private final int width;
    private final int height;
    private final Set<Coordinate> validCells;
    private final Coordinate starterCabinPosition;

    public BoardTemplate(int width, int height, Set<Coordinate> validCells, Coordinate starterCabinPosition) {
        this.width = width;
        this.height = height;
        this.validCells = validCells;
        this.starterCabinPosition = starterCabinPosition;
    }

    public static BoardTemplate TestFlightBoardTemplate() {
        Set<Coordinate> cells = new HashSet<>();
        cells.add(new Coordinate(3, 0));
        cells.add(new Coordinate(2, 1));
        cells.add(new Coordinate(3, 1));
        cells.add(new Coordinate(4, 1));
        cells.add(new Coordinate(1, 2));
        cells.add(new Coordinate(2, 2));
        cells.add(new Coordinate(3, 2));
        cells.add(new Coordinate(4, 2));
        cells.add(new Coordinate(5, 2));
        cells.add(new Coordinate(1, 3));
        cells.add(new Coordinate(2, 3));
        cells.add(new Coordinate(3, 3));
        cells.add(new Coordinate(4, 3));
        cells.add(new Coordinate(5, 3));
        cells.add(new Coordinate(1, 4));
        cells.add(new Coordinate(2, 4));
        cells.add(new Coordinate(4, 4));
        cells.add(new Coordinate(5, 4));
        Coordinate starterCabin = new Coordinate(3, 2);
        return new BoardTemplate(7, 5, cells, starterCabin);
    }

    public static BoardTemplate Level2BoardTemplate() {
        Set<Coordinate> validCells = new HashSet<>();
        validCells.add(new Coordinate(2, 0));
        validCells.add(new Coordinate(4, 0));
        validCells.add(new Coordinate(1, 1));
        validCells.add(new Coordinate(2, 1));
        validCells.add(new Coordinate(3, 1));
        validCells.add(new Coordinate(4, 1));
        validCells.add(new Coordinate(5, 1));
        validCells.add(new Coordinate(0, 2));
        validCells.add(new Coordinate(1, 2));
        validCells.add(new Coordinate(2, 2));
        validCells.add(new Coordinate(3, 2));
        validCells.add(new Coordinate(4, 2));
        validCells.add(new Coordinate(5, 2));
        validCells.add(new Coordinate(6, 2));
        validCells.add(new Coordinate(0, 3));
        validCells.add(new Coordinate(1, 3));
        validCells.add(new Coordinate(2, 3));
        validCells.add(new Coordinate(3, 3));
        validCells.add(new Coordinate(4, 3));
        validCells.add(new Coordinate(5, 3));
        validCells.add(new Coordinate(6, 3));
        validCells.add(new Coordinate(0, 4));
        validCells.add(new Coordinate(1, 4));
        validCells.add(new Coordinate(2, 4));
        validCells.add(new Coordinate(4, 4));
        validCells.add(new Coordinate(5, 4));
        validCells.add(new Coordinate(6, 4));
        Coordinate starterCabin = new Coordinate(3, 2);
        return new BoardTemplate(7, 5, validCells, starterCabin);
    }

    public static BoardTemplate getTemplate(BoardLevel level, PlayerColor color) {
        switch (level) {
            case TEST_FLIGHT:
                return TestFlightBoardTemplate();
            case LEVEL_2:
                return Level2BoardTemplate();
            default:
                return null;
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Set<Coordinate> getValidCells() {
        return validCells;
    }

    public Coordinate getStarterCabinPosition() {
        return starterCabinPosition;
    }

    public Coordinate getCenterCoordinate() {
        return new Coordinate(3, 2);
    }
}