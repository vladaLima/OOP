package canasta.replay;

import canasta.game.Game;

/**
 * Результат успешного воспроизведения журнала партии.
 *
 * @param game восстановленная партия
 * @param appliedActions количество воспроизведённых записей
 */
public record ReplayResult(Game game, int appliedActions) {

    /**
     * Проверяет корректность результата.
     *
     * @throws IllegalArgumentException если партия равна null или число действий отрицательно
     */
    public ReplayResult {
        if (game == null || appliedActions < 0) {
            throw new IllegalArgumentException("Invalid replay result");
        }
    }
}
