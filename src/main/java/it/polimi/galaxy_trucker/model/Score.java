package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.resource.CargoCube;

import java.util.List;

/**
 * Represents the score of a player's performance in the game, encapsulating various metrics such as
 * cargo points, penalties, bonuses, and final credits calculation.
 *
 * This class provides functionality to calculate the player's net flight score, manage penalties
 * or bonuses based on events that occur during gameplay, and track the overall credits before
 * and after the computation.
 */
public class Score {
    private int cargoPoints;
    private int lostComponentsPenalty;
    private int arrivalOrderBonus;
    private int beautifulShipBonus;
    private boolean shipDestroyedOrRetired;
    private boolean retiredEarly;
    private int initialCredits;
    private int finalCreditsTotal;
    private int componentsLostCount;
    private int exposedConnectorsCount;

    public Score() {
        this.cargoPoints = 0;
        this.lostComponentsPenalty = 0;
        this.arrivalOrderBonus = 0;
        this.beautifulShipBonus = 0;
        this.shipDestroyedOrRetired = false;
        this.retiredEarly = false;
        this.initialCredits = 0;
        this.finalCreditsTotal = 0;
        this.componentsLostCount = 0;
        this.exposedConnectorsCount = 0;
    }

    public int calculateFlightScore() {
        int scoreFromFlightActions = cargoPoints + arrivalOrderBonus + beautifulShipBonus - lostComponentsPenalty;
        return scoreFromFlightActions;
    }

    public int calculateFinalCredits() {
        this.finalCreditsTotal = this.initialCredits + calculateFlightScore();
        return this.finalCreditsTotal;
    }

    public int getCargoPoints() {
        return cargoPoints;
    }

    public void setCargoPointsFromValuables(List<CargoCube> cargoCubes, boolean halfPrice) {
        int points = 0;
        for (CargoCube cube : cargoCubes) {
            points += cube.getColor().getWorth();
        }
        this.cargoPoints = halfPrice ? (int) Math.ceil(points / 2.0) : points;
    }

    public void setCargoPointsRaw(int cargoPoints) {
        this.cargoPoints = cargoPoints;
    }

    public int getLostComponentsPenalty() {
        return lostComponentsPenalty;
    }

    public void setLostComponentsPenalty(int componentsLostCount) {
        this.componentsLostCount = componentsLostCount;
        this.lostComponentsPenalty = componentsLostCount * 1;
    }

    public int getArrivalOrderBonus() {
        return arrivalOrderBonus;
    }

    public void setArrivalOrderBonus(int arrivalOrderBonus) {
        this.arrivalOrderBonus = this.retiredEarly ? 0 : arrivalOrderBonus;
    }

    public int getBeautifulShipBonus() {
        return beautifulShipBonus;
    }

    public void setBeautifulShipBonus(int beautifulShipBonus) {
        this.beautifulShipBonus = this.retiredEarly ? 0 : beautifulShipBonus;
    }

    public boolean isShipDestroyedOrRetired() {
        return shipDestroyedOrRetired;
    }

    public void setShipDestroyedOrRetired(boolean shipDestroyedOrRetired) {
        this.shipDestroyedOrRetired = shipDestroyedOrRetired;
    }

    public boolean didRetireEarly() {
        return retiredEarly;
    }

    public void setRetiredEarly(boolean retiredEarly) {
        this.retiredEarly = retiredEarly;
        if (retiredEarly) {
            this.arrivalOrderBonus = 0;
            this.beautifulShipBonus = 0;
            this.shipDestroyedOrRetired = true;
        }
    }

    public int getInitialCredits() {
        return initialCredits;
    }

    public void setInitialCredits(int initialCredits) {
        this.initialCredits = initialCredits;
    }

    public int getFinalCreditsTotalCalculated() {
        return calculateFinalCredits();
    }

    public int getFinalCreditsTotalStored() {
        return finalCreditsTotal;
    }

    public int getComponentsLostCount() {
        return componentsLostCount;
    }

    public void setComponentsLostCount(int componentsLostCount) {
        this.componentsLostCount = componentsLostCount;
    }

    public int getExposedConnectorsCount() {
        return exposedConnectorsCount;
    }

    public void setExposedConnectorsCount(int exposedConnectorsCount) {
        this.exposedConnectorsCount = exposedConnectorsCount;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Score Details:\n");
        if (retiredEarly) {
            sb.append("  Player retired early.\n");
            sb.append(String.format("  Cargo Points (half price): %d\n", cargoPoints));
        } else if (shipDestroyedOrRetired) {
            sb.append("  Ship was destroyed or player eliminated.\n");
            sb.append(String.format("  Cargo Points: %d\n", cargoPoints));
        } else {
            sb.append(String.format("  Cargo Points: %d\n", cargoPoints));
            sb.append(String.format("  Arrival Order Bonus: %d\n", arrivalOrderBonus));
            sb.append(String.format("  Beautiful Ship Bonus: %d\n", beautifulShipBonus));
        }
        sb.append(
            String.format("  Lost Components Penalty: -%d (%d components)\n", lostComponentsPenalty, componentsLostCount));
        sb.append(String.format("  Net Score for this Flight: %d\n", calculateFlightScore()));
        sb.append(String.format("  Initial Credits: %d\n", initialCredits));
        sb.append(String.format("  Final Total Credits: %d\n", getFinalCreditsTotalCalculated()));
        if (exposedConnectorsCount > 0 && !retiredEarly) {
            sb.append(String.format("  Exposed Connectors (for beautiful ship context): %d\n", exposedConnectorsCount));
        }
        return sb.toString();
    }
}