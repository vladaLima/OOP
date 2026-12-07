package canasta.persistence.dto;

import java.util.List;

/**
 * Данные стопки сброса для сохранения.
 */
public record DiscardPileData(List<CardData> cards, boolean frozen) {
    public DiscardPileData {
        cards = List.copyOf(cards);
    }
}
