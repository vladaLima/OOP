
package canasta.bot;

import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Осторожная стратегия поведения бота в игре Канаста.
 *
 * Стратегия старается выложить как можно меньше диких карт: сначала рассматривает комбинации с наименьшим количеством диких карт, чтобы не тратить их.
 * Если количество диких карт одинаковое, предпочтение отдаётся комбинации с большим количеством натуральных карт.
 *  Делает не более 1 комбинации за ход.
 * Старается сохранить дикие карты и не делать с ними комбинации.
 * НЕ разрешает выход с одной картой на сброс, если она в комбинацию не попала, т.к. бот не стремится выходить.
 *
 */
public class ConservativeStrategy implements BotStrategy {

    /**
     * Выбирает одну наиболее предпочтительную комбинацию.
     *
     * Сначала сравнивается количество диких карт: чем их меньше, тем предпочтительнее комбинация.
     * При равном количестве диких карт выбирается более крупная комбинация (там, где больше натуральных карт)
     *
     * @param player игрок, принимающий решение
     * @param possibleMelds доступные варианты комбинаций
     * @return список с одной выбранной комбинацией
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

        Comparator<Meld> meldComparator = Comparator.comparingInt(this::countWildCards).thenComparing(Comparator.comparingInt((Meld meld) -> meld.getCards().size()).reversed());

        Meld selectedMeld = possibleMelds.stream().min(meldComparator).orElseThrow();

        return List.of(selectedMeld);
    }

    /**
     * Подсчитывает количество диких карт в комбинации.
     *
     * @param meld комбинация карт
     * @return количество двоек и джокеров
     */
    private int countWildCards(Meld meld) {
        return (int) meld.getCards().stream().filter(Card::isWild).count();
    }

    /**
     * Решает, стоит ли завершить раунд.
     *
     * Осторожная стратегия рекомендует выход только тогда,
     * когда у команды есть канаста и выбранные комбинации содержат все карты игрока.
     *
     * Если одна карта остаётся для сброса, стратегия
     * предпочитает продолжить игру.
     *
     * @param player игрок, принимающий решение
     * @param selectedMelds выбранные комбинации
     * @param teamHasCanasta true, если у команды есть канаста
     * @return true, если все карты игрока входят в выбранные комбинации
     * и у команды есть канаста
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

        return cardsToPlay.equals(playerCards);
    }


    /**
     * Осторожная стратегия предпочитает забирать стопку, только если верхнюю карту можно добавить к существующей комбинации.
     *
     * Если для взятия стопки требуется создание новой комбинации,
     * бот предпочитает взять карту из прикупа.
     *
     * @param canTakeWithExistingMeld можно ли забрать стопку
     * с помощью существующей комбинации
     * @param canTakeWithNewMeld можно ли забрать стопку
     * с созданием новой комбинации
     * @return true, если стратегия рекомендует забрать стопку
     */
    @Override
    public boolean shouldTakeDiscardPile(boolean canTakeWithExistingMeld, boolean canTakeWithNewMeld) {
        return canTakeWithExistingMeld;
    }

}
