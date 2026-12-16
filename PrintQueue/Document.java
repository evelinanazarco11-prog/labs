
import java.io.File;

public class Document {

    private final File file;
    private final int pages;
    private final int memoryMB;

    private String status;
    private int progress;
    private int currentPage;

    private final long order;
    private long lastUsed;
    private int usageCount;

    public Document(File file, int pages, long order) {

        this.file = file;
        this.pages = pages;
        this.order = order;

        // Dimensiunea fișierului, rotunjită în sus la MB.
        long fileMB = Math.max(1,
                (file.length() + 1024 * 1024 - 1) / (1024 * 1024));

        // Memoria simulată reprezintă de două ori dimensiunea fișierului.
        this.memoryMB = (int) (fileMB * 2);

        this.status = "În așteptare";
        this.progress = 0;
        this.currentPage = 0;

        this.lastUsed = System.currentTimeMillis();
        this.usageCount = 0;
    }

    public File getFile() {
        return file;
    }

    public String getName() {
        return file.getName();
    }

    public int getPages() {
        return pages;
    }

    public int getMemoryMB() {
        return memoryMB;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public long getOrder() {
        return order;
    }

    public long getLastUsed() {
        return lastUsed;
    }

    public int getUsageCount() {
        return usageCount;
    }

    public void registerUse() {
        usageCount++;
        lastUsed = System.currentTimeMillis();
    }
}
