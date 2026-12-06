
package canasta.bot;

import canasta.model.Card;
import canasta.model.Meld;
import canasta.model.Player;

import java.util.List;

/**
 * Определяет правила принятия решений ботом в игре Канаста.
 *
 * Стратегия только принимает решения. Проверка допустимости действий
 * и изменение состояния игры остаются ответственностью Round.
 */
public interface BotStrategy {

    /**
     * Выбирает комбинации, которые бот хочет выложить на стол.
     *
     * @param player игрок, принимающий решение
     * @param possibleMelds доступные варианты комбинаций
     * @return список выбранных комбинаций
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

    /**
     * Решает, стоит ли боту забирать всю стопку сброса вместо взятия одной карты из прикупа.
     * Решает, что сначала приоритетнее, взять карту из прикупа или всю стопку сброса сразу.
     * Потому что 1-ое действие хода это: взять карту из прикупа/взять стопку сброса.
     *
     * Метод вызывается только после проверки допустимости взятия стопки.
     *
     * @param canTakeWithExistingMeld можно ли забрать стопку,
     * добавив верхнюю карту к существующей комбинации
     * @param canTakeWithNewMeld можно ли забрать стопку,
     * создав новую комбинацию
     * @return true, если стратегия рекомендует забрать стопку
     */
    boolean shouldTakeDiscardPile(boolean canTakeWithExistingMeld, boolean canTakeWithNewMeld);

    /**
     * Выбирает карты из руки игрока для добавления в существующую комбинацию своей команды.
     *
     * Стратегия самостоятельно определяет, какие из доступных
     * карт следует использовать для пополнения комбинации.
     *
     * @param player игрок, принимающий решение
     * @param meld существующая комбинация команды
     * @param possibleCards карты из руки игрока, которые можно рассмотреть для добавления в комбинацию
     * @return список выбранных карт или пустой список, если стратегия не рекомендует пополнять комбинацию
     */
    List<Card> chooseCardsToAdd(Player player, Meld meld, List<Card> possibleCards);
}
