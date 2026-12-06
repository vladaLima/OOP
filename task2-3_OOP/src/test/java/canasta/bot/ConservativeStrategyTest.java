package canasta.bot;

import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Rank;
import canasta.model.Suit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConservativeStrategyTest {
    private ConservativeStrategy strategy;
    private Player player;

    @BeforeEach
    void setUp() {
        strategy = new ConservativeStrategy();
        player = new Player(1, "Bot");
    }

    private Card regularCard(int id, Rank rank, Suit suit) {
        return new Card(id, rank, suit, null);
    }

    @Test
    @DisplayName("Предпочитает комбинацию без диких карт")
    void chooseMeldsPrefersMeldWithoutWildCards() {
        Meld meldWithWildCard = new Meld(Rank.SEVEN, List.of(
                regularCard(1, Rank.SEVEN, Suit.HEARTS),
                regularCard(2, Rank.SEVEN, Suit.DIAMONDS),
                regularCard(3, Rank.TWO, Suit.HEARTS)
        ));

        Meld meldWithoutWildCards = new Meld(Rank.EIGHT, List.of(
                regularCard(4, Rank.EIGHT, Suit.HEARTS),
                regularCard(5, Rank.EIGHT, Suit.DIAMONDS),
                regularCard(6, Rank.EIGHT, Suit.CLUBS)
        ));

        List<Meld> selected = strategy.chooseMelds(player, List.of(meldWithWildCard, meldWithoutWildCards));

        assertEquals(1, selected.size());
        assertSame(meldWithoutWildCards, selected.get(0));
    }

    @Test
    @DisplayName("При одинаковом количестве диких карт предпочитает большую комбинацию")
    void chooseMeldsPrefersLargerMeldWhenWildCardCountIsEqual() {
        Meld smallerMeld = new Meld(Rank.SEVEN, List.of(
                regularCard(1, Rank.SEVEN, Suit.HEARTS),
                regularCard(2, Rank.SEVEN, Suit.DIAMONDS),
                regularCard(3, Rank.TWO, Suit.HEARTS)
        ));

        Meld largerMeld = new Meld(Rank.EIGHT, List.of(
                regularCard(4, Rank.EIGHT, Suit.HEARTS),
                regularCard(5, Rank.EIGHT, Suit.DIAMONDS),
                regularCard(6, Rank.EIGHT, Suit.CLUBS),
                regularCard(7, Rank.TWO, Suit.DIAMONDS)
        ));

        List<Meld> selected = strategy.chooseMelds(player, List.of(smallerMeld, largerMeld));

        assertEquals(1, selected.size());
        assertSame(largerMeld, selected.get(0));
    }

    @Test
    @DisplayName("Выбирает только одну комбинацию за ход")
    void chooseMeldsSelectsOnlyOneMeld() {
        Meld firstMeld = new Meld(Rank.SEVEN, List.of(
                regularCard(1, Rank.SEVEN, Suit.HEARTS),
                regularCard(2, Rank.SEVEN, Suit.DIAMONDS),
                regularCard(3, Rank.SEVEN, Suit.CLUBS)
        ));

        Meld secondMeld = new Meld(Rank.EIGHT, List.of(
                regularCard(4, Rank.EIGHT, Suit.HEARTS),
                regularCard(5, Rank.EIGHT, Suit.DIAMONDS),
                regularCard(6, Rank.EIGHT, Suit.CLUBS)
        ));

        List<Meld> selected = strategy.chooseMelds(player, List.of(firstMeld, secondMeld));

        assertEquals(1, selected.size());
    }

    @Test
    @DisplayName("Возвращает пустой список, если комбинаций нет")
    void chooseMeldsReturnsEmptyListWhenNoOptions() {
        assertTrue(strategy.chooseMelds(player, List.of()).isEmpty());
    }

    @Test
    @DisplayName("Не изменяет исходный список комбинаций")
    void chooseMeldsDoesNotModifyOriginalList() {
        Meld meld = new Meld(Rank.SEVEN, List.of(
                regularCard(1, Rank.SEVEN, Suit.HEARTS),
                regularCard(2, Rank.SEVEN, Suit.DIAMONDS),
                regularCard(3, Rank.SEVEN, Suit.CLUBS)
        ));

        List<Meld> possibleMelds = new java.util.ArrayList<>(List.of(meld));

        strategy.chooseMelds(player, possibleMelds);

        assertEquals(1, possibleMelds.size());
        assertSame(meld, possibleMelds.get(0));
    }

    @Test
    @DisplayName("Выбрасывает исключение, если игрок равен null")
    void chooseMeldsThrowsWhenPlayerIsNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.chooseMelds(null, List.of()));
    }

    @Test
    @DisplayName("Выбрасывает исключение, если список комбинаций равен null")
    void chooseMeldsThrowsWhenPossibleMeldsAreNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.chooseMelds(player, null));
    }

    @Test
    @DisplayName("Выбрасывает исключение, если список содержит null")
    void chooseMeldsThrowsWhenPossibleMeldsContainNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.chooseMelds(player, Arrays.asList((Meld) null)));
    }

    @Test
    @DisplayName("Разрешает выход, если все карты игрока выложены в комбинацию")
    void shouldGoOutWhenAllCardsAreMelded() {
        Card first = regularCard(1, Rank.SEVEN, Suit.HEARTS);
        Card second = regularCard(2, Rank.SEVEN, Suit.DIAMONDS);
        Card third = regularCard(3, Rank.SEVEN, Suit.CLUBS);

        player.addCard(first);
        player.addCard(second);
        player.addCard(third);

        Meld meld = new Meld(Rank.SEVEN, List.of(first, second, third));

        assertTrue(strategy.shouldGoOut(player, List.of(meld), true));
    }

    @Test
    @DisplayName("Не разрешает выход, если одна карта остаётся для сброса")
    void shouldNotGoOutWhenOneCardRemainsForDiscard() {
        Card first = regularCard(1, Rank.SEVEN, Suit.HEARTS);
        Card second = regularCard(2, Rank.SEVEN, Suit.DIAMONDS);
        Card third = regularCard(3, Rank.SEVEN, Suit.CLUBS);
        Card remaining = regularCard(4, Rank.ACE, Suit.SPADES);

        player.addCard(first);
        player.addCard(second);
        player.addCard(third);
        player.addCard(remaining);

        Meld meld = new Meld(Rank.SEVEN, List.of(first, second, third));

        assertFalse(strategy.shouldGoOut(player, List.of(meld), true));
    }

    @Test
    @DisplayName("Запрещает выход, если у команды нет канасты")
    void shouldNotGoOutWithoutCanasta() {
        Card first = regularCard(1, Rank.SEVEN, Suit.HEARTS);
        Card second = regularCard(2, Rank.SEVEN, Suit.DIAMONDS);
        Card third = regularCard(3, Rank.SEVEN, Suit.CLUBS);

        player.addCard(first);
        player.addCard(second);
        player.addCard(third);

        Meld meld = new Meld(Rank.SEVEN, List.of(first, second, third));

        assertFalse(strategy.shouldGoOut(player, List.of(meld), false));
    }

    @Test
    @DisplayName("Запрещает выход, если не все карты игрока входят в комбинации")
    void shouldNotGoOutWhenNotAllCardsAreMelded() {
        Card first = regularCard(1, Rank.SEVEN, Suit.HEARTS);
        Card second = regularCard(2, Rank.SEVEN, Suit.DIAMONDS);
        Card third = regularCard(3, Rank.SEVEN, Suit.CLUBS);
        Card fourth = regularCard(4, Rank.ACE, Suit.SPADES);
        Card fifth = regularCard(5, Rank.KING, Suit.HEARTS);

        player.addCard(first);
        player.addCard(second);
        player.addCard(third);
        player.addCard(fourth);
        player.addCard(fifth);

        Meld meld = new Meld(Rank.SEVEN, List.of(first, second, third));

        assertFalse(strategy.shouldGoOut(player, List.of(meld), true));
    }

    @Test
    @DisplayName("Запрещает выход, если одна карта используется в двух комбинациях")
    void shouldNotGoOutWhenCardIsUsedTwice() {
        Card sameWildCard = regularCard(1, Rank.TWO, Suit.HEARTS);
        Card sevenOne = regularCard(2, Rank.SEVEN, Suit.HEARTS);
        Card sevenTwo = regularCard(3, Rank.SEVEN, Suit.DIAMONDS);
        Card eightOne = regularCard(4, Rank.EIGHT, Suit.HEARTS);
        Card eightTwo = regularCard(5, Rank.EIGHT, Suit.DIAMONDS);

        for (Card card : List.of(sameWildCard, sevenOne, sevenTwo, eightOne, eightTwo)) {
            player.addCard(card);
        }

        Meld firstMeld = new Meld(Rank.SEVEN, List.of(sameWildCard, sevenOne, sevenTwo));
        Meld secondMeld = new Meld(Rank.EIGHT, List.of(sameWildCard, eightOne, eightTwo));

        assertFalse(strategy.shouldGoOut(player, List.of(firstMeld, secondMeld), true));
    }

    @Test
    @DisplayName("Выбрасывает исключение, если аргументы shouldGoOut равны null")
    void shouldGoOutThrowsWhenArgumentsAreNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.shouldGoOut(null, List.of(), true));
        assertThrows(IllegalArgumentException.class, () -> strategy.shouldGoOut(player, null, true));
    }

    @Test
    @DisplayName("Выбрасывает исключение, если список выбранных комбинаций содержит null")
    void shouldGoOutThrowsWhenSelectedMeldsContainNull() {
        assertThrows(IllegalArgumentException.class, () -> strategy.shouldGoOut(player, Arrays.asList((Meld) null), true));
    }


    @Test
    @DisplayName("Забирает стопку, если верхнюю карту можно добавить к существующей комбинации")
    void shouldTakeDiscardPileWhenCanExtendExistingMeld() {
        assertTrue(strategy.shouldTakeDiscardPile(true, false));
    }

    @Test
    @DisplayName("Не забирает стопку, если можно только создать новую комбинацию")
    void shouldNotTakeDiscardPileWhenOnlyNewMeldIsPossible() {
        assertFalse(strategy.shouldTakeDiscardPile( false, true));
    }

    @Test
    @DisplayName("Не забирает стопку, если ни один способ недоступен")
    void shouldNotTakeDiscardPileWhenNoMeldIsPossible() {
        assertFalse(strategy.shouldTakeDiscardPile(false, false));
    }

    @Test
    @DisplayName("Выбрасывает исключение, если размер стопки равен нулю или отрицательный")
    void shouldTakeDiscardPileThrowsWhenDiscardPileSizeIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> strategy.shouldTakeDiscardPile( true, false));

        assertThrows(IllegalArgumentException.class, () -> strategy.shouldTakeDiscardPile(true, false));
    }

}