
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogger {

    private final List<String> entries = new ArrayList<>();

    public void log(String message) {

        String time = LocalTime.now().withNano(0).toString();

        entries.add("[" + time + "] " + message);
    }

    public String getLog() {

        if (entries.isEmpty()) {
            return "Nu există încă operații înregistrate.";
        }

        return String.join("\n", entries);
    }

    public void clear() {
        entries.clear();
        log("Jurnalul a fost resetat.");
    }
}
