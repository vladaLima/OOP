package canasta.event;

import java.util.ArrayList;
import java.util.List;

/**
 * Журнал событий игры.
 *
 * Хранит события в порядке их возникновения.
 */
public class EventLog {
    private final List<GameEvent> events;

    /**
     * Создаёт пустой журнал событий.
     */
    public EventLog() {
        this.events = new ArrayList<>();
    }

    /**
     * Добавляет событие в журнал.
     *
     * @param event событие
     * @throws IllegalArgumentException если событие равно null
     */
    public void add(GameEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }

        events.add(event);
    }

    /**
     * Возвращает все события в порядке их возникновения.
     *
     * @return неизменяемый список событий
     */
    public List<GameEvent> getEvents() {
        return List.copyOf(events);
    }

    /**
     * Возвращает количество записанных событий.
     *
     * @return количество событий
     */
    public int size() {
        return events.size();
    }

    /**
     * Проверяет, пуст ли журнал.
     *
     * @return true, если событий нет
     */
    public boolean isEmpty() {
        return events.isEmpty();
    }

    /**
     * Удаляет все события из журнала.
     */
    public void clear() {
        events.clear();
    }
}
