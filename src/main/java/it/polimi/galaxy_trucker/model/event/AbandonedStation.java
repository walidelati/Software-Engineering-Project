package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.List;
import java.util.Map;

/**
 * Represents an event in the game where players encounter an abandoned station that may offer rewards
 * and penalties based on their decisions and resources.
 *
 * The AbandonedStation event requires a minimum crew count for interaction, offers a potential cargo
 * reward, and may result in a loss of travel days. Each player is given the opportunity to engage with
 * the event based on their resources and choices.
 *
 * This class extends the {@code Event} class, inheriting its basic structure, and overrides its
 * functionality with specific logic for the abandoned station scenario.
 *
 * Key functionality of this class includes:
 * - Parsing input data to configure the event properties such as required crew, cargo rewards, and days lost.
 * - Providing interaction logic where players make decisions to either dock at the station or proceed without interaction.
 * - Evaluating player resources, such as crew size and cargo space, to determine their eligibility for rewards.
 * - Applying penalties, such as a loss of travel days, for players choosing to engage with the station.
 */
public class AbandonedStation extends Event {
    private final int requiredCrew;
    private final List<CargoValue> cargoReward;
    private final int daysLost;

    public AbandonedStation(Map<String, Object> data) {
        super(data);
        this.requiredCrew = ((Number) data.getOrDefault("requiredCrew", 0)).intValue();
        this.daysLost = ((Number) data.getOrDefault("daysLost", 0)).intValue();
        this.cargoReward = EventUtils
            .parseCargoList(EventUtils.getStringList(data.getOrDefault("cargoReward", List.of())));
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Stazione Abbandonata – Equipaggio richiesto: " + requiredCrew
            + ", Ricompensa cargo: " + cargoReward + ", Giorni persi: " + daysLost);
        List<PlayerController> orderedPlayers = manager.getPlayersByFlightOrder();
        for (PlayerController player : orderedPlayers) {
            if (player.isEliminated())
                continue;
            Ship ship = player.getShip();
            if (ship.getTotalCrew() >= requiredCrew) {
                if (player.chooseToUseAbandonedStationOpportunity(requiredCrew, cargoReward, daysLost)) {
                    System.out.println("  " + player.getName() + " sceglie di attraccare alla Stazione Abbandonata.");
                    if (!cargoReward.isEmpty()) {
                        if (ship.hasSpaceForCargo(cargoReward)) {
                            for (CargoValue cv : cargoReward) {
                                ship.addCargo(cv);
                            }
                            System.out.println("    Merci caricate: " + cargoReward);
                        } else {
                            System.out.println("    " + player.getName()
                                + " non ha abbastanza spazio per tutte le merci: " + cargoReward);
                        }
                    } else {
                        System.out.println("    Nessuna merce specificata come ricompensa dalla stazione.");
                    }
                    if (this.daysLost > 0) {
                        player.advancePosition(-this.daysLost);
                        System.out.println("    Giorni di volo persi: " + this.daysLost);
                    }
                    manager.getGameController().broadcastPlayerState(player);
                    return;
                } else {
                    System.out.println("  " + player.getName() + " rifiuta l'opportunità della Stazione Abbandonata.");
                }
            } else {
                System.out.println("  " + player.getName() + " non ha abbastanza equipaggio (" + ship.getTotalCrew()
                    + "/" + requiredCrew + ").");
            }
        }
        System.out.println("Nessun giocatore ha attraccato alla Stazione Abbandonata.");
    }
}