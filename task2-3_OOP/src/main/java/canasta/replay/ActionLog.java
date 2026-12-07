package canasta.replay;

import java.util.ArrayList;
import java.util.List;

/**
 * Общий журнал действий партии.
 * Хранит действия всех игроков в порядке их возникновения и исходный снимок партии.
 */
public class ActionLog {
    private final List<GameAction> actions = new ArrayList<>();
    private ReplaySnapshot initialSnapshot;

    /**
     * Создаёт пустой журнал действий без исходного снимка.
     */
    public ActionLog() {
    }

    /**
     * Создаёт журнал с исходным снимком партии.
     *
     * @param initialSnapshot состояние до запуска первого раунда
     */
    public ActionLog(ReplaySnapshot initialSnapshot) {
        this.initialSnapshot = initialSnapshot;
    }

    /**
     * Устанавливает исходный снимок, только если он ещё не был задан.
     *
     * @param snapshot исходное состояние партии
     */
    public void setInitialSnapshotIfAbsent(ReplaySnapshot snapshot) {
        if (initialSnapshot == null) {
            initialSnapshot = snapshot;
        }
    }

    /**
     * Возвращает исходный снимок, с которого следует начинать воспроизведение.
     * Возвращает исходное состояние партии.
     *
     * @return Optional с исходным снимком или пустое значение
     */
    public ReplaySnapshot getInitialSnapshot() {
        return initialSnapshot;
    }

    /**
     * Добавляет новое действие в конец журнала.
     *
     * @param action действие игрока
     * @throws IllegalArgumentException если действие равно null
     */
    public void add(GameAction action) {
        if (action == null) {
            throw new IllegalArgumentException("Action cannot be null");
        }
        actions.add(action);
    }

    /**
     * Возвращает неизменяемую копию списка действий.
     *
     * @return действия в порядке их выполнения
     */
    public List<GameAction> getActions() {
        return List.copyOf(actions);
    }

    /**
     * Возвращает количество записанных действий.
     *
     * @return число действий
     */
    public int size() {
        return actions.size();
    }

    /**
     * Удаляет все действия, сохраняя исходный снимок партии.
     */
    public void clear() {
        actions.clear();
    }
}
