package it.polimi.galaxy_trucker.model.enums;

public enum AlienColor {
    PURPLE, BROWN;

    public boolean boostsFirepower() {
        return this == PURPLE;
    }

    public boolean boostsThrust() {
        return this == BROWN;
    }
}