
import java.io.File;
import java.util.Comparator;
import java.util.List;

public class ReplacementManager {

    public Document replaceDocument(
            List<Document> documents,
            File newFile,
            int pages,
            int memoryMB,
            int priority,
            String algorithm) {

        Document victim = findVictim(documents, algorithm);

        if (victim == null) {
            return null;
        }

        Document replacement = new Document(
                newFile, pages, memoryMB, priority
        );

        int index = documents.indexOf(victim);
        documents.set(index, replacement);

        return replacement;
    }

    private Document findVictim(
            List<Document> documents, String algorithm) {

        List<Document> completed = documents.stream()
                .filter(d -> "Finalizat".equals(d.getStatus()))
                .toList();

        if (completed.isEmpty()) {
            return null;
        }

        switch (algorithm) {
            case "FIFO":
                return completed.stream()
                        .min(Comparator.comparingLong(
                                Document::getAddedOrder))
                        .orElse(null);

            case "LRU":
                return completed.stream()
                        .min(Comparator.comparingLong(
                                Document::getLastUsed))
                        .orElse(null);

            case "LFU":
                return completed.stream()
                        .min(Comparator.comparingInt(
                                        Document::getUsageCount)
                                .thenComparingLong(
                                        Document::getAddedOrder))
                        .orElse(null);

            default:
                throw new IllegalArgumentException(
                        "Algoritm de înlocuire necunoscut."
                );
        }
    }
}
