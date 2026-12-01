
package canasta.bot;

import canasta.model.Meld;
import canasta.model.Player;

import java.util.List;

/**
 * Определяет правила принятия решений ботом в игре Канаста.
 *
 * Стратегия только принимает решения. Проверка допустимости
 * действий и изменение состояния игры остаются ответственностью Round.
 */
public interface BotStrategy {

    /**
     * Выбирает комбинации, которые бот хочет выложить на стол.
     *
     * Стратегия получает список доступных вариантов и выбирает из него подходящие комбинации.
     * Она не должна изменять переданный список.
     *
     * @param player игрок, принимающий решение
     * @param possibleMelds доступные варианты комбинаций
     * @return список выбранных комбинаций; пустой список,
     * если бот решил ничего не выкладывать
     * @throws IllegalArgumentException если аргументы равны null
     */
    List<Meld> chooseMelds(Player player, List<Meld> possibleMelds);

    /**
     * Решает, стоит ли боту завершить раунд, если это возможно.
     *
     * @param player игрок, принимающий решение
     * @param selectedMelds комбинации, выбранные для выкладывания
     * @param teamHasCanasta true, если у команды уже есть канаста
     * или она появится после выкладывания
     * @return true, если стратегия рекомендует завершить раунд
     */
    boolean shouldGoOut(Player player, List<Meld> selectedMelds, boolean teamHasCanasta);
}
