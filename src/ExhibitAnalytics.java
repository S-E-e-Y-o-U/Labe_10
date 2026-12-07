import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Вся аналитика варианта 12 (Exhibit) на Stream API, Optional и java.time. */
public final class ExhibitAnalytics {

    public static final String NO_DATA = "Нет данных";
    public static final String NO_BEST_MESSAGE = "Нет данных для выбора лучшего объекта";

    private ExhibitAnalytics() {
    }

    // ---------- Конвейер 1: filter + map + sort (century >= 19 -> title по возрастанию) ----------

    public static List<String> titlesFromCentury(List<Exhibit> exhibits, int minCentury) {
        return exhibits.stream()
                .filter(e -> e.getCentury() >= minCentury)
                .map(Exhibit::getTitle)
                .sorted()
                .collect(Collectors.toList());
    }

    // ---------- Конвейер 2: агрегаты (average / sum / count) ----------

    public static double averageCentury(List<Exhibit> exhibits) {
        return exhibits.stream()
                .mapToInt(Exhibit::getCentury)
                .average()
                .orElse(0.0);
    }

    public static int sumCenturies(List<Exhibit> exhibits) {
        return exhibits.stream()
                .mapToInt(Exhibit::getCentury)
                .sum();
    }

    public static long countInHall(List<Exhibit> exhibits, String hall) {
        return exhibits.stream()
                .filter(e -> e.getHall().equals(hall))
                .count();
    }

    // ---------- Конвейер 3: anyMatch / allMatch ----------

    public static boolean anyFromCentury(List<Exhibit> exhibits, int century) {
        return exhibits.stream().anyMatch(e -> e.getCentury() >= century);
    }

    public static boolean allFromCentury(List<Exhibit> exhibits, int century) {
        return exhibits.stream().allMatch(e -> e.getCentury() >= century);
    }

    // ---------- groupingBy по hall ----------

    public static Map<String, List<Exhibit>> groupByHall(List<Exhibit> exhibits) {
        return exhibits.stream()
                .collect(Collectors.groupingBy(Exhibit::getHall, TreeMap::new, Collectors.toList()));
    }

    // ---------- findBest: max century ----------

    public static Optional<Exhibit> findBest(List<Exhibit> exhibits) {
        return exhibits.stream().max(Comparator.comparingInt(Exhibit::getCentury));
    }

    /** Optional.map + Optional.orElse: строка отчёта. */
    public static String bestReport(Optional<Exhibit> best) {
        return best
                .map(e -> e.getTitle() + " (" + e.getCentury() + " век)")
                .orElse(NO_DATA);
    }

    /** Optional.orElseThrow: обязательный результат. */
    public static Exhibit bestOrThrow(Optional<Exhibit> best) {
        return best.orElseThrow(() -> new NoSuchElementException(NO_BEST_MESSAGE));
    }

    // ---------- java.time: дата открытия выставки ----------

    public static long daysUntilOpening(LocalDate today, LocalDate opening) {
        return ChronoUnit.DAYS.between(today, opening);
    }

    public static String openingInfo(LocalDate opening) {
        String dayOfWeek = opening.getDayOfWeek()
                .getDisplayName(TextStyle.FULL, Locale.forLanguageTag("ru"));
        return opening.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) + " (" + dayOfWeek + ")";
    }

    // ---------- Files.lines + Stream: файл exhibits.txt (id;title;hall;century) ----------

    /** Разбор одной строки; некорректные строки дают пустой Stream (пропускаются). */
    static Stream<Exhibit> parseLine(String line) {
        String[] parts = line.split(";");
        if (parts.length != 4) {
            return Stream.empty();
        }
        String title = parts[1].trim();
        String hall = parts[2].trim();
        if (title.isEmpty() || hall.isEmpty()) {
            return Stream.empty();
        }
        try {
            Integer.parseInt(parts[0].trim());
            int century = Integer.parseInt(parts[3].trim());
            if (century < 1) {
                return Stream.empty();
            }
            return Stream.of(new Exhibit(title, hall, century));
        } catch (NumberFormatException e) {
            return Stream.empty();
        }
    }

    public static List<Exhibit> loadFromFile(Path file) throws IOException {
        try (Stream<String> lines = Files.lines(file, StandardCharsets.UTF_8)) {
            return lines
                    .flatMap(ExhibitAnalytics::parseLine)
                    .collect(Collectors.toList());
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }
}
