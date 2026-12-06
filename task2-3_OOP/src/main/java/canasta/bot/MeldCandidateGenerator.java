
package canasta.bot;

import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;
import canasta.model.Rank;

import java.util.ArrayList;
import java.util.List;

/**
 * Находит все возможные комбинации из карт, находящихся в руке игрока.
 *
 * Класс создаёт объекты Meld, описывающие подходящие
 * сочетания карт, но не изменяет состояние игры.
 * Фактическое выкладывание комбинаций выполняется через Round.
 */
public class MeldCandidateGenerator {

    /**
     * Формирует список возможных комбинаций из текущей руки игрока.
     *
     * Комбинация может состоять из натуральных карт одного достоинства
     * и диких карт (двоек и джокеров).
     *
     * @param player игрок, чья рука анализируется
     * @return список возможных комбинаций
     * @throws IllegalArgumentException если игрок равен null
     */
    public List<Meld> generatePossibleMelds(Player player) {
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }

        List<Card> hand = player.getHand();
        List<Card> wildCards = hand.stream().filter(Card::isWild).toList();
        List<Meld> possibleMelds = new ArrayList<>();

        for (Rank rank : Rank.values()) {

            if (rank == Rank.TWO || rank == Rank.THREE || rank == Rank.JOKER) {
                continue;
            }

            List<Card> naturalCards = hand.stream().filter(card -> !card.isWild() && card.getRank() == rank).toList();

            addMeldCandidates(rank, naturalCards, wildCards, possibleMelds);
        }

        return List.copyOf(possibleMelds);
    }

    /**
     * Добавляет все допустимые сочетания натуральных
     * и диких карт для одного достоинства.
     */
    private void addMeldCandidates(Rank rank, List<Card> naturalCards, List<Card> wildCards, List<Meld> result) {
        for (int naturalCount = 1; naturalCount <= naturalCards.size(); naturalCount++) {
            List<List<Card>> naturalCombinations = getCombinations(naturalCards, naturalCount);

            // Диких карт может быть не больше трёх и не больше количества натуральных карт
            int maxWildCount = Math.min(3, Math.min(naturalCount, wildCards.size()));

            for (int wildCount = 0; wildCount <= maxWildCount; wildCount++) {
                if (naturalCount + wildCount < 3) {
                    continue;
                }

                List<List<Card>> wildCombinations = getCombinations(wildCards, wildCount);

                for (List<Card> naturalCombination : naturalCombinations) {
                    for (List<Card> wildCombination : wildCombinations) {

                        List<Card> meldCards = new ArrayList<>(naturalCombination);

                        meldCards.addAll(wildCombination);

                        // Создаём объект, описывающий возможную комбинацию.
                        // Правила состава карт проверяет конструктор Meld
                        result.add(new Meld(rank, meldCards));
                    }
                }
            }
        }
    }

    /**
     * Возвращает все сочетания заданного количества карт без повторений.
     */
    private List<List<Card>> getCombinations(List<Card> cards, int count) {
        List<List<Card>> combinations = new ArrayList<>();

        collectCombinations(cards, count, 0, new ArrayList<>(), combinations);

        return combinations;
    }

    /**
     * Рекурсивно формирует сочетания карт.
     */
    private void collectCombinations(List<Card> cards, int count, int startIndex, List<Card> current, List<List<Card>> result) {
        if (current.size() == count) {
            result.add(List.copyOf(current));
            return;
        }

        int remainingToSelect = count - current.size();

        for (int i = startIndex; i <= cards.size() - remainingToSelect; i++) {
            current.add(cards.get(i));

            collectCombinations(cards, count, i + 1, current, result);

            // С текущей картой мы сделали все возможно комбинации, теперь ее убираем и смотрим,
            // какие комбинации можно сделать, если взять другие карты, а не эту
            current.remove(current.size() - 1);
        }
    }
}
