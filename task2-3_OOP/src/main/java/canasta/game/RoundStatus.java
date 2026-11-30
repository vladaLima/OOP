package canasta.game;

public enum RoundStatus {

    /**
     * Раунд создан, но раздача ещё не завершена.
     */
    NOT_STARTED,

    /**
     * Раунд начался и продолжается.
     */
    IN_PROGRESS,

    /**
     * Раунд завершился обычным выходом игрока.
     */
    FINISHED,

    /**
     * Раунд завершился мёртвой раздачей.
     */
    DEAD_HAND
}