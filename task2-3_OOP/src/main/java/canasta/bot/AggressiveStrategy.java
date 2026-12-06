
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
 * Сначала выбирает самые крупные комбинации.
 * Не избегает использования диких карт.
 *
 * Может выкладывать несколько комбинаций за ход.
 *
 * При добавлении карт в уже существующие комбинации добавляет все подходящие карты, включая дикие.
 * Старается быстрее увеличивать комбинации и собирать канасты.
 *
 * Забирает стопку сброса, если верхняя карта подходит к существующей комбинации или если с ней можно создать новую комбинацию.
 *
 * Выбирает любую уже сформированную канасту, чистую или грязную, а затем выбирает самые большие комбинации.
 * При пополнении продолжает использовать все подходящие карты.
 *
 * Выходит, если все карты выложены или осталась одна карта для сброса.
 */
public class AggressiveStrategy implements BotStrategy {

    /**
     * Выбирает комбинации, стараясь выложить как можно больше карт.
     *
     * Комбинации сортируются по убыванию количества карт.
     * Стратегия выбирает комбинации, которые не содержат карты, уже выбранные в другую комбинацию.
     *
     * Одна и та же карта не может входить сразу в две комбинации.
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

        sortedMelds.sort(Comparator.comparing((Meld meld) -> meld.isCleanCanasta() || meld.isDirtyCanasta()).reversed().thenComparing(Comparator.comparingInt((Meld meld) -> meld.getCards().size()).reversed()));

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
     * если у команды есть хотя бы одна канаста и выбранные комбинации
     * позволяют игроку избавиться от всех карт либо оставить одну карту для сброса.
     *
     * Одна и та же карта не может входить сразу в две комбинации.
     *
     * @param player игрок, принимающий решение
     * @param selectedMelds выбранные комбинации
     * @param teamHasCanasta true, если у команды есть канаста
     * @return true, если игрок может избавиться от всей руки
     * посредством выкладывания комбинаций или оставления одной карты для сброса
     * @throws IllegalArgumentException если аргументы или их элементы равны null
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
     * Выбирает карты из руки для добавления в существующую комбинацию.
     *
     * Агрессивная стратегия выбирает все доступные карты,
     * включая натуральные и дикие, чтобы быстрее увеличивать комбинации и собирать канасты.
     *
     * @param player игрок, принимающий решение
     * @param meld существующая комбинация команды
     * @param possibleCards карты, доступные для добавления
     * @return неизменяемый список всех доступных карт
     * @throws IllegalArgumentException если аргументы или их элементы равны null
     */
    @Override
    public List<Card> chooseCardsToAdd(Player player, Meld meld, List<Card> possibleCards) {
        if (player == null || meld == null || possibleCards == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }

        if (possibleCards.stream().anyMatch(card -> card == null)) {
            throw new IllegalArgumentException("Card cannot be null");
        }

        return List.copyOf(possibleCards);
    }


    /**
     * Решает, стоит ли забирать стопку сброса.
     *
     * Агрессивная стратегия забирает стопку,
     * если это разрешено хотя бы одним способом:
     * с помощью существующей комбинации или создания новой.
     *
     * @param canTakeWithExistingMeld можно ли забрать стопку
     * с помощью существующей комбинации
     * @param canTakeWithNewMeld можно ли забрать стопку
     * с созданием новой комбинации
     * @return true, если стопку можно забрать одним из указанных способов
     */
    @Override
    public boolean shouldTakeDiscardPile(boolean canTakeWithExistingMeld, boolean canTakeWithNewMeld) {
        return canTakeWithExistingMeld || canTakeWithNewMeld;
    }

}
