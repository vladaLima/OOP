package canasta.console;

import canasta.game.Game;
import canasta.model.GameRandom;
import canasta.model.Player;
import canasta.model.Team;
import canasta.persistence.GameSaveService;
import canasta.persistence.TournamentSaveService;
import canasta.simulation.TournamentSimulator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/**
 * Точка сборки консольного приложения Канаста.
 *
 * Создаёт игроков, команды и игровую партию,
 * после чего передаёт управление ходами ConsoleController.
 */
public class ConsoleApplication {
    private final Scanner scanner;

    /**
     * Создаёт консольное приложение.
     */
    public ConsoleApplication() {
        this(new Scanner(System.in));
    }

    /**
     * Создаёт приложение с заданным источником ввода.
     *
     * @param scanner источник пользовательского ввода
     */
    public ConsoleApplication(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null");
        }

        this.scanner = scanner;
    }

    /**
     * Запускает консольное приложение Canasta.
     *
     * Предлагает пользователю выбрать режим работы:
     * начать новую игру, загрузить ранее сохранённую игру
     * или провести турнир ботов.
     *
     * При выборе загрузки восстанавливает состояние игры из JSON-файла.
     * При создании новой игры запрашивает seed генератора случайных чисел,
     * создаёт игроков, команды и новый объект игры.
     *
     * После выбора режима передаёт созданную или загруженную игру
     * в консольный контроллер для дальнейшего управления.
     */
    public void run() {
        System.out.println("          КАНАСТА");
        System.out.println();
        System.out.println("1. Начать новую игру");
        System.out.println("2. Загрузить сохранённую игру");
        System.out.println("3. Провести турнир ботов (1000 партий)");
        System.out.println();

        int choice = readMenuChoice();

        if (choice == 3) {
            runTournament();
            return;
        }

        Game game;

        if (choice == 2) {
            GameSaveService saveService = new GameSaveService();
            Path savePath = Path.of("saves", "canasta-save.json");

            try {
                game = saveService.load(savePath);
                System.out.println("Игра успешно загружена!");
            } catch (IOException | IllegalArgumentException exception) {
                System.out.println("Не удалось загрузить игру: " + exception.getMessage());
                return;
            }
        } else {
            long seed = readSeed();

            List<Player> players = createPlayers();
            List<Team> teams = createTeams(players);

            GameRandom random = new GameRandom(seed);
            game = new Game(players, teams, random);
        }

        ConsoleController controller = new ConsoleController(scanner, new ConsoleRenderer());

        controller.run(game);
    }

    /**
     * Запрашивает выбор режима работы приложения.
     *
     * @return номер выбранного режима
     */
    private int readMenuChoice() {
        while (true) {
            System.out.print("Выберите режим работы: ");

            String input = scanner.nextLine().trim();

            if (input.equals("1") || input.equals("2") || input.equals("3")) {
                return Integer.parseInt(input);
            }

            System.out.println("Введите 1, 2 или 3");
        }
    }

    /**
     * Запускает турнир между стратегиями ботов,
     * отображает его результаты и сохраняет все партии в JSON.
     */
    private void runTournament() {
        long seed = readSeed();

        TournamentSimulator simulator = new TournamentSimulator();

        TournamentSimulator.TournamentResult result = simulator.simulateTournament(1000, seed);

        ConsoleRenderer renderer = new ConsoleRenderer();
        renderer.displayTournamentResult(result, seed);

        TournamentSaveService saveService = new TournamentSaveService();

        try {
            saveService.save(result, seed, Path.of("saves", "tournament-results.json"));
            System.out.println("\nРезультаты турнира успешно сохранены!");
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сохранить результаты турнира", exception);
        }
    }

    /**
     * Создаёт четырёх игроков в порядке рассадки за столом:
     * Север, Восток, Юг, Запад.
     *
     * @return список игроков
     */
    private List<Player> createPlayers() {
        return List.of(
                new Player(1, "Север"),
                new Player(2, "Восток"),
                new Player(3, "Юг"),
                new Player(4, "Запад")
        );
    }

    /**
     * Создаёт две команды:
     * первая — Север и Юг;
     * вторая — Восток и Запад.
     *
     * @param players список четырёх игроков
     * @return список команд
     */
    private List<Team> createTeams(List<Player> players) {
        Team firstTeam = new Team(1, List.of(players.get(0), players.get(2)));
        Team secondTeam = new Team(2, List.of(players.get(1), players.get(3)));

        return List.of(firstTeam, secondTeam);
    }

    /**
     * Запрашивает начальное значение генератора случайных чисел.
     *
     * Использование seed позволяет повторить последовательность
     * случайных раздач при повторном запуске игры с тем же значением.
     *
     * @return начальное значение генератора
     */
    private long readSeed() {
        while (true) {
            System.out.print("Введите seed для генератора случайных чисел: ");

            String input = scanner.nextLine().trim();

            try {
                return Long.parseLong(input);
            } catch (NumberFormatException exception) {
                System.out.println("Введите целое число типа long.");
            }
        }
    }
}
