package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.BoardTemplate;
import it.polimi.galaxy_trucker.model.Coordinate;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.ship.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Represents a WarZone event during the game, involving specific strategic game mechanics.
 * This event challenges players by assessing their ship's crew, engine power, and cannon strength
 * through cannonade attacks based on pre-defined conditions.
 *
 * The class extends the Event base class, leveraging its structure and functionality while
 * implementing custom behavior specific to the WarZone scenario.
 */
public class WarZone extends Event {
    private final int leastCrewLosesDays;
    private final int leastEnginePowerLosesCrew;
    private final List<WarZoneCannonade> cannonadesForLeastFirepower;

    public WarZone(Map<String, Object> data) {
        super(data);
        this.leastCrewLosesDays = ((Number) data.getOrDefault("leastCrewLosesDays", 3)).intValue();
        this.leastEnginePowerLosesCrew = ((Number) data.getOrDefault("leastEnginePowerLosesCrew", 2)).intValue();
        this.cannonadesForLeastFirepower = new ArrayList<>();
        Object cannonadesObj = data.get("leastFirepowerSuffersCannonades");
        if (cannonadesObj instanceof List) {
            List<Map<String, Object>> cannonadesData = (List<Map<String, Object>>) cannonadesObj;
            for (Map<String, Object> cannonadeEntry : cannonadesData) {
                try {
                    this.cannonadesForLeastFirepower.add(WarZoneCannonade.fromMap(cannonadeEntry));
                } catch (IllegalArgumentException e) {
                    System.err.println("Errore nel parsing di una cannonata per WarZone " + getNameImage() + ": "
                        + cannonadeEntry + " -> " + e.getMessage());
                }
            }
        }
        if (this.cannonadesForLeastFirepower.isEmpty()) {
            System.err.println("Attenzione: Nessun dato per le cannonate trovato per WarZone " + getNameImage()
                + ". Uso default: 1 leggera e 1 pesante da DIETRO (BOTTOM).");
            this.cannonadesForLeastFirepower.add(new WarZoneCannonade(true, Direction.BOTTOM));
            this.cannonadesForLeastFirepower.add(new WarZoneCannonade(false, Direction.BOTTOM));
        }
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println("Evento: Zona di Guerra! (" + getNameImage() + ")");
        List<PlayerController> activePlayersInitial = players.stream().filter(p -> !p.isEliminated())
            .collect(Collectors.toList());
        if (activePlayersInitial.isEmpty()) {
            System.out.println("  Nessun giocatore attivo per la Zona di Guerra.");
            return;
        }
        System.out.println("  Valutazione: Equipaggio Minore");
        List<PlayerController> playersSortedForCrew = manager
            .getPlayersByFlightOrder(new ArrayList<>(activePlayersInitial));
        PlayerController leastCrewPlayer = getWeakestPlayerByCriterion(playersSortedForCrew,
            p -> p.getShip().getTotalCrew());
        if (leastCrewPlayer != null) {
            System.out.println(
                "    " + leastCrewPlayer.getName() + " (equipaggio: " + leastCrewPlayer.getShip().getTotalCrew()
                    + ") ha meno equipaggio: perde " + this.leastCrewLosesDays + " giorni di volo.");
            leastCrewPlayer.advancePosition(-this.leastCrewLosesDays);
            FlightPhaseManager.checkPlayerShipIntegrity(leastCrewPlayer);
            if (manager.getGameController() != null)
                manager.getGameController().broadcastPlayerState(leastCrewPlayer);
        } else {
            System.out.println(
                "    Nessun giocatore valido per penalità equipaggio (o tutti eliminati/pari merito irrisolvibile).");
        }
        List<PlayerController> activePlayersAfterCrewPenalty = players.stream().filter(p -> !p.isEliminated())
            .collect(Collectors.toList());
        if (activePlayersAfterCrewPenalty.isEmpty())
            return;
        System.out.println("\n  Valutazione: Potenza Motrice Minore");
        Map<PlayerController, Integer> enginePowers = new HashMap<>();
        List<PlayerController> playersSortedForEngines = manager
            .getPlayersByFlightOrder(new ArrayList<>(activePlayersAfterCrewPenalty));
        for (PlayerController p : playersSortedForEngines) {
            if (p.isEliminated())
                continue;
            enginePowers.put(p, computeEnginePower(p, manager.getMode()));
            System.out.println("    " + p.getName() + " dichiara potenza motori: " + enginePowers.get(p));
        }
        PlayerController leastEnginePowerPlayer = getWeakestPlayerByMapValue(playersSortedForEngines, enginePowers);
        if (leastEnginePowerPlayer != null) {
            System.out.println("    " + leastEnginePowerPlayer.getName() + " (motori: "
                + enginePowers.get(leastEnginePowerPlayer) + ") ha meno potenza motrice: perde "
                + this.leastEnginePowerLosesCrew + " membri dell'equipaggio.");
            boolean removed = leastEnginePowerPlayer.getShip().tryRemoveCrew(this.leastEnginePowerLosesCrew,
                leastEnginePowerPlayer);
            if (!removed) {
                System.out.println(
                    "      " + leastEnginePowerPlayer.getName() + " non aveva abbastanza equipaggio da perdere.");
            }
            FlightPhaseManager.checkPlayerShipIntegrity(leastEnginePowerPlayer);
            if (manager.getGameController() != null)
                manager.getGameController().broadcastPlayerState(leastEnginePowerPlayer);
        } else {
            System.out.println("    Nessun giocatore valido per penalità motori.");
        }
        List<PlayerController> activePlayersAfterEnginePenalty = players.stream().filter(p -> !p.isEliminated())
            .collect(Collectors.toList());
        if (activePlayersAfterEnginePenalty.isEmpty())
            return;
        System.out.println("\n  Valutazione: Potenza di Fuoco Minore");
        Map<PlayerController, Double> firePowers = new HashMap<>();
        List<PlayerController> playersSortedForCannons = manager
            .getPlayersByFlightOrder(new ArrayList<>(activePlayersAfterEnginePenalty));
        for (PlayerController p : playersSortedForCannons) {
            if (p.isEliminated())
                continue;
            firePowers.put(p, computeCannonPower(p, manager.getMode()));
            System.out.println(
                "    " + p.getName() + " dichiara potenza di fuoco: " + String.format("%.1f", firePowers.get(p)));
        }
        PlayerController leastFirepowerPlayer = getWeakestPlayerByMapValueDouble(playersSortedForCannons, firePowers);
        if (leastFirepowerPlayer != null) {
            System.out.println("    " + leastFirepowerPlayer.getName() + " (fuoco: "
                + String.format("%.1f", firePowers.get(leastFirepowerPlayer))
                + ") ha meno potenza di fuoco: subisce cannonate.");
            Ship targetShip = leastFirepowerPlayer.getShip();
            for (WarZoneCannonade cannonade : this.cannonadesForLeastFirepower) {
                if (leastFirepowerPlayer.isEliminated())
                    break;
                System.out.println("      Subisce: " + cannonade);
                handleCannonade(leastFirepowerPlayer, targetShip, manager, cannonade.direction, cannonade.isLight);
                FlightPhaseManager.checkPlayerShipIntegrity(leastFirepowerPlayer);
            }
            if (manager.getGameController() != null)
                manager.getGameController().broadcastPlayerState(leastFirepowerPlayer);
        } else {
            System.out.println("    Nessun giocatore valido per penalità cannoni.");
        }
    }

    private PlayerController getWeakestPlayerByCriterion(List<PlayerController> sortedActivePlayers,
                                                         java.util.function.ToIntFunction<PlayerController> criterionExtractor) {
        if (sortedActivePlayers.isEmpty())
            return null;
        PlayerController weakestSoFar = null;
        int weakestValue = Integer.MAX_VALUE;
        for (PlayerController p : sortedActivePlayers) {
            if (p.isEliminated())
                continue;
            int currentValue = criterionExtractor.applyAsInt(p);
            if (currentValue < weakestValue) {
                weakestValue = currentValue;
                weakestSoFar = p;
            }
        }
        return weakestSoFar;
    }

    private PlayerController getWeakestPlayerByMapValue(List<PlayerController> sortedActivePlayers,
                                                        Map<PlayerController, Integer> values) {
        if (sortedActivePlayers.isEmpty())
            return null;
        PlayerController weakestSoFar = null;
        int weakestValue = Integer.MAX_VALUE;
        for (PlayerController p : sortedActivePlayers) {
            if (p.isEliminated() || !values.containsKey(p))
                continue;
            int currentValue = values.get(p);
            if (currentValue < weakestValue) {
                weakestValue = currentValue;
                weakestSoFar = p;
            }
        }
        return weakestSoFar;
    }

    private PlayerController getWeakestPlayerByMapValueDouble(List<PlayerController> sortedActivePlayers,
                                                              Map<PlayerController, Double> values) {
        if (sortedActivePlayers.isEmpty())
            return null;
        PlayerController weakestSoFar = null;
        double weakestValue = Double.MAX_VALUE;
        for (PlayerController p : sortedActivePlayers) {
            if (p.isEliminated() || !values.containsKey(p))
                continue;
            double currentValue = values.get(p);
            if (currentValue < weakestValue) {
                weakestValue = currentValue;
                weakestSoFar = p;
            }
        }
        return weakestSoFar;
    }

    private int computeEnginePower(PlayerController player, GameMode gameMode) {
        Ship ship = player.getShip();
        int totalThrust = 0;
        for (Engine engine : ship.getEngines()) {
            boolean useBatteryForDouble = false;
            if (engine.isDouble()) {
                if (player.chooseToUseBattery("attivare motore doppio (" + engine.getImage() + ") in Zona di Guerra?",
                    engine)) {
                    useBatteryForDouble = true;
                }
            }
            boolean actuallyPowered = useBatteryForDouble && ship.tryConsumeBatteryFromShipWidePool();
            totalThrust += engine.getActualThrust(actuallyPowered);
        }
        if (ship.hasAlienBoostingThrust() && totalThrust > 0) {
            totalThrust += 2;
        }
        return totalThrust;
    }

    private double computeCannonPower(PlayerController player, GameMode gameMode) {
        Ship ship = player.getShip();
        double totalFirepower = 0;
        Direction shipFront = Direction.TOP;
        for (Cannon cannon : ship.getCannons()) {
            boolean useBatteryForDouble = false;
            if (cannon.isDouble()) {
                if (player.chooseToUseBattery("attivare cannone doppio (" + cannon.getImage() + ") in Zona di Guerra?",
                    cannon)) {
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

    private void handleCannonade(PlayerController player, Ship ship, FlightPhaseManager manager,
                                 Direction shotComesFromDir, boolean isLight) {
        int bound = shotComesFromDir.isVertical() ? Ship.GRID_WIDTH : Ship.GRID_HEIGHT;
        int impactIndex = manager.rollForCombatImpact(bound);
        BoardTemplate shipBoard = ship.getBoard();
        if (shipBoard == null) {
            System.err.println(
                "Errore: BoardTemplate nullo per la nave di " + player.getName() + " durante la cannonata.");
            return;
        }
        Coordinate impactCoordinate = getImpactCoordinate(shotComesFromDir, impactIndex, shipBoard);
        System.out.println(
            "      Cannonata diretta a " + impactCoordinate + " (colonna/riga effettiva " + impactIndex + ")");
        Tile hitTile = ship.getTileAt(impactCoordinate);
        if (hitTile == null) {
            System.out.println("        Mancato! Nessun componente in " + impactCoordinate);
            return;
        }
        System.out.println("        Colpito: " + hitTile.getType() + " a " + impactCoordinate);
        boolean defended = false;
        if (isLight) {
            for (Shield shield : ship.getShields()) {
                if (shield.getProtectedSides().contains(shotComesFromDir)) {
                    if (player.chooseToUseBattery("attivare scudo (" + shield.getImage() + ") per cannonata leggera da "
                        + shotComesFromDir + "?", shield)) {
                        if (ship.tryConsumeBatteryFromShipWidePool()) {
                            System.out.println("          Scudo attivato! Componente salvato.");
                            defended = true;
                            break;
                        } else {
                            System.out.println(
                                "          Tentativo di usare scudo fallito: nessuna batteria disponibile.");
                        }
                    }
                }
            }
        } else {
            System.out.println("        Cannonata pesante: nessuna difesa possibile contro questo tipo di colpo.");
        }
        if (!defended) {
            System.out.println("        Nessuna difesa efficace. " + hitTile.getType() + " distrutta.");
            ship.destroyTile(impactCoordinate);
        }
    }

    private Coordinate getImpactCoordinate(Direction shotComesFromDir, int impactIndexOnThatEdge, BoardTemplate board) {
        int x = 0, y = 0;
        int gridEffectiveWidth = Ship.GRID_WIDTH;
        int gridEffectiveHeight = Ship.GRID_HEIGHT;
        switch (shotComesFromDir) {
            case TOP:
                x = impactIndexOnThatEdge;
                y = 0;
                break;
            case BOTTOM:
                x = impactIndexOnThatEdge;
                y = gridEffectiveHeight - 1;
                break;
            case LEFT:
                x = 0;
                y = impactIndexOnThatEdge;
                break;
            case RIGHT:
                x = gridEffectiveWidth - 1;
                y = impactIndexOnThatEdge;
                break;
            default:
                throw new IllegalArgumentException("Direzione tiro non valida: " + shotComesFromDir);
        }
        if (shotComesFromDir.isVertical() && x >= gridEffectiveWidth)
            x = gridEffectiveWidth - 1;
        if (shotComesFromDir.isHorizontal() && y >= gridEffectiveHeight)
            y = gridEffectiveHeight - 1;
        x = Math.max(0, x);
        y = Math.max(0, y);
        return new Coordinate(x, y);
    }

    private static class WarZoneCannonade {
        final boolean isLight;
        final Direction direction;

        WarZoneCannonade(boolean isLight, Direction direction) {
            this.isLight = isLight;
            this.direction = direction;
        }

        static WarZoneCannonade fromMap(Map<String, Object> map) {
            String typeStr = ((String) map.getOrDefault("type", "light")).toLowerCase();
            Direction dir = Direction.valueOf(((String) map.getOrDefault("direction", "BOTTOM")).toUpperCase());
            return new WarZoneCannonade(typeStr.equals("light"), dir);
        }

        @Override
        public String toString() {
            return (isLight ? "Light" : "Heavy") + " cannonade from " + direction;
        }
    }
}