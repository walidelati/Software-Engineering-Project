package it.polimi.galaxy_trucker.model.enums;

public enum CargoValue {
    RED(4), YELLOW(3), GREEN(2), BLUE(1);

    private final int worth;

    CargoValue(int worth) {
        this.worth = worth;
    }

    public int getWorth() {
        return worth;
    }
}