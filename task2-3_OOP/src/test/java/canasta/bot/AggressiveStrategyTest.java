package canasta.bot;

import canasta.model.Card;
import canasta.model.JokerColor;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Rank;
import canasta.model.Suit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AggressiveStrategyTest {
    private AggressiveStrategy strategy;
    private Player player;

    @BeforeEach
    void setUp() {
        strategy = new AggressiveStrategy();
        player = new Player(1, "Bot");
    }

    private Card regularCard(int id, Rank rank, Suit suit) {
        return new Card(id, rank, suit, null);
    }

    private Card joker(int id) {
        return new Card(id, Rank.JOKER, null, JokerColor.RED);
    }

    @Test
    @DisplayName("Выбирает комбинацию с наибольшим количеством карт первой, " +
            "но агрессивная стратегия выбирает не только самую большую комбинацию," +
            "она стремится выложить как можно больше любых комбинаций," +
            "начиная с самых больших")
    void chooseMeldsPrefersLargerMeld() {
        Meld smallMeld = new Meld(Rank.SEVEN, List.of(
                regularCard(1, Rank.SEVEN, Suit.HEARTS),
                regularCard(2, Rank.SEVEN, Suit.DIAMONDS),
                regularCard(3, Rank.SEVEN, Suit.CLUBS)
        ));

        Meld largeMeld = new Meld(Rank.EIGHT, List.of(
                regularCard(4, Rank.EIGHT, Suit.HEARTS),
                regularCard(5, Rank.EIGHT, Suit.DIAMONDS),
                regularCard(6, Rank.EIGHT, Suit.CLUBS),
                regularCard(7, Rank.EIGHT, Suit.SPADES)
        ));

        List<Meld> selected = strategy.chooseMelds(player, List.of(smallMeld, largeMeld));

        assertEquals(2, selected.size());
        assertSame(largeMeld, selected.get(0));
        assertSame(smallMeld, selected.get(1));
    }

    @Test
    @DisplayName("Выбирает несколько комбинаций, если у них нет общих карт")
    void chooseMeldsSelectsIndependentMelds() {
        Meld firstMeld = new Meld(Rank.SEVEN, List.of(
                regularCard(1, Rank.SEVEN, Suit.HEARTS),
                regularCard(2, Rank.SEVEN, Suit.DIAMONDS),
                regularCard(3, Rank.SEVEN, Suit.CLUBS),
                regularCard(4, Rank.SEVEN, Suit.SPADES)
        ));

        Meld secondMeld = new Meld(Rank.EIGHT, List.of(
                regularCard(4, Rank.EIGHT, Suit.HEARTS),
                regularCard(5, Rank.EIGHT, Suit.DIAMONDS),
                regularCard(6, Rank.EIGHT, Suit.CLUBS)
        ));

        List<Meld> selected = strategy.chooseMelds(player, List.of(firstMeld, secondMeld));

        assertEquals(2, selected.size());
        assertTrue(selected.contains(firstMeld));
        assertTrue(selected.contains(secondMeld));
    }

    @Test
    @DisplayName("Не выбирает комбинации с одной и той же физической картой." +
            "Если комбинации одного размера, то стратегия дальше смотрит, а нет ли в другой комбинации карт," +
            "которые использовались в первой подходящей комбинации, если такие есть, " +
            "то стратегия оставит только первую подходящую комбинацию")
    void chooseMeldsDoesNotSelectCrossingMelds() {
        Card sameWildCard = regularCard(1, Rank.TWO, Suit.HEARTS);

        Meld largerMeld = new Meld(Rank.SEVEN, List.of(
                regularCard(2, Rank.SEVEN, Suit.HEARTS),
                regularCard(3, Rank.SEVEN, Suit.DIAMONDS),
                regularCard(4, Rank.SEVEN, Suit.CLUBS),
                sameWildCard
        ));

        Meld smallerMeld = new Meld(Rank.EIGHT, List.of(
                regularCard(5, Rank.EIGHT, Suit.HEARTS),
                regularCard(6, Rank.EIGHT, Suit.DIAMONDS),
                regularCard(7, Rank.EIGHT, Suit.CLUBS),
                sameWildCard
        ));

        List<Meld> selected = strategy.chooseMelds(player, List.of(smallerMeld, largerMeld));

        assertEquals(1, selected.size());
        assertEquals(smallerMeld, selected.get(0));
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
        assertThrows(IllegalArgumentException.class, () -> strategy.chooseMelds(player, java.util.Arrays.asList((Meld) null)));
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
    @DisplayName("Разрешает выход, если одна карта остаётся для сброса")
    void shouldGoOutWhenOneCardRemainsForDiscard() {
        Card first = regularCard(1, Rank.SEVEN, Suit.HEARTS);
        Card second = regularCard(2, Rank.SEVEN, Suit.DIAMONDS);
        Card third = regularCard(3, Rank.SEVEN, Suit.CLUBS);
        Card remaining = regularCard(4, Rank.ACE, Suit.SPADES);

        player.addCard(first);
        player.addCard(second);
        player.addCard(third);
        player.addCard(remaining);

        Meld meld = new Meld(Rank.SEVEN, List.of(first, second, third));

        assertTrue(strategy.shouldGoOut(player, List.of(meld), true));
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
    @DisplayName("Запрещает выход, если в руке остаётся больше одной карты")
    void shouldNotGoOutWhenMoreThanOneCardRemains() {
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
        Card samedWildCard = regularCard(1, Rank.TWO, Suit.HEARTS);
        Card sevenOne = regularCard(2, Rank.SEVEN, Suit.HEARTS);
        Card sevenTwo = regularCard(3, Rank.SEVEN, Suit.DIAMONDS);
        Card eightOne = regularCard(4, Rank.EIGHT, Suit.HEARTS);
        Card eightTwo = regularCard(5, Rank.EIGHT, Suit.DIAMONDS);

        for (Card card : List.of(samedWildCard, sevenOne, sevenTwo, eightOne, eightTwo)) {
            player.addCard(card);
        }

        Meld firstMeld = new Meld(Rank.SEVEN, List.of(samedWildCard, sevenOne, sevenTwo));
        Meld secondMeld = new Meld(Rank.EIGHT, List.of(samedWildCard, eightOne, eightTwo));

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
        assertThrows(IllegalArgumentException.class, () -> strategy.shouldGoOut(player, java.util.Arrays.asList((Meld) null), true));
    }

    @Test
    @DisplayName("Забирает стопку, если можно дополнить существующую комбинацию")
    void shouldTakeDiscardPileWhenCanExtendExistingMeld() {
        assertTrue(strategy.shouldTakeDiscardPile(true, false));
    }

    @Test
    @DisplayName("Забирает стопку, если можно создать новую комбинацию")
    void shouldTakeDiscardPileWhenCanCreateNewMeld() {
        assertTrue(strategy.shouldTakeDiscardPile(false, true));
    }

    @Test
    @DisplayName("Забирает стопку, если доступны оба способа")
    void shouldTakeDiscardPileWhenBothMeldOptionsAreAvailable() {
        assertTrue(strategy.shouldTakeDiscardPile(true, true));
    }

    @Test
    @DisplayName("Не забирает стопку, если ни один способ недоступен")
    void shouldNotTakeDiscardPileWhenNoMeldIsPossible() {
        assertFalse(strategy.shouldTakeDiscardPile(false, false));
    }

}