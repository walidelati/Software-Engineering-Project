package it.polimi.galaxy_trucker.model.event;

import it.polimi.galaxy_trucker.controller.GameController;
import it.polimi.galaxy_trucker.model.enums.GameMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages the event deck for the game, including the preparation,
 * organization, and distribution of events based on the selected
 * game mode and number of players. Handles the creation of event
 * piles and the final event deck used during gameplay.
 */
public class EventDeckManager {
    private final GameMode mode;
    private final List<Event> allAvailableEventsForGame;
    private final List<Event> pile1;
    private final List<Event> pile2;
    private final List<Event> pile3;
    private final List<Event> pile4_unknown;
    private final LinkedList<Event> finalDeck;
    private boolean finalized = false;
    private GameController gameController;

    public EventDeckManager(GameMode mode, int numberOfPlayers, List<Event> allEventsFromFactory,
                            GameController gameController) {
        this.mode = mode;
        this.allAvailableEventsForGame = new ArrayList<>(allEventsFromFactory);
        this.pile1 = new ArrayList<>();
        this.pile2 = new ArrayList<>();
        this.pile3 = new ArrayList<>();
        this.pile4_unknown = new ArrayList<>();
        this.finalDeck = new LinkedList<>();
        this.gameController = gameController;
        preparePiles();
    }

    public GameController getGameController() {
        return gameController;
    }

    private void preparePiles() {
        Collections.shuffle(allAvailableEventsForGame);
        if (mode == GameMode.TEST_FLIGHT) {
            finalDeck.addAll(allAvailableEventsForGame);
            Collections.shuffle(finalDeck);
            finalized = true;
            return;
        } else if (mode == GameMode.LEVEL_2) {
            List<Event> level1Events = allAvailableEventsForGame.stream()
                .filter(e -> "TEST_FLIGHT".equals(getEventTypeFromAdventureJson(e))).collect(Collectors.toList());
            List<Event> level2Events = allAvailableEventsForGame.stream()
                .filter(e -> "LEVEL_2".equals(getEventTypeFromAdventureJson(e))).collect(Collectors.toList());
            Collections.shuffle(level1Events);
            Collections.shuffle(level2Events);
            fillPile(pile1, level2Events, 1, level1Events, 2);
            fillPile(pile2, level2Events, 1, level1Events, 2);
            fillPile(pile3, level2Events, 1, level1Events, 2);
            fillPile(pile4_unknown, level2Events, 1, level1Events, 2);
            Collections.shuffle(pile1);
            Collections.shuffle(pile2);
            Collections.shuffle(pile3);
            Collections.shuffle(pile4_unknown);
            System.out.println("[EventDeckManager] Level II Piles Prepared: ");
            System.out.println("  Pile 1 (Pred): " + pile1.size() + " cards ("
                + pile1.stream().map(e -> e.getClass().getSimpleName()).collect(Collectors.joining(", ")) + ")");
            System.out.println("  Pile 2 (Pred): " + pile2.size() + " cards ("
                + pile2.stream().map(e -> e.getClass().getSimpleName()).collect(Collectors.joining(", ")) + ")");
            System.out.println("  Pile 3 (Pred): " + pile3.size() + " cards ("
                + pile3.stream().map(e -> e.getClass().getSimpleName()).collect(Collectors.joining(", ")) + ")");
            System.out.println("  Pile 4 (Unkn): " + pile4_unknown.size() + " cards ("
                + pile4_unknown.stream().map(e -> e.getClass().getSimpleName()).collect(Collectors.joining(", "))
                + ")");
        }
    }

    private String getEventTypeFromAdventureJson(Event event) {
        if (event instanceof Stardust || event instanceof Epidemic || event instanceof Sabotage
            || event instanceof Slavers || event instanceof CommodityShortage) {
            return "LEVEL_2";
        }
        if (event.getNameImage().contains("_II_"))
            return "LEVEL_2";
        if (event.getNameImage().contains("_I_"))
            return "TEST_FLIGHT";
        return "UNKNOWN";
    }

    private void fillPile(List<Event> pile, List<Event> sourceLevel2, int countL2, List<Event> sourceLevel1,
                          int countL1) {
        for (int i = 0; i < countL2 && !sourceLevel2.isEmpty(); i++) {
            pile.add(sourceLevel2.remove(0));
        }
        for (int i = 0; i < countL1 && !sourceLevel1.isEmpty(); i++) {
            pile.add(sourceLevel1.remove(0));
        }
    }

    public List<Event> getPredictablePile(int index) {
        if (mode == GameMode.TEST_FLIGHT)
            return Collections.emptyList();
        return switch (index) {
            case 0 -> new ArrayList<>(pile1);
            case 1 -> new ArrayList<>(pile2);
            case 2 -> new ArrayList<>(pile3);
            default -> Collections.emptyList();
        };
    }

    public int getPredictablePilesCount() {
        if (mode == GameMode.TEST_FLIGHT)
            return 0;
        return 3;
    }

    public boolean isFinalized() {
        return finalized;
    }

    /**
     * Finalizes the event deck for the game by assembling, shuffling, and ensuring specific conditions
     * are met based on the current game mode.
     *
     * The behavior varies depending on the game mode:
     *
     * - In TEST_FLIGHT mode:
     *   If the `finalDeck` is empty, all available events for the game are added to it and shuffled.
     *   The deck is marked as finalized upon completion.
     *
     * - For other game modes:
     *   The method combines events from multiple piles (`pile1`, `pile2`, `pile3`, `pile4_unknown`) into the `finalDeck`
     *   and shuffles the resulting deck.
     *   If the game mode is LEVEL_2, additional checks and shuffling attempts are made to ensure the top card of the deck
     *   corresponds to a Level 2 event. Warnings are logged if the desired state cannot be achieved.
     *
     * Once the deck is finalized, subsequent calls to this method have no effect.
     *
     * Logging:
     * - Provides warnings if it cannot ensure the top card is Level 2 after repeated attempts in LEVEL_2 mode.
     * - Logs success messages when operations complete properly, such as ensuring the initial card in LEVEL_2 mode.
     *
     * Preconditions:
     * - The piles `pile1`, `pile2`, `pile3`, and `pile4_unknown` are assumed to contain the necessary events for the deck.
     * - If the game mode is TEST_FLIGHT and the `finalDeck` is empty, the method depends on `allAvailableEventsForGame` as a filler.
     *
     * Postconditions:
     * - The `finalDeck` is populated, shuffled, and meets specific mode-dependent criteria.
     * - The deck is marked as finalized to prevent further modifications.
     *
     * Thread Safety:
     * - This method is not thread-safe. External synchronization is required if accessed concurrently.
     */
    public void finalizeDeck() {
        if (finalized)
            return;
        if (mode == GameMode.TEST_FLIGHT) {
            if (finalDeck.isEmpty()) {
                finalDeck.addAll(allAvailableEventsForGame);
                Collections.shuffle(finalDeck);
            }
            finalized = true;
            return;
        }
        finalDeck.clear();
        finalDeck.addAll(pile1);
        finalDeck.addAll(pile2);
        finalDeck.addAll(pile3);
        finalDeck.addAll(pile4_unknown);
        Collections.shuffle(finalDeck);
        if (mode == GameMode.LEVEL_2 && !finalDeck.isEmpty()) {
            boolean topCardIsLevel2 = "LEVEL_2".equals(getEventTypeFromAdventureJson(finalDeck.peek()));
            int attempts = 0;
            while (!topCardIsLevel2 && attempts < finalDeck.size() * 2 && finalDeck.size() > 1) {
                Collections.shuffle(finalDeck);
                topCardIsLevel2 = "LEVEL_2".equals(getEventTypeFromAdventureJson(finalDeck.peek()));
                attempts++;
            }
            if (!topCardIsLevel2) {
                System.err.println(
                    "[EventDeckManager] WARNING: Could not ensure top card is Level 2 after shuffling attempts. Proceeding with current top.");
            } else {
                System.out.println("[EventDeckManager] Final deck shuffled. Top card is Level 2: "
                    + finalDeck.peek().getClass().getSimpleName());
            }
        }
        finalized = true;
    }

    public boolean hasNext() {
        return !finalDeck.isEmpty();
    }

    public Event nextEvent() {
        return hasNext() ? finalDeck.poll() : null;
    }

    public List<List<Event>> getVisibleStacks() {
        if (mode == GameMode.TEST_FLIGHT)
            return Collections.emptyList();
        List<List<Event>> stacks = new ArrayList<>();
        stacks.add(new ArrayList<>(pile1));
        stacks.add(new ArrayList<>(pile2));
        stacks.add(new ArrayList<>(pile3));
        return stacks;
    }

    public int getRemainingEvents() {
        return finalDeck.size();
    }
}