import java.util.Objects;

/** Сущность варианта 12: Exhibit(title, hall, century). */
public final class Exhibit {

    private final String title;
    private final String hall;
    private final int century;

    public Exhibit(String title, String hall, int century) {
        this.title = Objects.requireNonNull(title, "title");
        this.hall = Objects.requireNonNull(hall, "hall");
        this.century = century;
    }

    public String getTitle() {
        return title;
    }

    public String getHall() {
        return hall;
    }

    public int getCentury() {
        return century;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Exhibit)) {
            return false;
        }
        Exhibit other = (Exhibit) o;
        return century == other.century
                && title.equals(other.title)
                && hall.equals(other.hall);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, hall, century);
    }

    @Override
    public String toString() {
        return "Exhibit{title='" + title + "', hall='" + hall + "', century=" + century + "}";
    }
}
