package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Represents a Sabotage event in the game, where a random component of the ship
 * with the smallest crew is destroyed. This event selects a target player based
 * on specific criteria and attempts to sabotage their ship up to three times.
 * If no valid components are hit during the attempts, the sabotage is considered
 * a failure. The event ensures that only active players (non-eliminated) are
 * considered for targeting.
 */
public class Sabotage extends Event {
    public Sabotage(Map<String, Object> data) {
        super(data);
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Sabotaggio!");
        List<PlayerController> activePlayers = players.stream().filter(p -> !p.isEliminated())
            .collect(Collectors.toList());
        if (activePlayers.isEmpty()) {
            System.out.println("  Nessun giocatore attivo per il sabotaggio.");
            return;
        }
        activePlayers.sort(Comparator.comparingInt((PlayerController p) -> p.getShip().getTotalCrew())
            .thenComparing(PlayerController::getFlightPosition, Comparator.reverseOrder()));
        if (activePlayers.isEmpty())
            return;
        PlayerController targetPlayer = activePlayers.get(0);
        int minCrew = targetPlayer.getShip().getTotalCrew();
        List<PlayerController> potentialTargets = activePlayers.stream()
            .filter(p -> p.getShip().getTotalCrew() == minCrew)
            .sorted(Comparator.comparingInt(PlayerController::getFlightPosition).reversed()).toList();
        if (potentialTargets.isEmpty()) {
            System.out.println("  Nessun bersaglio valido per il sabotaggio trovato (improbabile).");
            return;
        }
        PlayerController actualTarget = potentialTargets.get(0);
        System.out.println(
            "  " + actualTarget.getName() + " è il bersaglio del sabotaggio (minor equipaggio / più avanti).");
        Ship targetShip = actualTarget.getShip();
        Random random = new Random();
        Tile sabotagedTile = null;
        Coordinate sabotagedCoord = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            int hitX = random.nextInt(Ship.GRID_WIDTH);
            int hitY = random.nextInt(Ship.GRID_HEIGHT);
            sabotagedCoord = new Coordinate(hitX, hitY);
            sabotagedTile = targetShip.getTileAt(sabotagedCoord);
            if (sabotagedTile != null) {
                System.out.println("    Componente " + sabotagedTile.getType() + " in " + sabotagedCoord
                    + " sabotato e distrutto!");
                targetShip.destroyTile(sabotagedCoord);
                FlightPhaseManager.checkPlayerShipIntegrity(actualTarget);
                return;
            }
            System.out.println("    Tentativo " + (attempt + 1) + ": coordinate (" + hitX + "," + hitY + ") vuote.");
        }
        System.out.println(
            "  Sabotaggio fallito: nessun componente colpito dopo 3 tentativi per " + actualTarget.getName());
    }

    @Override
    public String getDescription() {
        return "Sabotaggio: Un componente a caso della nave con minor equipaggio viene distrutto.";
    }
}