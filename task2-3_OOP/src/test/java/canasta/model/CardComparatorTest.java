package canasta.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CardComparatorTest {
    private final CardComparator comparator = new CardComparator();

    @Test
    @DisplayName("Карты должны сортироваться по достоинству")
    void shouldSortCardsByRank() {
        Card six = new Card(1, Rank.SIX, Suit.HEARTS, null);
        Card king = new Card(2, Rank.KING, Suit.HEARTS, null);
        Card four = new Card(3, Rank.FOUR, Suit.HEARTS, null);

        List<Card> cards = new ArrayList<>(List.of(king, six, four));
        cards.sort(comparator);

        assertEquals(Rank.FOUR, cards.get(0).getRank());
        assertEquals(Rank.SIX, cards.get(1).getRank());
        assertEquals(Rank.KING, cards.get(2).getRank());
    }

    @Test
    @DisplayName("Карты с одинаковым достоинством должны сортироваться по масти")
    void shouldSortCardsBySuitWhenRanksAreEqual() {
        Card spades = new Card(1, Rank.FIVE, Suit.SPADES, null);
        Card hearts = new Card(2, Rank.FIVE, Suit.HEARTS, null);
        Card diamonds = new Card(3, Rank.FIVE, Suit.DIAMONDS, null);

        List<Card> cards = new ArrayList<>(List.of(spades, hearts, diamonds));

        cards.sort(comparator);

        assertEquals(Suit.HEARTS, cards.get(0).getSuit());
        assertEquals(Suit.DIAMONDS, cards.get(1).getSuit());
        assertEquals(Suit.SPADES, cards.get(2).getSuit());
    }

    @Test
    @DisplayName("Карты с одинаковым достоинством и мастью должны сортироваться по ID")
    void shouldSortCardsByIdWhenRankAndSuitAreEqual() {
        Card cardWithId3 = new Card(3, Rank.SEVEN, Suit.CLUBS, null);
        Card cardWithId1 = new Card(1, Rank.SEVEN, Suit.CLUBS, null);
        Card cardWithId2 = new Card(2, Rank.SEVEN, Suit.CLUBS, null);

        List<Card> cards = new ArrayList<>(List.of(cardWithId3, cardWithId1, cardWithId2));

        cards.sort(comparator);

        assertEquals(1, cards.get(0).getId());
        assertEquals(2, cards.get(1).getId());
        assertEquals(3, cards.get(2).getId());
    }

    @Test
    @DisplayName("Сравнение джокеров без масти не должно вызывать исключение")
    void shouldHandleJokersWithoutSuit() {
        Card joker = new Card(1, Rank.JOKER, null, JokerColor.RED);

        CardComparator localComparator = new CardComparator();

        assertDoesNotThrow(() -> localComparator.compare(joker, joker));
    }

    @Test
    @DisplayName("Одна и та же карта при сравнении с собой должна возвращать ноль")
    void shouldReturnZeroForSameCard() {
        Card card = new Card(1, Rank.ACE, Suit.HEARTS, null);

        assertEquals(0, comparator.compare(card, card));
    }

    @Test
    @DisplayName("Сравнение должно возвращать отрицательное число, если первая карта меньше")
    void shouldReturnNegativeValueWhenFirstCardIsSmaller() {
        Card first = new Card(1, Rank.FOUR, Suit.HEARTS, null);
        Card second = new Card(2, Rank.KING, Suit.HEARTS, null);

        assertTrue(comparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Сравнение должно возвращать положительное число, если первая карта больше")
    void shouldReturnPositiveValueWhenFirstCardIsGreater() {
        Card first = new Card(1, Rank.KING, Suit.HEARTS, null);
        Card second = new Card(2, Rank.FOUR, Suit.HEARTS, null);

        assertTrue(comparator.compare(first, second) > 0);
    }
}