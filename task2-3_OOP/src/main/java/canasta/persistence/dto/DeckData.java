package canasta.persistence.dto;

import java.util.List;

/**
 * Данные колоды для сохранения.
 */
public record DeckData(List<CardData> cards) {
    public DeckData {
        cards = List.copyOf(cards);
    }
}
