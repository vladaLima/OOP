package canasta.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

public class PlayerTest {
    @Test
    @DisplayName("Игрок должен создаваться с правильными данными")
    void shouldCreatePlayer() {
        Player player = new Player(1, "Vlada");

        assertEquals(1, player.getId());
        assertEquals("Vlada", player.getName());
        assertEquals(0, player.getHandSize());
    }

    @Test
    @DisplayName("Игрок должен получать карту в руку")
    void shouldAddCardToHand() {
        Player player = new Player(1, "Vlada");
        Card card = new Card(1, Rank.ACE, Suit.HEARTS, null);

        player.addCard(card);

        assertEquals(1, player.getHandSize());
        assertTrue(player.getHand().contains(card));
    }

    @Test
    @DisplayName("Игрок должен уметь удалять карту из руки")
    void shouldRemoveCardFromHand() {
        Player player = new Player(1, "Vlada");
        Card card = new Card(1, Rank.ACE, Suit.HEARTS, null);

        player.addCard(card);
        player.removeCard(card);

        assertEquals(0, player.getHandSize());
        assertTrue(player.isHandEmpty());
    }

    @Test
    @DisplayName("Нельзя добавить null в руку игрока")
    void shouldRejectNullCardWhenAdding() {
        Player player = new Player(1, "Vlada");

        assertThrows(IllegalArgumentException.class, () -> player.addCard(null));
    }

    @Test
    @DisplayName("Нельзя удалить null из руки игрока")
    void shouldRejectNullCardWhenRemoving() {
        Player player = new Player(1, "Vlada");

        assertThrows(IllegalArgumentException.class, () -> player.removeCard(null));
    }

    @Test
    @DisplayName("Нельзя удалить карту, которой нет в руке")
    void shouldRejectRemovingAbsentCard() {
        Player player = new Player(1, "Vlada");
        Card card = new Card(1, Rank.QUEEN, Suit.DIAMONDS, null);

        assertThrows(NoSuchElementException.class, () -> player.removeCard(card));
    }

    @Test
    @DisplayName("Нельзя изменить карты в руке через getHand")
    void shouldReturnUnmodifiableHand() {
        Player player = new Player(1, "Vlada");
        Card card = new Card(1, Rank.JOKER, null, JokerColor.RED);

        assertThrows(UnsupportedOperationException.class, () -> player.getHand().add(card));
    }

    @Test
    @DisplayName("Карты в руке должны возвращаться отсортированными")
    void shouldReturnSortedHand() {
        Player player = new Player(1, "Игрок");

        Card king = new Card(1, Rank.KING, Suit.HEARTS, null);
        Card four = new Card(2, Rank.FOUR, Suit.SPADES, null);
        Card six = new Card(3, Rank.SIX, Suit.DIAMONDS, null);

        player.addCard(king);
        player.addCard(four);
        player.addCard(six);

        List<Card> sortedHand = player.getSortedHand();

        assertEquals(Rank.FOUR, sortedHand.get(0).getRank());
        assertEquals(Rank.SIX, sortedHand.get(1).getRank());
        assertEquals(Rank.KING, sortedHand.get(2).getRank());
    }

    @Test
    @DisplayName("Сортировка не должна изменять исходную руку игрока")
    void shouldNotChangeOriginalHand() {
        Player player = new Player(1, "Игрок");

        Card king = new Card(1, Rank.KING, Suit.HEARTS, null);
        Card four = new Card(2, Rank.FOUR, Suit.SPADES, null);

        player.addCard(king);
        player.addCard(four);

        player.getSortedHand();

        List<Card> hand = player.getHand();

        assertEquals(king, hand.get(0));
        assertEquals(four, hand.get(1));
    }

    @Test
    @DisplayName("Сортировка пустой руки должна возвращать пустой список")
    void shouldReturnEmptyListForEmptyHand() {
        Player player = new Player(1, "Игрок");

        assertTrue(player.getSortedHand().isEmpty());
    }

    @Test
    @DisplayName("Сортировка одной карты должна возвращать список с этой картой")
    void shouldReturnSingleCardForOneCardHand() {
        Player player = new Player(1, "Игрок");

        Card card = new Card(1, Rank.ACE, Suit.HEARTS, null);
        player.addCard(card);

        List<Card> sortedHand = player.getSortedHand();

        assertEquals(1, sortedHand.size());
        assertEquals(card, sortedHand.get(0));
    }
}
