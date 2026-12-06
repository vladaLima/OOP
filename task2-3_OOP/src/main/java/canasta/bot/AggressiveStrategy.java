
package canasta.bot;

import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Агрессивная стратегия поведения бота в игре Канаста.
 *
 * Стратегия старается выложить как можно больше карт: сначала рассматривает комбинации с наибольшим количеством карт.
 * Старается выбрать несколько комбинация за ход.
 * Диких карт не избегает специально, чтобы можно было сделать с ними сразу много комбинация и выйти из игры.
 * Разрешает выход с одной картой на сброс, если она в комбинацию не попала, лишь бы поскорее выйти.
 *
 * Если у команды есть канаста и выбранные комбинации позволяют игроку избавиться от всей руки,
 * то стратегия рекомендует завершить раунд.
 */
public class AggressiveStrategy implements BotStrategy {

    /**
     * Выбирает комбинации, стараясь выложить как можно больше карт.
     *
     * Комбинации сортируются по убыванию количества карт.
     * Стратегия выбирает комбинации, которые не содержат карты, уже выбранные в другую комбинацию.
     * Т.е. одна и та же физическая карта не может быть сразу в двух комбинация одновременно (карта, которая equals карта, со всеми одинаковыми характеристиками)
     *
     * @param player игрок, принимающий решение
     * @param possibleMelds доступные варианты комбинаций
     * @return неизменяемый список выбранных комбинаций
     * или пустой список, если подходящих комбинаций нет
     * @throws IllegalArgumentException если аргументы или их элементы равны null
     */
    @Override
    public List<Meld> chooseMelds(Player player, List<Meld> possibleMelds) {
        if (player == null || possibleMelds == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }

        if (possibleMelds.stream().anyMatch(meld -> meld == null)) {
            throw new IllegalArgumentException("Meld cannot be null");
        }

        if (possibleMelds.isEmpty()) {
            return List.of();
        }

        List<Meld> sortedMelds = new ArrayList<>(possibleMelds);

        sortedMelds.sort(Comparator.comparingInt((Meld meld) -> meld.getCards().size()).reversed());

        List<Meld> selectedMelds = new ArrayList<>();
        Set<Card> selectedCards = new HashSet<>();

        for (Meld meld : sortedMelds) {
            boolean crossing = meld.getCards().stream().anyMatch(selectedCards::contains);

            if (!crossing) {
                selectedMelds.add(meld);
                selectedCards.addAll(meld.getCards());
            }
        }

        return List.copyOf(selectedMelds);
    }

    /**
     * Решает, стоит ли завершить раунд.
     *
     * Агрессивная стратегия рекомендует выйти из раунда,
     * если у команды есть хотя бы одна канаста и выбранные комбинации позволяют игроку избавиться от всех карт,
     * либо оставить одну карту для сброса.
     *
     * Одна и та же физическая карта не может быть сразу в двух комбинация одновременно (карта, которая equals карта, со всеми одинаковыми характеристиками)
     *
     * Если все карты руки входят в выбранные комбинации — выход через выкладывание.
     * Если все карты, кроме одной, входят в комбинации — выход через сброс последней карты.
     * Если у команды нет канасты — выход запрещён.
     * Если одна карта попала сразу в две комбинации — стратегия отклоняет такой вариант.
     *
     * @param player игрок, принимающий решение
     * @param selectedMelds выбранные комбинации
     * @param teamHasCanasta true, если у команды есть канаста
     * @return true, если игрок может избавиться от всей руки
     * @throws IllegalArgumentException если аргументы равны null
     */
    @Override
    public boolean shouldGoOut(Player player, List<Meld> selectedMelds, boolean teamHasCanasta) {
        if (player == null || selectedMelds == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }

        if (selectedMelds.stream().anyMatch(meld -> meld == null)) {
            throw new IllegalArgumentException("Meld cannot be null");
        }

        if (!teamHasCanasta) {
            return false;
        }

        Set<Card> cardsToPlay = new HashSet<>();

        for (Meld meld : selectedMelds) {
            for (Card card : meld.getCards()) {
                if (!cardsToPlay.add(card)) {
                    return false;
                }
            }
        }

        Set<Card> playerCards = new HashSet<>(player.getHand());

        // Вариант 1: игрок выкладывает все карты в комбинации
        boolean allCardsArePlayed = cardsToPlay.equals(playerCards);

        // Вариант 2: игрок выкладывает все карты, кроме одной, а последнюю сбрасывает в стопку сброса
        boolean oneCardRemainsForDiscard = cardsToPlay.size() == player.getHandSize() - 1 && playerCards.containsAll(cardsToPlay);

        return allCardsArePlayed || oneCardRemainsForDiscard;
    }


    /**
     * Агрессивная стратегия забирает стопку, если это разрешено хотя бы одним способом.
     *
     * Предпочитает получить сразу несколько карт,
     * чтобы увеличить возможности выкладывания комбинаций.
     *
     * @param canTakeWithExistingMeld можно ли забрать стопку
     * с помощью существующей комбинации
     * @param canTakeWithNewMeld можно ли забрать стопку
     * с созданием новой комбинации
     * @return true, если стратегией рекомендуется забрать стопку
     */
    @Override
    public boolean shouldTakeDiscardPile(boolean canTakeWithExistingMeld, boolean canTakeWithNewMeld) {
        return canTakeWithExistingMeld || canTakeWithNewMeld;
    }

}
