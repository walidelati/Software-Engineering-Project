package it.polimi.galaxy_trucker.controller;

import it.polimi.galaxy_trucker.model.enums.CargoValue;

import java.util.List;
import java.util.Map;

/**
 * The ClientNotifier interface defines methods to request various types of user inputs
 * or choices from players. Implementations of this interface are responsible for managing
 * communication with the clients, prompting them with specific input requests and waiting
 * for responses.
 */
public interface ClientNotifier {
    void requestBooleanChoice(String playerId, String choiceContextId, String prompt, String targetDetails);

    void requestAlienChoice(String playerId, String choiceContextId, String prompt,
                            List<String> availableAlienColors, String targetCabinDetailsJson);

    void requestPlanetChoice(String playerId, String choiceContextId, String prompt,
                             Map<Integer, List<CargoValue>> planetOptions);

    void requestCargoChoice(String playerId, String choiceContextId, String prompt, List<CargoValue> availableCargo,
                            int maxCanLoad);
}