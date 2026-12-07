import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/** Лабораторная по Stream / Optional / java.time, вариант 12 (Exhibit). */
public class Main {

    private static final LocalDate OPENING = LocalDate.of(2026, 12, 20);

    static List<Exhibit> sampleExhibits() {
        return Arrays.asList(
                new Exhibit("Мона Лиза", "Зал 1", 16),
                new Exhibit("Ваза амфора", "Зал 2", 5),
                new Exhibit("Рыцарские доспехи", "Зал 3", 15),
                new Exhibit("Ночной дозор", "Зал 1", 17),
                new Exhibit("Ваза амфора", "Зал 3", 5),
                new Exhibit("Мумия кошки", "Зал 2", 4),
                new Exhibit("Мыслитель", "Зал 1", 19),
                new Exhibit("Меч самурая", "Зал 3", 14),
                new Exhibit("Звёздная ночь", "Зал 1", 19),
                new Exhibit("Телефон Белла", "Зал 4", 19),
                new Exhibit("Первый компьютер", "Зал 4", 20),
                new Exhibit("Скульптура Давида", "Зал 2", 16));
    }

    private static void demoOptional(String label, List<Exhibit> list) {
        System.out.println("\n--- findBest: " + label + " ---");
        Optional<Exhibit> best = ExhibitAnalytics.findBest(list);

        // Optional.map + Optional.orElse
        System.out.println("Отчёт (map + orElse): " + ExhibitAnalytics.bestReport(best));

        // Optional.orElseThrow
        try {
            Exhibit e = ExhibitAnalytics.bestOrThrow(best);
            System.out.println("Объект (orElseThrow): " + e);
        } catch (NoSuchElementException ex) {
            System.out.println("Исключение: " + ex.getClass().getName() + " — " + ex.getMessage());
        }
    }

    public static void main(String[] args) {
        List<Exhibit> exhibits = sampleExhibits();
        System.out.println("Экспонатов в списке: " + exhibits.size());

        // 1. filter + map + sort
        System.out.println("\n1) Век >= 19, названия по возрастанию: "
                + ExhibitAnalytics.titlesFromCentury(exhibits, 19));

        // 2. агрегаты
        System.out.printf("%n2) Средний век: %.2f, сумма: %d, экспонатов в Зале 1: %d%n",
                ExhibitAnalytics.averageCentury(exhibits),
                ExhibitAnalytics.sumCenturies(exhibits),
                ExhibitAnalytics.countInHall(exhibits, "Зал 1"));

        // 3. anyMatch / allMatch
        System.out.println("\n3) Есть экспонат из 20 века: " + ExhibitAnalytics.anyFromCentury(exhibits, 20));
        System.out.println("   Все экспонаты из 19+ века:  " + ExhibitAnalytics.allFromCentury(exhibits, 19));

        // groupingBy
        System.out.println("\nГруппировка по залам:");
        ExhibitAnalytics.groupByHall(exhibits).forEach((hall, list) -> {
            System.out.println("  " + hall + ":");
            list.forEach(e -> System.out.println("    " + e.getTitle() + " (" + e.getCentury() + ")"));
        });

        // Optional: исходный и пустой списки
        demoOptional("исходный список", exhibits);
        demoOptional("пустой список", Collections.<Exhibit>emptyList());

        // java.time
        LocalDate today = LocalDate.now();
        long days = ExhibitAnalytics.daysUntilOpening(today, OPENING);
        System.out.println("\njava.time: открытие выставки " + ExhibitAnalytics.openingInfo(OPENING));
        System.out.println(days >= 0
                ? "До открытия дней: " + days
                : "Выставка открыта уже дней: " + (-days));

        // Files.lines + Stream
        Path file = Paths.get(args.length > 0 ? args[0] : "exhibits.txt");
        try {
            List<Exhibit> fromFile = ExhibitAnalytics.loadFromFile(file);
            System.out.println("\nИз файла " + file + " прочитано корректных строк: " + fromFile.size());
            System.out.println("Век >= 19: " + ExhibitAnalytics.titlesFromCentury(fromFile, 19));
            System.out.println("Лучший: " + ExhibitAnalytics.bestReport(ExhibitAnalytics.findBest(fromFile)));
        } catch (NoSuchFileException e) {
            System.err.println("Файл не найден: " + e.getFile());
        } catch (IOException e) {
            System.err.println("Ошибка ввода-вывода: " + e.getMessage());
        }
    }
}
