package canasta.console;

import canasta.game.Game;
import canasta.model.Player;
import canasta.model.Team;
import canasta.simulation.TournamentSimulator;

import java.util.List;
import java.util.Random;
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

    public void run() {
        System.out.println("          КАНАСТА");
        System.out.println();
        System.out.println("1. Начать обычную игру");
        System.out.println("2. Провести турнир ботов (1000 партий)");
        System.out.println();

        int choice = readMenuChoice();

        if (choice == 2) {
            runTournament();

            return;
        }

        long seed = readSeed();

        List<Player> players = createPlayers();
        List<Team> teams = createTeams(players);

        Game game = new Game(players, teams, new Random(seed));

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

            if (input.equals("1") || input.equals("2")) {
                return Integer.parseInt(input);
            }

            System.out.println("Введите 1 или 2");
        }
    }

    /**
     * Запускает турнир между стратегиями ботов и отображает его результаты.
     */
    private void runTournament() {
        long seed = readSeed();

        TournamentSimulator simulator = new TournamentSimulator();

        TournamentSimulator.TournamentResult result = simulator.simulateTournament(1000, seed);

        ConsoleRenderer renderer = new ConsoleRenderer();
        renderer.displayTournamentResult(result, seed);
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
