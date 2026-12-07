package canasta.persistence.dto;

import canasta.model.JokerColor;
import canasta.model.Rank;
import canasta.model.Suit;

/**
 * Данные игровой карты для сохранения.
 */
public record CardData(int id, Rank rank, Suit suit, JokerColor jokerColor) {}
