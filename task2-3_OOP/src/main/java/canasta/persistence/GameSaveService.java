package canasta.persistence;

import canasta.game.Game;
import canasta.persistence.dto.GameData;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Сервис для сохранения и загрузки игровых партий в формате JSON.
 * Использует GameSaveMapper для преобразования игровых объектов в DTO и из DTO,
 * и библиотеку Jackson для записи и чтения JSON-файлов.
 */
public class GameSaveService {
    private final ObjectMapper objectMapper;

    /**
     * Создаёт сервис сохранения и загрузки партий.
     * Настраивает Jackson для форматированного вывода JSON.
     */
    public GameSaveService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Сохраняет игровую партию в JSON-файл.
     * Сначала преобразует партию в GameData, затем записывает данные в указанный файл.
     * Если родительская директория отсутствует, она будет создана автоматически.
     *
     * @param game игровая партия для сохранения
     * @param path путь к JSON-файлу
     * @throws IllegalArgumentException если партия или путь равны null
     * @throws IOException если произошла ошибка при создании директории
     * или записи файла
     */
    public void save(Game game, Path path) throws IOException {
        if (game == null || path == null) {
            throw new IllegalArgumentException("Game and path cannot be null");
        }

        Path parent = path.toAbsolutePath().getParent();
        Files.createDirectories(parent);

        GameData data = GameSaveMapper.toGameData(game);

        objectMapper.writeValue(path.toFile(), data);
    }

    /**
     * Загружает игровую партию из JSON-файла.
     * Сначала считывает данные в GameData, затем преобразует их
     * в полноценный игровой объект с помощью GameSaveMapper.
     *
     * @param path путь к JSON-файлу
     * @return восстановленная игровая партия
     * @throws IllegalArgumentException если путь равен null
     * @throws IOException если файл не существует, повреждён
     * или произошла ошибка чтения JSON
     */
    public Game load(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Path cannot be null");
        }

        GameData data = objectMapper.readValue(path.toFile(), GameData.class);

        return GameSaveMapper.fromGameData(data);
    }
}
