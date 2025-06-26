package it.polimi.galaxy_trucker.model.enums;

public enum Connector {
    NONE, SINGLE, DOUBLE, UNIVERSAL;

    public boolean isCompatibleWith(Connector other) {
        if (this == NONE || other == NONE)
            return false;
        return this == other || this == UNIVERSAL || other == UNIVERSAL;
    }
}