package it.polimi.galaxy_trucker.model;

import it.polimi.galaxy_trucker.model.enums.CargoValue;
import it.polimi.galaxy_trucker.model.resource.CargoCube;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ScoreTest {
    private Score score;

    @BeforeEach
    void setUp() {
        score = new Score();
        score.setInitialCredits(10);
    }

    @Test
    void testInitialState() {
        assertEquals(0, score.getCargoPoints());
        assertEquals(0, score.getLostComponentsPenalty());
        assertEquals(0, score.getArrivalOrderBonus());
        assertEquals(0, score.getBeautifulShipBonus());
        assertFalse(score.isShipDestroyedOrRetired());
        assertFalse(score.didRetireEarly());
        assertEquals(10, score.getInitialCredits());
        assertEquals(0, score.getComponentsLostCount());
        assertEquals(0, score.getExposedConnectorsCount());
        assertEquals(10, score.calculateFinalCredits());
    }

    @Test
    void testSetCargoPointsFromValuables_NotHalfPrice() {
        List<CargoCube> cargo = List.of(new CargoCube(CargoValue.RED), new CargoCube(CargoValue.YELLOW));
        score.setCargoPointsFromValuables(cargo, false);
        assertEquals(7, score.getCargoPoints());
    }

    @Test
    void testSetCargoPointsFromValuables_HalfPrice() {
        List<CargoCube> cargo = List.of(new CargoCube(CargoValue.RED), new CargoCube(CargoValue.YELLOW),
            new CargoCube(CargoValue.BLUE));
        score.setCargoPointsFromValuables(cargo, true);
        assertEquals(4, score.getCargoPoints());
        List<CargoCube> cargoOdd = List.of(new CargoCube(CargoValue.YELLOW));
        score.setCargoPointsFromValuables(cargoOdd, true);
        assertEquals(2, score.getCargoPoints());
    }

    @Test
    void testSetLostComponentsPenalty() {
        score.setLostComponentsPenalty(5);
        assertEquals(5, score.getLostComponentsPenalty());
        assertEquals(5, score.getComponentsLostCount());
    }

    @Test
    void testCalculateFlightScore_Normal() {
        score.setCargoPointsRaw(10);
        score.setArrivalOrderBonus(5);
        score.setBeautifulShipBonus(2);
        score.setLostComponentsPenalty(3);
        assertEquals(10 + 5 + 2 - 3, score.calculateFlightScore());
        assertEquals(10 + (10 + 5 + 2 - 3), score.calculateFinalCredits());
    }

    @Test
    void testCalculateFlightScore_RetiredEarly() {
        score.setCargoPointsRaw(20);
        score.setArrivalOrderBonus(5);
        score.setBeautifulShipBonus(2);
        score.setLostComponentsPenalty(4);
        score.setRetiredEarly(true);
        assertTrue(score.didRetireEarly());
        assertEquals(0, score.getArrivalOrderBonus());
        assertEquals(0, score.getBeautifulShipBonus());
        List<CargoCube> cargoCubes = new ArrayList<>();
        cargoCubes.add(new CargoCube(CargoValue.RED));
        cargoCubes.add(new CargoCube(CargoValue.RED));
        score.setCargoPointsFromValuables(cargoCubes, true);
        assertEquals(4 - 4, score.calculateFlightScore());
    }

    @Test
    void testSetRetiredEarly_ResetsBonuses() {
        score.setArrivalOrderBonus(10);
        score.setBeautifulShipBonus(5);
        score.setRetiredEarly(true);
        assertEquals(0, score.getArrivalOrderBonus());
        assertEquals(0, score.getBeautifulShipBonus());
        assertTrue(score.isShipDestroyedOrRetired());
    }

    @Test
    void testToString() {
        score.setCargoPointsRaw(10);
        score.setArrivalOrderBonus(5);
        score.setBeautifulShipBonus(2);
        score.setLostComponentsPenalty(1);
        score.setExposedConnectorsCount(3);
        String s = score.toString();
        assertTrue(s.contains("Cargo Points: 10"));
        assertTrue(s.contains("Arrival Order Bonus: 5"));
        assertTrue(s.contains("Beautiful Ship Bonus: 2"));
        assertTrue(s.contains("Lost Components Penalty: -1 (1 components)"));
        assertTrue(s.contains("Net Score for this Flight: 16"));
        assertTrue(s.contains("Initial Credits: 10"));
        assertTrue(s.contains("Final Total Credits: 26"));
        assertTrue(s.contains("Exposed Connectors (for beautiful ship context): 3"));
    }
}