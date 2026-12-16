
import java.util.List;

public class ReplacementManager {

    public Document selectDocument(List<Document> documents,
                                   String algorithm) {

        Document selected = null;

        for (Document document : documents) {

            if (!document.getStatus().equals("Finalizat")) {
                continue;
            }

            if (selected == null) {
                selected = document;
                continue;
            }

            switch (algorithm) {

                case "FIFO":
                    if (document.getOrder() < selected.getOrder()) {
                        selected = document;
                    }
                    break;

                case "LRU":
                    if (document.getLastUsed() < selected.getLastUsed()) {
                        selected = document;
                    }
                    break;

                case "LFU":
                    if (document.getUsageCount() < selected.getUsageCount()) {
                        selected = document;
                    }
                    break;
            }
        }

        return selected;
    }
}
