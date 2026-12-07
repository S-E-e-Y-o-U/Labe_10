import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ExhibitAnalyticsTest {

    private final List<Exhibit> exhibits = Main.sampleExhibits();
    private final List<Exhibit> empty = Collections.emptyList();

    // ---------- данные ----------

    @Test
    void sampleHasAtLeastTenElements() {
        assertTrue(exhibits.size() >= 10);
    }

    // ---------- конвейер 1: filter + map + sort ----------

    @Test
    void titlesFromCentury_filtersMapsAndSortsAscending() {
        assertEquals(
                Arrays.asList("Звёздная ночь", "Мыслитель", "Первый компьютер", "Телефон Белла"),
                ExhibitAnalytics.titlesFromCentury(exhibits, 19));
    }

    @Test
    void titlesFromCentury_thresholdIsInclusive() {
        assertEquals(Collections.singletonList("Первый компьютер"),
                ExhibitAnalytics.titlesFromCentury(exhibits, 20));
    }

    @Test
    void titlesFromCentury_nothingMatches_returnsEmptyList() {
        assertTrue(ExhibitAnalytics.titlesFromCentury(exhibits, 21).isEmpty());
        assertTrue(ExhibitAnalytics.titlesFromCentury(empty, 19).isEmpty());
    }

    @Test
    void titlesFromCentury_doesNotModifySource() {
        int before = exhibits.size();
        ExhibitAnalytics.titlesFromCentury(exhibits, 1);
        assertEquals(before, exhibits.size());
    }

    // ---------- конвейер 2: агрегаты ----------

    @Test
    void averageCentury_isCorrect() {
        assertEquals(169.0 / 12, ExhibitAnalytics.averageCentury(exhibits), 1e-9);
    }

    @Test
    void averageCentury_emptyList_isZero() {
        assertEquals(0.0, ExhibitAnalytics.averageCentury(empty), 1e-9);
    }

    @Test
    void sumCenturies_isCorrect() {
        assertEquals(169, ExhibitAnalytics.sumCenturies(exhibits));
        assertEquals(0, ExhibitAnalytics.sumCenturies(empty));
    }

    @Test
    void countInHall_isCorrect() {
        assertEquals(4, ExhibitAnalytics.countInHall(exhibits, "Зал 1"));
        assertEquals(3, ExhibitAnalytics.countInHall(exhibits, "Зал 2"));
        assertEquals(0, ExhibitAnalytics.countInHall(exhibits, "Зал 99"));
    }

    // ---------- конвейер 3: anyMatch / allMatch ----------

    @Test
    void anyFromCentury_works() {
        assertTrue(ExhibitAnalytics.anyFromCentury(exhibits, 20));
        assertFalse(ExhibitAnalytics.anyFromCentury(exhibits, 21));
        assertFalse(ExhibitAnalytics.anyFromCentury(empty, 1));
    }

    @Test
    void allFromCentury_works() {
        assertTrue(ExhibitAnalytics.allFromCentury(exhibits, 4));
        assertFalse(ExhibitAnalytics.allFromCentury(exhibits, 19));
        assertTrue(ExhibitAnalytics.allFromCentury(empty, 100)); // для пустого списка allMatch == true
    }

    // ---------- groupingBy ----------

    @Test
    void groupByHall_groupsAllExhibits() {
        Map<String, List<Exhibit>> groups = ExhibitAnalytics.groupByHall(exhibits);

        assertEquals(Arrays.asList("Зал 1", "Зал 2", "Зал 3", "Зал 4"),
                Arrays.asList(groups.keySet().toArray()));
        assertEquals(4, groups.get("Зал 1").size());
        assertEquals(3, groups.get("Зал 2").size());
        assertEquals(3, groups.get("Зал 3").size());
        assertEquals(2, groups.get("Зал 4").size());
        assertEquals(exhibits.size(),
                groups.values().stream().mapToInt(List::size).sum());
        groups.forEach((hall, list) ->
                assertTrue(list.stream().allMatch(e -> e.getHall().equals(hall))));
    }

    @Test
    void groupByHall_emptyList_givesEmptyMap() {
        assertTrue(ExhibitAnalytics.groupByHall(empty).isEmpty());
    }

    // ---------- findBest + Optional (map / orElse / orElseThrow) ----------

    @Test
    void findBest_returnsMaxCentury() {
        assertEquals(Optional.of(new Exhibit("Первый компьютер", "Зал 4", 20)),
                ExhibitAnalytics.findBest(exhibits));
    }

    @Test
    void findBest_emptyList_returnsEmptyOptional() {
        assertEquals(Optional.empty(), ExhibitAnalytics.findBest(empty));
    }

    @Test
    void bestReport_nonEmpty_containsTitleAndCentury() {
        String report = ExhibitAnalytics.bestReport(ExhibitAnalytics.findBest(exhibits));
        assertEquals("Первый компьютер (20 век)", report);
    }

    @Test
    void bestReport_empty_returnsNoData() {
        assertEquals("Нет данных", ExhibitAnalytics.bestReport(ExhibitAnalytics.findBest(empty)));
    }

    @Test
    void bestOrThrow_nonEmpty_returnsObject() {
        Exhibit best = ExhibitAnalytics.bestOrThrow(ExhibitAnalytics.findBest(exhibits));
        assertEquals("Первый компьютер", best.getTitle());
        assertEquals(20, best.getCentury());
    }

    @Test
    void bestOrThrow_empty_throwsWithMessage() {
        NoSuchElementException ex = assertThrows(NoSuchElementException.class,
                () -> ExhibitAnalytics.bestOrThrow(ExhibitAnalytics.findBest(empty)));
        assertEquals("Нет данных для выбора лучшего объекта", ex.getMessage());
    }

    @Test
    void reportAndThrowResult_matchSameSearchResult() {
        Optional<Exhibit> best = ExhibitAnalytics.findBest(exhibits);
        String report = ExhibitAnalytics.bestReport(best);
        Exhibit obj = ExhibitAnalytics.bestOrThrow(best);

        assertEquals(obj.getTitle() + " (" + obj.getCentury() + " век)", report);
    }

    // ---------- java.time ----------

    @Test
    void daysUntilOpening_future_past_andToday() {
        LocalDate opening = LocalDate.of(2026, 12, 20);

        assertEquals(13, ExhibitAnalytics.daysUntilOpening(LocalDate.of(2026, 12, 7), opening));
        assertEquals(0, ExhibitAnalytics.daysUntilOpening(opening, opening));
        assertEquals(-5, ExhibitAnalytics.daysUntilOpening(LocalDate.of(2026, 12, 25), opening));
    }

    @Test
    void daysUntilOpening_handlesLeapYear() {
        assertEquals(2, ExhibitAnalytics.daysUntilOpening(
                LocalDate.of(2028, 2, 28), LocalDate.of(2028, 3, 1)));
        assertEquals(1, ExhibitAnalytics.daysUntilOpening(
                LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 1)));
    }

    @Test
    void openingInfo_containsFormattedDate() {
        assertTrue(ExhibitAnalytics.openingInfo(LocalDate.of(2026, 12, 20)).startsWith("20.12.2026 ("));
    }

    // ---------- Files.lines + Stream ----------

    private static final String FILE_CONTENT =
            "1;Мона Лиза;Зал 1;16\n"
                    + "2;Ваза амфора;Зал 2;5\n"
                    + "битая строка без разделителей\n"
                    + "3;Мыслитель;Зал 1;19\n"
                    + "4;Первый компьютер;Зал 4;20\n"
                    + "5;Рыцарские доспехи;Зал 4;abc\n"
                    + "6;;Зал 1;10\n"
                    + "x;Нет id;Зал 1;10\n"
                    + "7;Лишнее поле;Зал 1;10;extra\n"
                    + "8;Отрицательный;Зал 1;-3\n"
                    + "\n";

    private Path writeFile(Path dir, String content) throws IOException {
        Path f = dir.resolve("exhibits.txt");
        Files.write(f, content.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    void loadFromFile_skipsBrokenLines(@TempDir Path dir) throws IOException {
        List<Exhibit> loaded = ExhibitAnalytics.loadFromFile(writeFile(dir, FILE_CONTENT));

        assertEquals(Arrays.asList(
                new Exhibit("Мона Лиза", "Зал 1", 16),
                new Exhibit("Ваза амфора", "Зал 2", 5),
                new Exhibit("Мыслитель", "Зал 1", 19),
                new Exhibit("Первый компьютер", "Зал 4", 20)), loaded);
    }

    @Test
    void loadFromFile_thenAnalytics(@TempDir Path dir) throws IOException {
        List<Exhibit> loaded = ExhibitAnalytics.loadFromFile(writeFile(dir, FILE_CONTENT));

        assertEquals(Arrays.asList("Мыслитель", "Первый компьютер"),
                ExhibitAnalytics.titlesFromCentury(loaded, 19));
        assertEquals("Первый компьютер (20 век)",
                ExhibitAnalytics.bestReport(ExhibitAnalytics.findBest(loaded)));
    }

    @Test
    void loadFromFile_emptyFile_givesEmptyList(@TempDir Path dir) throws IOException {
        assertTrue(ExhibitAnalytics.loadFromFile(writeFile(dir, "")).isEmpty());
    }

    @Test
    void loadFromFile_missingFile_throwsNoSuchFile(@TempDir Path dir) {
        assertThrows(NoSuchFileException.class,
                () -> ExhibitAnalytics.loadFromFile(dir.resolve("nope.txt")));
    }

    @Test
    void loadFromFile_realFormatFromTask(@TempDir Path dir) throws IOException {
        String task = "1;Мона Лиза;Зал 1;16\n2;Ваза амфора;Зал 2;5\n3;Рыцарские доспехи;Зал 3;15\n"
                + "4;Ночной дозор;Зал 1;17\n5;Ваза амфора;Зал 3;5\n6;Мумия кошки;Зал 2;4\n"
                + "7;Мыслитель;Зал 1;19\n8;Меч самурая;Зал 3;14\nбитая строка без разделителей\n"
                + "9;Звёздная ночь;Зал 1;19\n10;Телефон Белла;Зал 4;19\n11;Первый компьютер;Зал 4;20\n"
                + "12;Скульптура Давида;Зал 2;16\n13;Рыцарские доспехи;Зал 4;abc\n";

        List<Exhibit> loaded = ExhibitAnalytics.loadFromFile(writeFile(dir, task));

        assertEquals(12, loaded.size());
        assertEquals(exhibits, loaded);
    }
}
