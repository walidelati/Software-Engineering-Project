package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * The Stardust class represents a specific event in the game
 * where exposed connectors on players' ships result in penalties.
 * Each player loses flight days based on the number of their ship's exposed connectors.
 *
 * This event is triggered during gameplay and applies its effects to active players,
 * working in reverse flight order. The event also checks the ship integrity of each player.
 */
public class Stardust extends Event {
    public Stardust(Map<String, Object> data) {
        super(data);
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Polvere Stellare - Pericolo connettori esposti!");
        List<PlayerController> playersInReverseOrder = new ArrayList<>(manager.getPlayersByFlightOrder());
        Collections.reverse(playersInReverseOrder);
        for (PlayerController player : playersInReverseOrder) {
            if (player.isEliminated()) {
                continue;
            }
            Ship ship = player.getShip();
            int exposedConnectors = ship.calculateExposedConnectors();
            if (exposedConnectors > 0) {
                System.out.println("  Giocatore " + player.getName() + " ha " + exposedConnectors
                    + " connettori esposti. Perde " + exposedConnectors + " giorni di volo.");
                player.advancePosition(-exposedConnectors);
            } else {
                System.out.println("  Giocatore " + player.getName() + " non ha connettori esposti.");
            }
            FlightPhaseManager.checkPlayerShipIntegrity(player);
        }
    }

    @Override
    public String getDescription() {
        return "Polvere Stellare: Ogni giocatore perde 1 giorno di volo per ogni connettore esposto sulla propria nave.";
    }
}