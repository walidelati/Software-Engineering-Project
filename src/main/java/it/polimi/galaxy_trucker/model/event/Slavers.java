package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.List;
import java.util.Map;

/**
 * The Slavers class represents a hostile event where players must confront slavers
 * during a flight phase in the game. Players engage the slavers in combat, and
 * the outcome depends on their ship's firepower. Victories or defeats come with
 * specific rewards or penalties.
 *
 * This event introduces strategic decisions for players, including whether to
 * accept rewards at the cost of additional in-game days, or how to allocate
 * firepower for maximum effectiveness.
 */
public class Slavers extends Event {
    private final int requiredFirepower;
    private final int crewLostOnDefeat;
    private final int creditRewardOnWin;
    private final int daysLostOnWin;

    public Slavers(Map<String, Object> data) {
        super(data);
        this.requiredFirepower = ((Number) data.getOrDefault("requiredFirepower", 0)).intValue();
        this.crewLostOnDefeat = ((Number) data.getOrDefault("crewLostOnDefeat", 0)).intValue();
        this.creditRewardOnWin = ((Number) data.getOrDefault("creditReward", 0)).intValue();
        this.daysLostOnWin = ((Number) data.getOrDefault("daysLost", 0)).intValue();
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Schiavisti! Potenza richiesta: " + requiredFirepower);
        List<PlayerController> playersInOrder = manager.getPlayersByFlightOrder();
        boolean slaversDefeated = false;
        for (PlayerController player : playersInOrder) {
            FlightPhaseManager.checkPlayerShipIntegrity(player);
            GameController gcFromPlayer = player.getGameController();
            System.out.println(
                "Slavers.java DEBUG: Player " + player.getName() + ", gcFromPlayer instance: " + gcFromPlayer);
            if (gcFromPlayer != null) {
                System.out.println("Slavers.java DEBUG: Calling broadcastPlayerState on: " + gcFromPlayer);
                gcFromPlayer.broadcastPlayerState(player);
            } else {
                System.err.println("Slavers Event: GameController is null for player " + player.getName()
                    + ". Cannot broadcast state.");
            }
            if (player.isEliminated() || slaversDefeated) {
                continue;
            }
            Ship ship = player.getShip();
            System.out.println("  " + player.getName() + " affronta gli Schiavisti...");
            int playerFirepower = computeCannonPower(ship, player, manager);
            System.out.println("    Potenza di fuoco di " + player.getName() + ": " + playerFirepower);
            if (playerFirepower > requiredFirepower) {
                System.out.println("    " + player.getName() + " ha sconfitto gli Schiavisti!");
                slaversDefeated = true;
                if (player.chooseToTakeSlaverReward("Schiavisti sconfitti! Vuoi " + creditRewardOnWin
                    + " crediti perdendo " + daysLostOnWin + " giorni?")) {
                    ship.addCredits(creditRewardOnWin);
                    player.advancePosition(-daysLostOnWin);
                    System.out.println("      Ricompensa presa: +" + creditRewardOnWin + " crediti, -" + daysLostOnWin
                        + " giorni.");
                } else {
                    System.out.println("      Ricompensa rifiutata.");
                }
            } else if (playerFirepower == requiredFirepower) {
                System.out.println("    " + player.getName() + " pareggia con gli Schiavisti. Non sono sconfitti.");
            } else {
                System.out.println("    " + player.getName() + " è stato sconfitto dagli Schiavisti! Deve cedere "
                    + crewLostOnDefeat + " membri dell'equipaggio.");
                boolean success = ship.tryRemoveCrew(crewLostOnDefeat, player);
                if (!success) {
                    System.out.println("      " + player.getName()
                        + " non aveva abbastanza equipaggio da cedere o la rimozione è fallita.");
                }
            }
            FlightPhaseManager.checkPlayerShipIntegrity(player);
        }
        if (!slaversDefeated) {
            System.out.println("  Gli Schiavisti non sono stati sconfitti da nessun giocatore.");
        }
    }

    private int computeCannonPower(Ship ship, PlayerController player, FlightPhaseManager manager) {
        double totalFirepower = 0;
        Direction shipFront = Direction.TOP;
        for (Cannon cannon : ship.getCannons()) {
            boolean actuallyPowered = false;
            if (cannon.isDouble()) {
                if (player.chooseToUseBattery("attivare cannone doppio contro Schiavisti", cannon)) {
                    if (ship.tryConsumeBatteryFromShipWidePool()) {
                        actuallyPowered = true;
                    } else {
                        actuallyPowered = false;
                    }
                }
            } else {
                actuallyPowered = true;
            }
            totalFirepower += cannon.getActualFirepower(actuallyPowered, shipFront);
        }
        if (ship.hasAlienBoostingFirepower() && totalFirepower > 0) {
            totalFirepower += 2;
        }
        return (int) Math.round(totalFirepower);
    }

    @Override
    public String getDescription() {
        return "Schiavisti: Combatti! Se perdi, cedi equipaggio. Se vinci, ottieni crediti (e perdi giorni).";
    }
}