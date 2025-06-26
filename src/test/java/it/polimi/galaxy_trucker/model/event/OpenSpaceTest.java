package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.FlightPhaseManager;
import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.controller.PlayerController;
import it.polimi.galaxy_trucker.model.ship.Engine;
import it.polimi.galaxy_trucker.model.ship.Ship;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.stubbing.Answer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class OpenSpaceTest {
    @Mock
    PlayerController mockPlayer1;
    @Mock
    PlayerController mockPlayer2;
    @Mock
    FlightPhaseManager mockManager;
    @Mock
    Ship mockShip1;
    @Mock
    Ship mockShip2;
    @Mock
    GameController mockGameController;
    private MockedStatic<FlightPhaseManager> mockedStaticFlightPhaseManager;

    @BeforeEach
    void setUp() {
        when(mockPlayer1.getName()).thenReturn("P1");
        when(mockPlayer2.getName()).thenReturn("P2");
        when(mockManager.getGameController()).thenReturn(mockGameController);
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
    void constructor_ParsesNameImage() {
        Map<String, Object> data = new HashMap<>();
        data.put("nameImage", "test_open_space.png");
        OpenSpace event = new OpenSpace(data);
        assertEquals("test_open_space.png", event.getNameImage());
    }

    @Test
    void triggerEvent_CallsPlayerAdvanceAndBatteryChoice() {
        when(mockPlayer1.isEliminated()).thenReturn(false);
        when(mockPlayer1.getShip()).thenReturn(mockShip1);
        when(mockShip1.getEngines()).thenReturn(new ArrayList<>());
        when(mockShip1.hasAlienBoostingThrust()).thenReturn(false);
        when(mockPlayer1.getGameController()).thenReturn(mockGameController);
        when(mockPlayer2.isEliminated()).thenReturn(false);
        when(mockPlayer2.getShip()).thenReturn(mockShip2);
        Engine mockEngineP2 = mock(Engine.class);
        when(mockEngineP2.isDouble()).thenReturn(true);
        when(mockEngineP2.getImage()).thenReturn("p2_engine.png");
        when(mockEngineP2.getActualThrust(true)).thenReturn(2);
        when(mockEngineP2.getActualThrust(false)).thenReturn(1);
        when(mockShip2.getEngines()).thenReturn(List.of(mockEngineP2));
        when(mockPlayer2.chooseToUseBattery(contains("attivare motore doppio"), eq(mockEngineP2))).thenReturn(true);
        when(mockShip2.tryConsumeBatteryFromShipWidePool()).thenReturn(true);
        when(mockShip2.hasAlienBoostingThrust()).thenReturn(true);
        when(mockPlayer2.getGameController()).thenReturn(mockGameController);
        List<PlayerController> players = List.of(mockPlayer1, mockPlayer2);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(players);
        Map<String, Object> data = Map.of("nameImage", "os1");
        OpenSpace event = new OpenSpace(data);
        event.triggerEvent(players, mockManager);
        verify(mockPlayer1).advancePosition(0);
        verify(mockPlayer2).advancePosition(4);
        verify(mockPlayer2).chooseToUseBattery(contains("attivare motore doppio"), eq(mockEngineP2));
        verify(mockShip2).tryConsumeBatteryFromShipWidePool();
        verify(mockGameController).broadcastPlayerState(mockPlayer1);
        verify(mockGameController).broadcastPlayerState(mockPlayer2);
        mockedStaticFlightPhaseManager.verify(() -> FlightPhaseManager.checkPlayerShipIntegrity(mockPlayer1), times(1));
        mockedStaticFlightPhaseManager.verify(() -> FlightPhaseManager.checkPlayerShipIntegrity(mockPlayer2), times(1));
    }

    @Test
    void triggerEvent_PlayerWithZeroThrustAndEngines_IsEliminated() {
        Map<String, Object> data = Map.of("nameImage", "os_elim");
        OpenSpace event = new OpenSpace(data);
        Engine existingEngine = mock(Engine.class);
        when(existingEngine.isDouble()).thenReturn(false);
        when(existingEngine.getActualThrust(false)).thenReturn(0);
        when(existingEngine.getImage()).thenReturn("faulty_engine.png");
        when(mockPlayer1.isEliminated()).thenReturn(false);
        doAnswer(new Answer<Void>() {
            private boolean eliminatedState = false;

            @Override
            public Void answer(InvocationOnMock invocation) throws Throwable {
                eliminatedState = invocation.getArgument(0);
                when(mockPlayer1.isEliminated()).thenAnswer(i -> eliminatedState);
                return null;
            }
        }).when(mockPlayer1).setEliminated(anyBoolean());
        when(mockPlayer1.getShip()).thenReturn(mockShip1);
        when(mockShip1.getEngines()).thenReturn(List.of(existingEngine));
        when(mockPlayer1.chooseToUseBattery(anyString(), any(Engine.class))).thenReturn(false);
        when(mockShip1.hasAlienBoostingThrust()).thenReturn(false);
        when(mockPlayer1.getGameController()).thenReturn(mockGameController);
        List<PlayerController> players = List.of(mockPlayer1);
        when(mockManager.getPlayersByFlightOrder()).thenReturn(players);
        event.triggerEvent(players, mockManager);
        verify(mockPlayer1).setEliminated(true);
        verify(mockPlayer1, never()).advancePosition(anyInt());
        mockedStaticFlightPhaseManager.verify(() -> FlightPhaseManager.checkPlayerShipIntegrity(mockPlayer1));
        verify(mockGameController).broadcastPlayerState(mockPlayer1);
    }
}