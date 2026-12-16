
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ActivityLogger {

    private final List<String> entries = new ArrayList<>();
    private final Consumer<String> listener;

    public ActivityLogger(Consumer<String> listener) {
        this.listener = listener;
    }

    public void log(String message) {
        String entry = "[" +
                java.time.LocalTime.now().withNano(0) +
                "] " + message;

        entries.add(entry);

        if (listener != null) {
            listener.accept(entry);
        }
    }

    public List<String> getEntries() {
        return new ArrayList<>(entries);
    }

    public void clear() {
        entries.clear();

        if (listener != null) {
            listener.accept("Jurnalul a fost golit.");
        }
    }
}
