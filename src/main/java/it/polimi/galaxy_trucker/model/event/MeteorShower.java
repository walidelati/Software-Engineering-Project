package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Shield;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Represents a MeteorShower event, a specific type of game event where meteors
 * of varying sizes and directions impact the game board, potentially affecting players.
 * This class extends the generic Event class and provides concrete implementation
 * for triggering meteor impacts on player ships during the game.
 * The event is initialized using data that specifies the meteor sizes and directions.
 *
 * The MeteorShower involves:
 * - Processing a sequence of meteor impacts based on the sizes and directions provided.
 * - Determining the interaction between meteors and player ships, including
 *   shield activations, cannon defenses, and tile destruction.
 *
 * During the event, the following mechanisms occur:
 * - Small meteors interact with ship tiles and may be deflected or destroy tiles.
 * - Large meteors are checked for effective cannon defense before causing damage.
 * - Player ship integrity is evaluated after each impact, and eliminated players
 *   are excluded from further event interactions.
 */
public class MeteorShower extends Event {
    private final List<Direction> directions = new ArrayList<>();
    private final List<Integer> sizes = new ArrayList<>();

    public MeteorShower(Map<String, Object> data) {
        super(data);
        List<Object> sizeObjs = (List<Object>) data.getOrDefault("size", List.of());
        List<String> tempDirs = EventUtils.getStringList(data.getOrDefault("direction", List.of()));
        int count = Math.min(sizeObjs.size(), tempDirs.size());
        for (int i = 0; i < count; i++) {
            Object sizeObj = sizeObjs.get(i);
            if (sizeObj instanceof Number) {
                this.sizes.add(((Number) sizeObj).intValue());
            } else if (sizeObj instanceof String) {
                try {
                    this.sizes.add(Integer.parseInt((String) sizeObj));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Formato dimensione meteorite non valido: '" + sizeObj + "'", e);
                }
            } else {
                throw new IllegalArgumentException(
                    "Tipo dati dimensione meteorite non valido: " + sizeObj.getClass().getName());
            }
            this.directions.add(Direction.valueOf(tempDirs.get(i).toUpperCase()));
        }
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Pioggia di Meteoriti");
        List<PlayerController> activePlayers = players.stream().filter(p -> !p.isEliminated())
            .collect(Collectors.toList());
        if (activePlayers.isEmpty())
            return;
        for (int i = 0; i < directions.size(); i++) {
            Direction meteorDirection = directions.get(i);
            int meteorSize = sizes.get(i);
            int bound = meteorDirection.isVertical() ? Ship.GRID_WIDTH : Ship.GRID_HEIGHT;
            int impactIndex = manager.rollForMeteorImpact(bound);
            System.out.println("  Meteorite " + (i + 1) + ": Dimensione=" + (meteorSize == 1 ? "Piccolo" : "Grosso")
                + ", Direzione=" + meteorDirection + ", Colpisce linea=" + impactIndex);
            for (PlayerController player : activePlayers) {
                if (player.isEliminated())
                    continue;
                Ship ship = player.getShip();
                Coordinate impactCoordinate = getImpactCoordinate(meteorDirection, impactIndex, ship.getBoard());
                System.out.println("    Giocatore " + player.getName() + ": verifica impatto su " + impactCoordinate);
                Tile hitTile = ship.getTileAt(impactCoordinate);
                if (hitTile == null) {
                    System.out.println("      Mancato! Nessuna tessera in " + impactCoordinate);
                    continue;
                }
                System.out.println("      Colpito: " + hitTile.getType() + " a " + impactCoordinate);
                if (meteorSize == 1) {
                    resolveSmallMeteor(player, ship, hitTile, meteorDirection, impactCoordinate);
                } else {
                    resolveLargeMeteor(player, ship, hitTile, meteorDirection, impactCoordinate);
                }
                FlightPhaseManager.checkPlayerShipIntegrity(player);
                if (player.isEliminated()) {
                    System.out.println("      GIOCATORE " + player.getName() + " ELIMINATO a seguito del meteorite.");
                }
            }
            activePlayers = activePlayers.stream().filter(p -> !p.isEliminated()).collect(Collectors.toList());
            if (activePlayers.isEmpty())
                break;
        }
    }

    private void resolveSmallMeteor(PlayerController player, Ship ship, Tile hitTile, Direction meteorComesFromDir,
                                    Coordinate impactCoord) {
        Direction impactSideOnTile = meteorComesFromDir.getOpposite();
        boolean hitsExposedConnector = ship.isConnectorExposedAt(impactCoord, impactSideOnTile);
        if (!hitsExposedConnector) {
            System.out.println("      Meteorite piccolo rimbalza su lato liscio/protetto di " + hitTile.getType());
            return;
        }
        System.out.println("      Meteorite piccolo colpisce connettore esposto di " + hitTile.getType() + " sul lato "
            + impactSideOnTile);
        for (Shield shield : ship.getShields()) {
            if (shield.getProtectedSides().contains(meteorComesFromDir)) {
                if (player.chooseToUseBattery("attivare scudo per meteorite piccolo", shield)) {
                    if (ship.tryConsumeBatteryFromShipWidePool()) {
                        System.out.println("        Scudo attivato! " + hitTile.getType() + " salvata.");
                        return;
                    } else {
                        System.out.println("        Tentativo di usare scudo fallito: nessuna batteria disponibile.");
                    }
                }
            }
        }
        System.out.println("      Nessuna difesa efficace. " + hitTile.getType() + " distrutta da meteorite piccolo.");
        ship.destroyTile(impactCoord);
    }

    private void resolveLargeMeteor(PlayerController player, Ship ship, Tile hitTile, Direction meteorComesFromDir,
                                    Coordinate impactCoord) {
        boolean shotDownByCannon = false;
        for (Cannon cannon : ship.getCannons()) {
            Direction cannonFireDir = cannon.getFireDirection();
            if (cannonFireDir != meteorComesFromDir) {
                continue;
            }
            Coordinate cannonCoord = ship.getCoordinateOf(cannon);
            if (cannonCoord == null)
                continue;
            boolean aimedCorrectly = false;
            if (meteorComesFromDir == Direction.TOP || meteorComesFromDir == Direction.BOTTOM) {
                if (cannonCoord.getX() == impactCoord.getX()) {
                    aimedCorrectly = true;
                }
            } else {
                if (cannonCoord.getY() == impactCoord.getY()) {
                    if (Math.abs(cannonCoord.getX() - impactCoord.getX()) <= 1) {
                        aimedCorrectly = true;
                    }
                }
                if (cannonCoord.getX() == impactCoord.getX()) {
                    if (Math.abs(cannonCoord.getY() - impactCoord.getY()) <= 1) {
                        aimedCorrectly = true;
                    }
                }
            }
            if (aimedCorrectly) {
                if (ship.canActivateCannon(player, cannon)) {
                    System.out.println("        Grosso meteorite distrutto da cannone in " + cannonCoord);
                    shotDownByCannon = true;
                    break;
                } else {
                    System.out.println("        Cannone in " + cannonCoord
                        + " puntato correttamente ma non attivato (es. batteria per doppio).");
                }
            }
        }
        if (!shotDownByCannon) {
            System.out
                .println("      Nessun cannone efficace. " + hitTile.getType() + " distrutta da meteorite grosso.");
            ship.destroyTile(impactCoord);
        }
    }

    private Coordinate getImpactCoordinate(Direction meteorComesFromDir, int impactIndex, BoardTemplate board) {
        switch (meteorComesFromDir) {
            case TOP:
                return new Coordinate(impactIndex, 0);
            case BOTTOM:
                return new Coordinate(impactIndex, Ship.GRID_HEIGHT - 1);
            case LEFT:
                return new Coordinate(0, impactIndex);
            case RIGHT:
                return new Coordinate(Ship.GRID_WIDTH - 1, impactIndex);
            default:
                throw new IllegalArgumentException("Direzione meteorite non valida: " + meteorComesFromDir);
        }
    }
}