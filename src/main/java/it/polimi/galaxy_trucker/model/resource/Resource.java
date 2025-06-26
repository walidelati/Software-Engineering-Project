package it.polimi.galaxy_trucker.model.resource;

import it.polimi.galaxy_trucker.model.enums.CargoValue;

public class Resource {
    private final CargoValue color;

    public Resource(CargoValue color) {
        this.color = color;
    }

    public CargoValue getColor() {
        return color;
    }

    public int getValue() {
        return color.getWorth();
    }
}