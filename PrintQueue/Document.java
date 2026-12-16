
import java.io.File;

public class Document {
    private final File file;
    private final String name;
    private final int pages;
    private final int memoryMB;
    private final long addedOrder;

    private int priority;
    private String status;
    private int progress;
    private long lastUsed;
    private int usageCount;

    private static long counter = 0;

    public Document(File file, int pages, int memoryMB, int priority) {
        if (file == null || pages <= 0 || memoryMB <= 0) {
            throw new IllegalArgumentException("Date invalide pentru document.");
        }

        this.file = file;
        this.name = file.getName();
        this.pages = pages;
        this.memoryMB = memoryMB;
        this.priority = priority;
        this.addedOrder = ++counter;

        this.status = "În așteptare";
        this.progress = 0;
        this.lastUsed = System.nanoTime();
        this.usageCount = 0;

        setPriority(priority);
    }

    public File getFile() { return file; }
    public String getName() { return name; }
    public int getPages() { return pages; }
    public int getMemoryMB() { return memoryMB; }
    public long getAddedOrder() { return addedOrder; }

    public int getPriority() { return priority; }

    public void setPriority(int priority) {
        if (priority < 1 || priority > 3) {
            throw new IllegalArgumentException(
                    "Prioritatea trebuie să fie între 1 și 3."
            );
        }
        this.priority = priority;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getProgress() { return progress; }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
    }

    public long getLastUsed() { return lastUsed; }

    public void updateLastUsed() {
        lastUsed = System.nanoTime();
    }

    public int getUsageCount() { return usageCount; }

    public void registerUse() {
        usageCount++;
        updateLastUsed();
    }
}
