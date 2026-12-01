package canasta.game;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Универсальная таблица очков для участников игры.
 *
 * Класс является обобщённым: в качестве участника T можно использовать: команду, игрока
 * Этот класс отвечает за накопление очков участника за всю партию, поэтому используется именно в Game
 * для подсчета общего числа очков команды.
 *
 * @param <T> тип участника, для которого ведётся подсчёт очков
 */
public class ScoreBoard<T> {
    private final Map<T, Integer> scores;

    /**
     * Создаёт таблицу очков для переданных участников.
     *
     * Начальное количество очков каждого участника равно нулю.
     *
     * @param participants участники, для которых создаётся таблица
     * @throws IllegalArgumentException если коллекция равна null,
     * содержит null, пуста или содержит повторяющихся участников
     */
    public ScoreBoard(Collection<T> participants) {
        if (participants == null || participants.isEmpty()) {
            throw new IllegalArgumentException("Participants cannot be null or empty");
        }

        this.scores = new HashMap<>();

        for (T participant : participants) {
            if (participant == null) {
                throw new IllegalArgumentException("Participants cannot be null");
            }

            if (scores.containsKey(participant)) {
                throw new IllegalArgumentException("Participants must be different");
            }

            scores.put(participant, 0);
        }
    }

    /**
     * Добавляет указанное количество очков участнику.
     *
     * Количество очков может быть отрицательным, т.к.
     * по правилам Канасты команда может терять очки за раунд.
     *
     * @param participant участник, которому начисляются очки
     * @param points количество начисляемых или снимаемых очков
     * @throws IllegalArgumentException если участник равен null
     * или отсутствует в таблице
     */
    public void addPoints(T participant, int points) {
        if (participant == null || !scores.containsKey(participant)) {
            throw new IllegalArgumentException("Participant is not present in the scoreboard");
        }

        scores.put(participant, scores.get(participant) + points);
    }

    /**
     * Возвращает количество очков участника.
     *
     * @param participant участник, очки которого нужно получить
     * @return количество очков участника
     * @throws IllegalArgumentException если участник равен null
     * или отсутствует в таблице
     */
    public int getScore(T participant) {
        if (participant == null || !scores.containsKey(participant)) {
            throw new IllegalArgumentException("Participant is not present in the scoreboard");
        }

        return scores.get(participant);
    }

    /**
     * Возвращает неизменяемую копию всей таблицы очков.
     *
     * @return таблица участников и их очков
     */
    public Map<T, Integer> getScores() {
        return Map.copyOf(scores);
    }
}
