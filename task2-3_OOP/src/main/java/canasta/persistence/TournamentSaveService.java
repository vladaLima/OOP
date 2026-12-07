package canasta.persistence;

import canasta.persistence.dto.TournamentData;
import canasta.simulation.TournamentSimulator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Сервис для сохранения результатов турнира в JSON-файл.
 * Сохраняет состояния всех партий и общую статистику турнира.
 */
public class TournamentSaveService {

    private final ObjectMapper objectMapper;

    /**
     * Создаёт сервис сохранения результатов турнира.
     */
    public TournamentSaveService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Сохраняет все партии и статистику турнира в JSON-файл.
     *
     * @param result результаты турнира
     * @param seed начальный seed турнира
     * @param path путь к JSON-файлу
     * @throws IllegalArgumentException если аргументы равны null
     * @throws IOException если произошла ошибка записи файла
     */
    public void save(TournamentSimulator.TournamentResult result, long seed, Path path) throws IOException {
        if (result == null || path == null) {
            throw new IllegalArgumentException("Tournament result and path cannot be null");
        }

        TournamentData data = new TournamentData(
                result.games(),
                result.gamesCount(),
                seed,
                result.conservativeWins(),
                result.aggressiveWins(),
                result.getConservativeWinRate(),
                result.getAggressiveWinRate()
        );

        Path parent = path.toAbsolutePath().getParent();
        Files.createDirectories(parent);

        objectMapper.writeValue(path.toFile(), data);
    }
}