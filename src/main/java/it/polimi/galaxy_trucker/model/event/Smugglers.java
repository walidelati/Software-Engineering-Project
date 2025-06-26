package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.enums.GameMode;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Ship;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Represents a specific event with a combat encounter involving smugglers. The event involves
 * players potentially battling the smugglers based on their ship's firepower. A victory results
 * in a reward, while a loss leads to penalties in cargo loss or other consequences.
 *
 * Smugglers events involve dynamic decision-making and interactions, relying on players' strategies
 * to determine the outcome. Throughout the event, individual player actions and ship capabilities
 * influence the resolution.
 */
public class Smugglers extends Event {
    private final int requiredFirepower;
    private final int cargoLostOnDefeat;
    private final List<CargoValue> cargoRewardOnWin;
    private final int daysLostOnWin;

    public Smugglers(Map<String, Object> data) {
        super(data);
        this.requiredFirepower = ((Number) data.getOrDefault("requiredFirepower", 0)).intValue();
        this.cargoLostOnDefeat = ((Number) data.getOrDefault("cargoLostOnDefeat", 0)).intValue();
        this.daysLostOnWin = ((Number) data.getOrDefault("daysLostOnWin", data.getOrDefault("daysLost", 0))).intValue();
        Object rewardObj = data.get("cargoRewardOnWin");
        if (rewardObj == null) {
            rewardObj = data.get("cargoReward");
        }
        this.cargoRewardOnWin = new ArrayList<>();
        if (rewardObj instanceof List) {
            List<String> rewardStrings = (List<String>) rewardObj;
            for (String s : rewardStrings) {
                try {
                    cargoRewardOnWin.add(CargoValue.valueOf(s.toUpperCase()));
                } catch (IllegalArgumentException e) {
                    System.err.println(
                        "Valore cargo non valido in Smugglers JSON: " + s + " per evento " + getNameImage());
                }
            }
        } else if (rewardObj != null) {
            System.err.println("Formato cargoRewardOnWin/cargoReward non valido in Smugglers JSON per evento "
                + getNameImage() + ": " + rewardObj);
        }
    }

    @Override
    public void triggerEvent(List<PlayerController> players, FlightPhaseManager manager) {
        System.out.println(
            "Evento: Contrabbandieri! Potenza richiesta: " + requiredFirepower + " (" + getNameImage() + ")");
        List<PlayerController> playersInOrder = manager.getPlayersByFlightOrder();
        boolean smugglersDefeated = false;
        for (PlayerController player : playersInOrder) {
            if (player.isEliminated() || smugglersDefeated) {
                continue;
            }
            Ship ship = player.getShip();
            System.out.println("  " + player.getName() + " affronta i contrabbandieri...");
            double playerFirepower = computeCannonPower(player, manager.getMode());
            System.out.println(
                "    Potenza di fuoco di " + player.getName() + ": " + String.format("%.1f", playerFirepower));
            if (playerFirepower > requiredFirepower) {
                System.out.println("    " + player.getName() + " ha sconfitto i contrabbandieri!");
                smugglersDefeated = true;
                if (player.chooseToTakeSmugglerReward(
                    "Contrabbandieri sconfitti! Vuoi prendere il carico: " + cargoRewardOnWin
                        + (daysLostOnWin > 0 ? " (perdendo " + daysLostOnWin + " giorni di volo)?" : "?"))) {
                    if (!cargoRewardOnWin.isEmpty()) {
                        if (ship.hasSpaceForCargo(cargoRewardOnWin)) {
                            for (CargoValue cv : cargoRewardOnWin) {
                                ship.addCargo(cv);
                            }
                            System.out.println("      Merci caricate: " + cargoRewardOnWin);
                        } else {
                            System.out.println("      " + player.getName()
                                + " non ha abbastanza spazio per tutte le merci: " + cargoRewardOnWin);
                        }
                    }
                    if (daysLostOnWin > 0) {
                        player.advancePosition(-daysLostOnWin);
                        System.out.println("      Giorni di volo persi: " + daysLostOnWin);
                    }
                } else {
                    System.out.println("      Ricompensa rifiutata. I contrabbandieri sono comunque sconfitti.");
                }
            } else if (playerFirepower == requiredFirepower) {
                System.out.println("    " + player.getName()
                    + " pareggia con i contrabbandieri. I contrabbandieri continuano l'attacco.");
            } else {
                System.out.println("    " + player.getName() + " è stato sconfitto dai contrabbandieri! Perde "
                    + cargoLostOnDefeat + " dei suoi carichi più preziosi (o batterie).");
                int cargoActuallyLost = ship.removeHighestValueCargo(cargoLostOnDefeat);
                int shortfall = cargoLostOnDefeat - cargoActuallyLost;
                if (shortfall > 0) {
                    System.out.println("      Non abbastanza merci perse (" + cargoActuallyLost + "/"
                        + cargoLostOnDefeat + "). Deve perdere " + shortfall + " batterie.");
                    int batteriesLostCount = 0;
                    for (int i = 0; i < shortfall; i++) {
                        if (ship.tryConsumeBatteryFromShipWidePool()) {
                            batteriesLostCount++;
                        } else {
                            System.out.println("        Nessuna batteria disponibile da perdere.");
                            break;
                        }
                    }
                    if (batteriesLostCount > 0) {
                        System.out.println("      Perse " + batteriesLostCount + " batterie come compensazione.");
                    }
                }
            }
            FlightPhaseManager.checkPlayerShipIntegrity(player);
            if (manager.getGameController() != null) {
                manager.getGameController().broadcastPlayerState(player);
            }
        }
        if (!smugglersDefeated && !playersInOrder.stream().allMatch(PlayerController::isEliminated)) {
            System.out.println("  I contrabbandieri non sono stati sconfitti da nessun giocatore attivo.");
        }
    }

    private double computeCannonPower(PlayerController player, GameMode gameMode) {
        Ship ship = player.getShip();
        double totalFirepower = 0;
        Direction shipFront = Direction.TOP;
        for (Cannon cannon : ship.getCannons()) {
            boolean useBatteryForDouble = false;
            if (cannon.isDouble()) {
                if (player.chooseToUseBattery(
                    "attivare cannone doppio contro Contrabbandieri (" + cannon.getImage() + ")", cannon)) {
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
}