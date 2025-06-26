package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;

import java.util.List;
import java.util.Map;

/**
 * Represents a generic event that can occur, typically during a gameplay session.
 * This abstract class provides a base structure for various types of events,
 * allowing for customization of its specific behavior by extending classes.
 */
public abstract class Event {
    protected String nameImage;

    public Event(Map<String, Object> data) {
        this.nameImage = (String) data.getOrDefault("nameImage", "no-image");
    }

    public abstract void triggerEvent(List<PlayerController> players, FlightPhaseManager manager);

    public String getDescription() {
        return "Evento generico.";
    }

    public String getNameImage() {
        return nameImage;
    }
}