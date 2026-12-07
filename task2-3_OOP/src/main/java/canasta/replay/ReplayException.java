package canasta.replay;

/**
 * Исключение, возникающее при невозможности воспроизвести действие журнала.
 */
public class ReplayException extends RuntimeException {
    private final int actionIndex;

    /**
     * Создаёт исключение с индексом действия, на котором остановилось воспроизведение.
     *
     * @param actionIndex индекс действия, начиная с нуля
     * @param message описание причины ошибки
     * @param cause исходное исключение, если оно возникло
     */
    public ReplayException(int actionIndex, String message, Throwable cause) {
        super("Replay failed at action " + actionIndex + ": " + message, cause);
        this.actionIndex = actionIndex;
    }

    /**
     * Возвращает индекс проблемного действия.
     *
     * @return индекс действия
     */
    public int getActionIndex() {
        return actionIndex;
    }
}
