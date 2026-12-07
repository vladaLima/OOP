package canasta.replay;

import canasta.model.Rank;

import java.util.List;

/**
 * Хранит записи одного действия игрока.
 */
public record GameAction(ActionType type, int roundNumber, int playerId, List<Integer> cardIds, Rank meldRank, List<Integer> existingMeldCardIds) {
    public GameAction {
        if (type == null) {
            throw new IllegalArgumentException("Action type cannot be null");
        }

        if (roundNumber <= 0 || playerId < 0) {
            throw new IllegalArgumentException("Invalid action data");
        }

        cardIds = cardIds == null ? List.of() : List.copyOf(cardIds);

        existingMeldCardIds = existingMeldCardIds == null ? List.of() : List.copyOf(existingMeldCardIds);
    }
}