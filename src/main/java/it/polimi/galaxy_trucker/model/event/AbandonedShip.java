package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.List;
import java.util.Map;

/**
 * Represents the event of encountering an abandoned ship during the gameplay. This event involves certain
 * conditions related to the crew, rewards, and penalties for time lost, which players must evaluate.
 *
 * Players have the opportunity to decide whether they want to make use of the abandoned ship
 * based on the conditions provided, such as the required number of crew members, potential credit rewards,
 * and days of flight time lost. The decision can have an impact on their resource management and progress in the game.
 */
public class AbandonedShip extends Event {
    private final int requiredCrew;
    private final int creditReward;
    private final int daysLost;

    public AbandonedShip(Map<String, Object> data) {
        super(data);
        this.requiredCrew = ((Number) data.getOrDefault("requiredCrew", 0)).intValue();
        this.creditReward = ((Number) data.getOrDefault("creditReward", data.getOrDefault("numberWin", 0))).intValue();
        this.daysLost = ((Number) data.getOrDefault("daysLost", 0)).intValue();
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Nave Abbandonata – Equipaggio richiesto: " + requiredCrew + ", Ricompensa: "
            + creditReward + " crediti, Giorni persi: " + daysLost);
        List<PlayerController> orderedPlayers = manager.getPlayersByFlightOrder();
        for (PlayerController player : orderedPlayers) {
            if (player.isEliminated())
                continue;
            Ship ship = player.getShip();
            if (ship.getTotalCrew() >= requiredCrew) {
                if (player.chooseToUseAbandonedShipOpportunity(requiredCrew, creditReward, daysLost)) {
                    System.out.println("  " + player.getName() + " sceglie di prendere la Nave Abbandonata.");
                    if (ship.tryRemoveCrew(requiredCrew, player)) {
                        ship.addCredits(creditReward);
                        System.out.println("    Crediti guadagnati: " + creditReward);
                        if (this.daysLost > 0) {
                            player.advancePosition(-this.daysLost);
                            System.out.println("    Giorni di volo persi: " + this.daysLost);
                        }
                        manager.getGameController().broadcastPlayerState(player);
                        FlightPhaseManager.checkPlayerShipIntegrity(player);
                        return;
                    } else {
                        System.out.println(
                            "    " + player.getName() + " non è riuscito a cedere l'equipaggio richiesto.");
                    }
                } else {
                    System.out.println("  " + player.getName() + " rifiuta l'opportunità della Nave Abbandonata.");
                }
            } else {
                System.out.println("  " + player.getName() + " non ha abbastanza equipaggio (" + ship.getTotalCrew()
                    + "/" + requiredCrew + ").");
            }
        }
        System.out.println("Nessun giocatore ha preso la Nave Abbandonata.");
    }
}