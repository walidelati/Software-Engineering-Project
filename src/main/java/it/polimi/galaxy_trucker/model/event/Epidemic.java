package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.ship.Cabin;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;

import java.util.*;

/**
 * Represents an Epidemic event that affects in-game players and their ships.
 * This event attempts to remove a crew member from each affected cabin on a player's ship
 * if the cabin is interlinked with another occupied cabin.
 */
public class Epidemic extends Event {
    public Epidemic(Map<String, Object> data) {
        super(data);
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Epidemia!");
        for (PlayerController player : players) {
            if (player.isEliminated()) {
                continue;
            }
            Ship ship = player.getShip();
            System.out.println("  Controllo epidemia per " + player.getName());
            Set<Cabin> affectedCabins = new HashSet<>();
            List<Map.Entry<Coordinate, Tile>> allShipTiles = new ArrayList<>(ship.getComponentMap().entrySet());
            for (Map.Entry<Coordinate, Tile> entry : allShipTiles) {
                if (entry.getValue() instanceof Cabin) {
                    Cabin currentCabin = (Cabin) entry.getValue();
                    Coordinate currentCoord = entry.getKey();
                    if (currentCabin.isOccupied()) {
                        for (Coordinate adjacentCoord : currentCoord.getAdjacentCoordinates()) {
                            Tile adjacentTile = ship.getTileAt(adjacentCoord);
                            if (adjacentTile instanceof Cabin) {
                                Cabin adjacentCabin = (Cabin) adjacentTile;
                                if (currentCabin.isOccupied()) {
                                    if (ship.areConnectorsCompatible(currentCabin, adjacentCabin, currentCoord,
                                        adjacentCoord)) {
                                        affectedCabins.add(currentCabin);
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!affectedCabins.isEmpty()) {
                System.out.println("    Cabine colpite dall'epidemia: " + affectedCabins.size());
                for (Cabin cabin : affectedCabins) {
                    boolean removed = ship.removeOneCrewMemberFromCabin(cabin, player);
                    if (removed) {
                        System.out.println(
                            "      Un membro dell'equipaggio rimosso da una cabina a causa dell'epidemia.");
                    }
                }
            } else {
                System.out.println("    Nessuna cabina colpita dall'epidemia per " + player.getName());
            }
            FlightPhaseManager.checkPlayerShipIntegrity(player);
        }
    }

    @Override
    public String getDescription() {
        return "Epidemia: Rimuovi 1 membro dell'equipaggio da ogni cabina occupata interconnessa ad un'altra cabina occupata.";
    }
}