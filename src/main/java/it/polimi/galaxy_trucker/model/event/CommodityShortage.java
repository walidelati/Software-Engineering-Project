package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Represents an event where there is a shortage of specific commodities, affecting players' ability
 * to load cargo during gameplay. Players attempt to load limited available cargo in order of play,
 * possibly losing time if no cargo can be loaded.
 *
 * This class extends the abstract {@code Event} class and provides specific behavior related to a
 * commodity shortage scenario.
 */
public class CommodityShortage extends Event {
    private final List<CargoValue> availableCargo;
    private final int daysLostForAttempting;

    public CommodityShortage(Map<String, Object> data) {
        super(data);
        this.availableCargo = new ArrayList<>();
        List<String> cargoStrings = EventUtils.getStringList(data.getOrDefault("cargo", new ArrayList<>()));
        for (String s : cargoStrings) {
            try {
                this.availableCargo.add(CargoValue.valueOf(s.toUpperCase()));
            } catch (IllegalArgumentException e) {
                System.err.println("Valore cargo non valido in CommodityShortage JSON: " + s);
            }
        }
        this.daysLostForAttempting = ((Number) data.getOrDefault("daysLost", 0)).intValue();
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Carenza di Merci! Merci disponibili: " + availableCargo);
        List<PlayerController> playersInOrder = manager.getPlayersByFlightOrder();
        List<CargoValue> remainingCargo = new ArrayList<>(availableCargo);
        for (PlayerController player : playersInOrder) {
            if (player.isEliminated()) {
                continue;
            }
            Ship ship = player.getShip();
            System.out.println("  Turno di " + player.getName() + " per caricare. Cargo rimanenti: " + remainingCargo);
            List<CargoValue> takenByPlayer = new ArrayList<>();
            if (!remainingCargo.isEmpty()) {
                for (CargoValue cargo : new ArrayList<>(remainingCargo)) {
                    if (ship.canStoreCargo(cargo)) {
                        ship.addCargo(cargo);
                        takenByPlayer.add(cargo);
                        remainingCargo.remove(cargo);
                        System.out.println("    " + player.getName() + " ha caricato " + cargo);
                        if (remainingCargo.isEmpty())
                            break;
                    }
                }
            }
            if (takenByPlayer.isEmpty()) {
                System.out.println("    " + player.getName()
                    + " non ha caricato merci (nessuna disponibile, o nessuno spazio, o nessuna scelta).");
            }
            if (daysLostForAttempting > 0) {
                System.out.println("    " + player.getName() + " perde " + daysLostForAttempting
                    + " giorni per la carenza di merci.");
                player.advancePosition(-daysLostForAttempting);
            }
            FlightPhaseManager.checkPlayerShipIntegrity(player);
        }
    }

    @Override
    public String getDescription() {
        return "Carenza di Merci: I giocatori caricano merci limitate in ordine di rotta. Si perdono giorni di volo.";
    }
}