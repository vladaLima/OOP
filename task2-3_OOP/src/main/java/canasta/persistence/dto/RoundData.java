package canasta.persistence.dto;

import canasta.event.GameEvent;
import canasta.game.RoundStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record RoundData(
        int roundNumber,
        int turnNumber,
        int consecutivePasses,
        int currentPlayerIndex,
        RoundStatus status,
        boolean hasDrawnThisTurn,

        DeckData deck,
        DiscardPileData discardPile,

        Map<Integer, List<CardData>> redThrees,
        Map<Integer, List<MeldData>> melds,

        Map<Integer, Integer> roundResults,
        Map<Integer, Integer> teamScoresAtStart,
        List<Integer> teamsWithInitialMeld,

        List<GameEvent> events
) {
    public RoundData {
        redThrees = copyLists(redThrees);
        melds = copyLists(melds);
        roundResults = Map.copyOf(roundResults);
        teamScoresAtStart = Map.copyOf(teamScoresAtStart);
        teamsWithInitialMeld = List.copyOf(teamsWithInitialMeld);
        events = List.copyOf(events);
    }

    private static <T> Map<Integer, List<T>> copyLists(Map<Integer, List<T>> source) {
        Map<Integer, List<T>> result = new HashMap<>();

        for (Map.Entry<Integer, List<T>> entry : source.entrySet()) {
            result.put(entry.getKey(), List.copyOf(entry.getValue()));
        }

        return Map.copyOf(result);
    }
}
