package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.ship.Engine;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.List;
import java.util.Map;

/**
 * The OpenSpace class represents a specific type of event where players
 * encounter an open space situation during a gameplay session. This event
 * prompts each player to utilize their ship's engines to advance based on
 * their available thrust power. Players must strategically manage their
 * resources, such as batteries, to maximize the propulsion of their engines.
 * Special bonuses, like the alien thrust boost, can also influence the results.
 * Players with no thrust must abandon the race.
 *
 * This class extends the Event class and provides concrete behavior for
 * handling the consequences of an open space situation during gameplay.
 */
public class OpenSpace extends Event {
    public OpenSpace(Map<String, Object> data) {
        super(data);
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Spazio Aperto - ogni giocatore avanza in base ai motori.");
        List<PlayerController> playersInOrder = manager.getPlayersByFlightOrder();
        for (PlayerController player : playersInOrder) {
            if (player.isEliminated()) {
                FlightPhaseManager.checkPlayerShipIntegrity(player);
                if (manager.getGameController() != null) {
                    manager.getGameController().broadcastPlayerState(player);
                }
                continue;
            }
            Ship ship = player.getShip();
            int totalThrust = 0;
            System.out.println("  Turno di " + player.getName() + " per dichiarare potenza motori.");
            for (Engine engine : ship.getEngines()) {
                boolean useBatteryForDouble = false;
                boolean actuallyPowered = false;
                if (engine.isDouble()) {
                    if (player.chooseToUseBattery("attivare motore doppio in Spazio Aperto per " + engine.getImage(),
                        engine)) {
                        useBatteryForDouble = true;
                    }
                }
                if (useBatteryForDouble) {
                    if (ship.tryConsumeBatteryFromShipWidePool()) {
                        actuallyPowered = true;
                        totalThrust += engine.getActualThrust(true);
                        System.out.println("    Motore doppio (" + engine.getImage() + ") attivato con batteria: +"
                            + engine.getActualThrust(true) + " spinta.");
                    } else {
                        totalThrust += engine.getActualThrust(false);
                        System.out.println("    Motore doppio (" + engine.getImage()
                            + ") non alimentato (no batteria): +" + engine.getActualThrust(false) + " spinta.");
                    }
                } else {
                    totalThrust += engine.getActualThrust(false);
                    if (engine.isDouble())
                        System.out.println("    Motore doppio (" + engine.getImage() + ") non alimentato (scelta): +"
                            + engine.getActualThrust(false) + " spinta.");
                    else
                        System.out.println("    Motore singolo (" + engine.getImage() + "): +"
                            + engine.getActualThrust(false) + " spinta.");
                }
            }
            if (ship.hasAlienBoostingThrust() && totalThrust > 0) {
                totalThrust += 2;
                System.out.println("    Bonus alieno marrone: +2 spinta.");
            }
            System.out.println("    Potenza motrice dichiarata da " + player.getName() + ": " + totalThrust);
            if (totalThrust == 0 && !ship.getEngines().isEmpty()) {
                System.out.println("    " + player.getName()
                    + " ha potenza motrice zero in Spazio Aperto e deve abbandonare la corsa!");
                player.setEliminated(true);
            }
            if (!player.isEliminated()) {
                player.advancePosition(totalThrust);
                System.out.println("    " + player.getName() + " avanza di " + totalThrust
                    + " giorni. Nuova posizione: " + player.getFlightPosition());
            }
            FlightPhaseManager.checkPlayerShipIntegrity(player);
            if (manager.getGameController() != null) {
                manager.getGameController().broadcastPlayerState(player);
            } else {
                System.err.println(
                    "Attenzione: GameController non disponibile in FlightPhaseManager per OpenSpace, impossibile inviare broadcast per "
                        + player.getName());
            }
        }
    }
}