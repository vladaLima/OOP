package canasta.persistence.dto;

import canasta.model.Rank;

import java.util.List;

/**
 * Данные комбинации карт для сохранения.
 */
public record MeldData(Rank rank, List<CardData> cards) {
    public MeldData {
        cards = List.copyOf(cards);
    }
}
