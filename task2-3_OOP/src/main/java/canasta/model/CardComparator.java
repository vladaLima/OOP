
package canasta.model;

import java.util.Comparator;

/**
 * Сравнивает игральные карты для сортировки.
 *
 * Порядок сортировки:
 * по достоинству карты согласно порядку Rank;
 * по масти согласно порядку Suit;
 * по уникальному идентификатору карты.
 *
 * Для джокеров, у которых масть отсутствует, используется
 * значение -1. Поэтому джокеры располагаются перед картами
 * с мастями того же достоинства.
 */
public class CardComparator implements Comparator<Card> {

    /**
     * Сравнивает две карты.
     *
     * @param first первая карта
     * @param second вторая карта
     * @return отрицательное число, если первая карта меньше второй;
     *         ноль, если карты равны по всем критериям сортировки;
     *         положительное число, если первая карта больше второй
     */
    @Override
    public int compare(Card first, Card second) {
        int rankComparison = Integer.compare(first.getRank().ordinal(), second.getRank().ordinal());

        if (rankComparison != 0) {
            return rankComparison;
        }

        int firstSuitOrder = first.getSuit() == null ? -1 : first.getSuit().ordinal();
        int secondSuitOrder = second.getSuit() == null ? -1 : second.getSuit().ordinal();
        int suitComparison = Integer.compare(firstSuitOrder, secondSuitOrder);

        if (suitComparison != 0) {
            return suitComparison;
        }

        return Integer.compare(first.getId(), second.getId());
    }
}
