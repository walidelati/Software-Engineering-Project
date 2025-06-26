package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Shield;
import it.polimi.galaxy_trucker.model.ship.Ship;
import it.polimi.galaxy_trucker.model.ship.Tile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Represents the "Pirates" event in the game. This event challenges players with a pirate encounter
 * requiring a specified firepower to overcome. The event includes rewards for success and penalties for failure.
 *
 * The event dictates interactions between the players' ships and the pirates through combat mechanics.
 * Players may earn rewards for defeating the pirates but face potential damage to their ships if unsuccessful.
 */
public class Pirates extends Event {
    private final int requiredFirepower;
    private final int creditsRewardOnWin;
    private final int daysLostOnWin;
    private final List<EnemyCannonade> enemyCannonadesOnLossList;

    public Pirates(Map<String, Object> data) {
        super(data);
        this.requiredFirepower = ((Number) data.getOrDefault("requiredFirepower", 0)).intValue();
        this.creditsRewardOnWin = ((Number) data.getOrDefault("creditRewardOnWin",
            data.getOrDefault("creditReward", 0))).intValue();
        this.daysLostOnWin = ((Number) data.getOrDefault("daysLostOnWin", data.getOrDefault("daysLostOnWin", 0)))
            .intValue();
        this.enemyCannonadesOnLossList = new ArrayList<>();
        List<Map<String, Object>> cannonadesData = (List<Map<String, Object>>) data.get("enemyCannonadesOnLoss");
        if (cannonadesData != null) {
            for (Map<String, Object> cannonadeEntry : cannonadesData) {
                this.enemyCannonadesOnLossList.add(new EnemyCannonade(cannonadeEntry));
            }
        }
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Pirati! Potenza richiesta: " + requiredFirepower);
        List<PlayerController> playersInOrder = manager.getPlayersByFlightOrder();
        boolean piratesDefeatedByAnyPlayer = false;
        for (PlayerController player : playersInOrder) {
            if (player.isEliminated() || piratesDefeatedByAnyPlayer) {
                continue;
            }
            Ship ship = player.getShip();
            System.out.println("  " + player.getName() + " affronta i pirati...");
            double playerFirepower = computeCannonPower(player, manager.getMode());
            System.out.println("    Potenza di fuoco di " + player.getName() + ": " + playerFirepower);
            if (playerFirepower > requiredFirepower) {
                System.out.println("    " + player.getName() + " ha sconfitto i pirati!");
                piratesDefeatedByAnyPlayer = true;
                if (player.chooseToTakePirateReward("Pirati sconfitti! Vuoi " + creditsRewardOnWin
                    + " crediti (perdendo " + daysLostOnWin + " giorni di volo)?")) {
                    ship.addCredits(creditsRewardOnWin);
                    if (daysLostOnWin > 0) {
                        player.advancePosition(-daysLostOnWin);
                    }
                    System.out.println("      Ricompensa presa: +" + creditsRewardOnWin + " crediti, -" + daysLostOnWin
                        + " giorni.");
                } else {
                    System.out.println("      Ricompensa rifiutata. I pirati sono comunque sconfitti.");
                }
            } else if (playerFirepower == requiredFirepower) {
                System.out
                    .println("    " + player.getName() + " pareggia con i pirati. I pirati continuano l'attacco.");
            } else {
                System.out.println("    " + player.getName() + " è stato sconfitto dai pirati! Subisce fuoco nemico.");
                applyEnemyFire(player, ship, manager);
            }
            FlightPhaseManager.checkPlayerShipIntegrity(player);
            manager.getGameController().broadcastPlayerState(player);
        }
        if (!piratesDefeatedByAnyPlayer && !playersInOrder.stream().allMatch(PlayerController::isEliminated)) {
            System.out.println("  I pirati non sono stati sconfitti da nessun giocatore attivo.");
        }
    }

    private double computeCannonPower(PlayerController player, GameMode gameMode) {
        Ship ship = player.getShip();
        double totalFirepower = 0;
        Direction shipFront = Direction.TOP;
        for (Cannon cannon : ship.getCannons()) {
            boolean useBatteryForDouble = false;
            if (cannon.isDouble()) {
                if (player.chooseToUseBattery("attivare cannone doppio contro Pirati", cannon)) {
                    useBatteryForDouble = true;
                }
            }
            boolean actuallyPowered = useBatteryForDouble && ship.tryConsumeBatteryFromShipWidePool();
            totalFirepower += cannon.getActualFirepower(actuallyPowered, shipFront);
        }
        if (ship.hasAlienBoostingFirepower() && totalFirepower > 0) {
            totalFirepower += 2;
        }
        return totalFirepower;
    }

    private void applyEnemyFire(PlayerController player, Ship ship, FlightPhaseManager manager) {
        System.out.println("      Subisce serie di colpi dai Pirati...");
        if (enemyCannonadesOnLossList.isEmpty()) {
            System.out.println("        Nessuna specifica di cannonata nemica definita per questa carta Pirati.");
            return;
        }
        for (EnemyCannonade cannonade : enemyCannonadesOnLossList) {
            if (player.isEliminated())
                break;
            int bound = cannonade.direction.isVertical() ? Ship.GRID_WIDTH : Ship.GRID_HEIGHT;
            int impactIndex = manager.rollForCombatImpact(bound);
            Coordinate impactCoordinate = getImpactCoordinate(cannonade.direction, impactIndex, ship.getBoard());
            System.out.println("        Colpo pirata (danno " + cannonade.damageValue + ") da " + cannonade.direction
                + " sulla linea " + impactIndex + " (coord: " + impactCoordinate + ")");
            Tile hitTile = ship.getTileAt(impactCoordinate);
            if (hitTile == null) {
                System.out.println("          Mancato! Nessuna tessera in " + impactCoordinate);
                continue;
            }
            System.out.println("          Colpito: " + hitTile.getType() + " a " + impactCoordinate);
            boolean defended = false;
            if (cannonade.damageValue <= 3) {
                for (Shield shield : ship.getShields()) {
                    if (shield.getProtectedSides().contains(cannonade.direction)) {
                        if (player.chooseToUseBattery("attivare scudo per cannonata pirata", shield)) {
                            if (ship.tryConsumeBatteryFromShipWidePool()) {
                                System.out.println("            Scudo attivato! Componente salvato.");
                                defended = true;
                                break;
                            } else {
                                System.out.println("            Tentativo di usare scudo fallito: nessuna batteria.");
                            }
                        }
                    }
                }
            } else {
                System.out.println("          Cannonata pesante: nessuna difesa possibile.");
            }
            if (!defended) {
                System.out.println("          Nessuna difesa efficace. " + hitTile.getType() + " distrutta.");
                ship.destroyTile(impactCoordinate);
                FlightPhaseManager.checkPlayerShipIntegrity(player);
            }
        }
    }

    private Coordinate getImpactCoordinate(Direction shotComesFromDir, int impactIndex, BoardTemplate board) {
        switch (shotComesFromDir) {
            case TOP:
                return new Coordinate(impactIndex, 0);
            case BOTTOM:
                return new Coordinate(impactIndex, Ship.GRID_HEIGHT - 1);
            case LEFT:
                return new Coordinate(0, impactIndex);
            case RIGHT:
                return new Coordinate(Ship.GRID_WIDTH - 1, impactIndex);
            default:
                throw new IllegalArgumentException("Direzione tiro non valida: " + shotComesFromDir);
        }
    }

    private static class EnemyCannonade {
        final int damageValue;
        final Direction direction;

        EnemyCannonade(Map<String, Object> data) {
            this.damageValue = ((Number) data.getOrDefault("damageValue", 3)).intValue();
            this.direction = Direction.valueOf(((String) data.getOrDefault("direction", "TOP")).toUpperCase());
        }
    }
}