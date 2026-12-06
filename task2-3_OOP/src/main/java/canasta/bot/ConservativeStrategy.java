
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
 * Осторожная стратегия поведения бота в игре Канаста.
 *
 * Сначала выбирает комбинации с наименьшим количеством диких карт.
 * При равенстве предпочитает комбинации с наибольшим количеством карт.
 *
 * Может выкладывать несколько комбинаций за ход.
 *
 * При добавлении карт в уже существующие комбинации сначала добавляет подходящие натуральные карты.
 * Старается не расходовать дикие карты.
 * Использует дикие карты, когда это действительно необходимо.
 *
 * Забирает стопку сброса, если верхняя карта подходит к существующей комбинации или если с ней можно создать новую комбинацию.
 *
 * Сначала выбирает чистые канасты, затем комбинации с меньшим количеством диких карт.
 * При пополнении существующих комбинаций уже использует натуральные карты в первую очередь.
 *
 * Выходит, если все карты выложены или осталась одна карта для сброса.
 */
public class ConservativeStrategy implements BotStrategy {

    /**
     * Выбирает комбинации для выкладывания.
     *
     * Сначала сравнивается количество диких карт: чем их меньше, тем предпочтительнее комбинация.
     * При равном количестве диких карт предпочтение отдаётся
     * комбинации с наибольшим количеством карт.
     *
     * Выбирает несколько комбинаций, если они не содержат одни и те же карты.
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

        Comparator<Meld> meldComparator = Comparator.comparing(Meld::isCleanCanasta).reversed().thenComparingInt(this::countWildCards).thenComparing(Comparator.comparingInt((Meld meld) -> meld.getCards().size()).reversed());

        List<Meld> sortedMelds = new ArrayList<>(possibleMelds);
        sortedMelds.sort(meldComparator);

        List<Meld> selectedMelds = new ArrayList<>();
        Set<Card> selectedCards = new HashSet<>();

        // Выбираем комбинации с наименьшим количеством диких карт.
        // Одна и та же карта не может входить в несколько комбинаций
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
     * Осторожная стратегия рекомендует выход, если у команды
     * есть канаста и выбранные комбинации позволяют игроку
     * избавиться от всех карт либо оставить одну карту для сброса.
     *
     * @param player игрок, принимающий решение
     * @param selectedMelds выбранные комбинации
     * @param teamHasCanasta true, если у команды есть канаста
     * @return true, если игрок может избавиться от всех карт
     * посредством выкладывания комбинаций или оставления
     * одной карты для сброса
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

        // Вариант 1: все карты игрока входят в комбинации
        boolean allCardsArePlayed = cardsToPlay.equals(playerCards);

        // Вариант 2: одна карта остаётся для сброса.
        boolean oneCardRemainsForDiscard = cardsToPlay.size() == playerCards.size() - 1 && playerCards.containsAll(cardsToPlay);

        return allCardsArePlayed || oneCardRemainsForDiscard;
    }

    /**
     * Выбирает карты из руки для добавления в существующую комбинацию.
     *
     * Осторожная стратегия сначала выбирает натуральные карты,
     * стараясь сохранить дикие карты для будущих ходов.
     * Если подходящих натуральных карт нет, использует дикие карты,
     * т.к. других доступных вариантов пополнения комбинации нет.
     *
     * @param player игрок, принимающий решение
     * @param meld существующая комбинация команды
     * @param possibleCards карты, доступные для добавления
     * @return неизменяемый список выбранных карт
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

        if (possibleCards.isEmpty()) {
            return List.of();
        }

        List<Card> naturalCards = possibleCards.stream().filter(card -> !card.isWild()).toList();

        if (!naturalCards.isEmpty()) {
            return naturalCards;
        }

        return List.copyOf(possibleCards);
    }



    /**
     * Решает, стоит ли забирать стопку сброса.
     *
     * Осторожная стратегия забирает стопку, если это разрешено,
     * через существующую комбинацию или создание новой комбинации.
     *
     * @param canTakeWithExistingMeld можно ли забрать стопку
     * с помощью существующей комбинации
     * @param canTakeWithNewMeld можно ли забрать стопку
     * с созданием новой комбинации
     * @return true, если верхнюю карту можно добавить
     * к существующей комбинации
     */
    @Override
    public boolean shouldTakeDiscardPile(boolean canTakeWithExistingMeld, boolean canTakeWithNewMeld) {
        return canTakeWithExistingMeld || canTakeWithNewMeld;
    }

}
