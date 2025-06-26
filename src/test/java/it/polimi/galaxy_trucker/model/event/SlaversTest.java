package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.enums.Direction;
import it.polimi.galaxy_trucker.model.ship.Cannon;
import it.polimi.galaxy_trucker.model.ship.Ship;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class SlaversTest {
    @Mock
    PlayerController mockPlayer;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip;
    @Mock
    GameController mockGameController;
    private MockedStatic<FlightPhaseManager> mockedStaticFlightPhaseManager;

    @BeforeEach
    void setUp() {
        when(mockPlayer.getName()).thenReturn("TestPlayerSlavers");
        when(mockPlayer.getShip()).thenReturn(mockShip);
        when(mockPlayer.getGameController()).thenReturn(mockGameController);
        lenient().when(mockManager.getGameController()).thenReturn(mockGameController);
        mockedStaticFlightPhaseManager = Mockito.mockStatic(FlightPhaseManager.class);
        mockedStaticFlightPhaseManager
            .when(() -> FlightPhaseManager.checkPlayerShipIntegrity(any(PlayerController.class)))
            .thenAnswer(invocation -> null);
    }

    @AfterEach
    void tearDown() {
        if (mockedStaticFlightPhaseManager != null) {
            mockedStaticFlightPhaseManager.close();
        }
    }

    @Test
    void constructor_ParsesDataCorrectly() {
        Map<String, Object> data = Map.of("nameImage", "slavers.png", "requiredFirepower", 7, "crewLostOnDefeat", 2,
            "creditReward", 80, "daysLost", 2);
        Slavers event = new Slavers(data);
        assertEquals("slavers.png", event.getNameImage());
    }

    @Test
    void triggerEvent_PlayerWins_TakesReward() {
        Map<String, Object> data = Map.of("nameImage", "slavers_win.png", "requiredFirepower", 5, "crewLostOnDefeat", 2,
            "creditReward", 100, "daysLost", 1);
        Slavers event = new Slavers(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockShip.getTotalHumanCrew()).thenReturn(3);
        Cannon mockCannon = mock(Cannon.class);
        when(mockShip.getCannons()).thenReturn(List.of(mockCannon));
        when(mockCannon.isDouble()).thenReturn(false);
        when(mockCannon.getActualFirepower(eq(true), any(Direction.class))).thenReturn(6.0);
        when(mockShip.hasAlienBoostingFirepower()).thenReturn(false);
        when(mockPlayer.chooseToTakeSlaverReward(anyString())).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip).addCredits(100);
        verify(mockPlayer).advancePosition(-1);
        verify(mockGameController).broadcastPlayerState(mockPlayer);
        mockedStaticFlightPhaseManager.verify(() -> FlightPhaseManager.checkPlayerShipIntegrity(mockPlayer), times(2));
    }

    @Test
    void triggerEvent_PlayerLoses_LosesCrew() {
        Map<String, Object> data = Map.of("nameImage", "slavers_lose.png", "requiredFirepower", 8, "crewLostOnDefeat",
            2, "creditReward", 100, "daysLost", 1);
        Slavers event = new Slavers(data);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(List.of(mockPlayer));
        when(mockPlayer.isEliminated()).thenReturn(false);
        when(mockShip.getTotalHumanCrew()).thenReturn(3);
        when(mockShip.getCannons()).thenReturn(Collections.emptyList());
        when(mockShip.hasAlienBoostingFirepower()).thenReturn(false);
        when(mockShip.tryRemoveCrew(2, mockPlayer)).thenReturn(true);
        event.triggerEvent(List.of(mockPlayer), mockManager);
        verify(mockShip, never()).addCredits(anyInt());
        verify(mockShip).tryRemoveCrew(2, mockPlayer);
        verify(mockGameController).broadcastPlayerState(mockPlayer);
        mockedStaticFlightPhaseManager.verify(() -> FlightPhaseManager.checkPlayerShipIntegrity(mockPlayer), times(2));
    }
}