package canasta.persistence.dto;

import java.util.List;

/**
 * Данные игрока для сохранения.
 */
public record PlayerData(int id, String name, List<CardData> hand) {
    public PlayerData {
        hand = List.copyOf(hand);
    }
}
