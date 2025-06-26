package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Represents a specific type of event in which players interact with planets during the game.
 * This class allows players to choose a planet to land on and collect specific resources
 * based on the planet's designation. Landing on a planet can also incur a time penalty.
 */
public class Planet extends Event {
    private final Map<Integer, List<CargoValue>> cargoPerPlanetId;
    private final int daysLostOnLanding;

    public Planet(Map<String, Object> data) {
        super(data);
        this.daysLostOnLanding = ((Number) data.getOrDefault("daysLost", 0)).intValue();
        this.cargoPerPlanetId = new HashMap<>();
        Map<String, Object> cargoJson = (Map<String, Object>) data.getOrDefault("cargo", Collections.emptyMap());
        for (Map.Entry<String, Object> entry : cargoJson.entrySet()) {
            try {
                int planetId = Integer.parseInt(entry.getKey());
                List<String> colorStrings = (List<String>) entry.getValue();
                List<CargoValue> resources = colorStrings.stream().map(s -> CargoValue.valueOf(s.toUpperCase()))
                    .collect(Collectors.toList());
                cargoPerPlanetId.put(planetId, resources);
            } catch (Exception e) {
                System.err.println("Errore nel parsing dei dati pianeta per " + getNameImage() + ": " + entry);
            }
        }
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Pianeti! Giorni persi per atterraggio: " + daysLostOnLanding);
        List<PlayerController> playersInOrder = manager.getPlayersByFlightOrder();
        Set<Integer> occupiedPlanetIds = new HashSet<>();
        List<PlayerController> landedPlayers = new ArrayList<>();
        for (PlayerController player : playersInOrder) {
            if (player.isEliminated())
                continue;
            Ship ship = player.getShip();
            List<Integer> availablePlanetChoices = cargoPerPlanetId.keySet().stream()
                .filter(id -> !occupiedPlanetIds.contains(id)).sorted().collect(Collectors.toList());
            if (availablePlanetChoices.isEmpty()) {
                System.out.println("  " + player.getName() + ": nessun pianeta disponibile per atterrare.");
                continue;
            }
            int chosenPlanetId = player.choosePlanetToLandOn(availablePlanetChoices, cargoPerPlanetId);
            if (chosenPlanetId != -1 && cargoPerPlanetId.containsKey(chosenPlanetId)
                && !occupiedPlanetIds.contains(chosenPlanetId)) {
                List<CargoValue> cargosToGain = cargoPerPlanetId.get(chosenPlanetId);
                System.out.println("  " + player.getName() + " sceglie di atterrare sul Pianeta " + chosenPlanetId
                    + " per " + cargosToGain);
                if (!cargosToGain.isEmpty()) {
                    if (ship.hasSpaceForCargo(cargosToGain)) {
                        for (CargoValue cv : cargosToGain) {
                            ship.addCargo(cv);
                        }
                        System.out.println("    Merci caricate: " + cargosToGain);
                    } else {
                        System.out.println("    " + player.getName()
                            + " non ha abbastanza spazio per tutte le merci da Pianeta " + chosenPlanetId);
                    }
                } else {
                    System.out
                        .println("    Nessuna merce specificata per Pianeta " + chosenPlanetId + " (o già prese).");
                }
                occupiedPlanetIds.add(chosenPlanetId);
                landedPlayers.add(player);
            } else if (chosenPlanetId != -1) {
                System.out.println(
                    "  " + player.getName() + " ha scelto un pianeta non valido o già occupato: " + chosenPlanetId);
            } else {
                System.out
                    .println("  " + player.getName() + " sceglie di non atterrare su nessun pianeta disponibile.");
            }
            manager.getGameController().broadcastPlayerState(player);
        }
        if (!landedPlayers.isEmpty() && daysLostOnLanding > 0) {
            System.out.println("  Applicazione perdita giorni di volo per atterraggio (ordine inverso):");
            List<PlayerController> landedPlayersCurrentOrder = landedPlayers.stream().filter(p -> !p.isEliminated())
                .sorted(Comparator.comparingInt(PlayerController::getFlightPosition)).collect(Collectors.toList());
            for (PlayerController landedPlayer : landedPlayersCurrentOrder) {
                System.out.println("    " + landedPlayer.getName() + " (pos: " + landedPlayer.getFlightPosition()
                    + ") perde " + daysLostOnLanding + " giorni.");
                landedPlayer.advancePosition(-daysLostOnLanding);
                manager.getGameController().broadcastPlayerState(landedPlayer);
            }
        }
    }
}