package it.polimi.galaxy_trucker.model.resource;

import it.polimi.galaxy_trucker.model.enums.CargoValue;

public class CargoCube extends Resource {
    private final CargoValue color;

    public CargoCube(CargoValue color) {
        super(color);
        this.color = color;
    }

    public CargoValue getColor() {
        return color;
    }
}