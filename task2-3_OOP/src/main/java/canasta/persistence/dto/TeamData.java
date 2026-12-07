package canasta.persistence.dto;

import java.util.List;

/**
 * Данные команды для сохранения.
 */
public record TeamData(int id, List<Integer> playerIds) {
    public TeamData {
        playerIds = List.copyOf(playerIds);
    }
}
