
import javax.swing.Timer;
import java.util.*;
import java.util.function.Consumer;

public class PrintManager {

    private final MemoryManager memoryManager;
    private final ActivityLogger logger;
    private final Runnable refresh;
    private final Consumer<String> stageListener;

    private final Queue<Document> queue = new LinkedList<>();

    private Timer timer;
    private Document currentDocument;
    private String memoryAlgorithm;

    private int phase = 0;
    private int currentPage = 0;
    private boolean paused = false;
    private boolean running = false;

    public PrintManager(
            MemoryManager memoryManager,
            ActivityLogger logger,
            Runnable refresh,
            Consumer<String> stageListener) {

        this.memoryManager = memoryManager;
        this.logger = logger;
        this.refresh = refresh;
        this.stageListener = stageListener;
    }

    public List<Document> sortDocuments(
            List<Document> documents, String algorithm) {

        List<Document> ordered = new ArrayList<>(documents);

        switch (algorithm) {
            case "FCFS":
                break;

            case "SJF":
                ordered.sort(
                        Comparator.comparingInt(Document::getPages)
                );
                break;

            case "Priority":
                ordered.sort(
                        Comparator.comparingInt(Document::getPriority)
                                .reversed()
                );
                break;

            default:
                throw new IllegalArgumentException(
                        "Algoritm de planificare necunoscut."
                );
        }

        return ordered;
    }

    public void start(
            List<Document> documents,
            String schedulingAlgorithm,
            String memoryAlgorithm) {

        if (running) {
            return;
        }

        List<Document> ordered =
                sortDocuments(documents, schedulingAlgorithm);

        queue.clear();

        for (Document document : ordered) {
            if ("În așteptare".equals(document.getStatus())
                    || "Memorie insuficientă".equals(document.getStatus())) {
                document.setStatus("În așteptare");
                document.setProgress(0);
                queue.add(document);
            }
        }

        if (queue.isEmpty()) {
            logger.log("Nu există documente în așteptare.");
            refresh.run();
            return;
        }

        this.memoryAlgorithm = memoryAlgorithm;
        running = true;
        paused = false;

        logger.log("Planificare selectată: " + schedulingAlgorithm);
        logger.log("Algoritm de memorie: " + memoryAlgorithm);

        nextDocument();
    }

    private void nextDocument() {
        if (queue.isEmpty()) {
            running = false;
            currentDocument = null;
            showStage("Imprimarea tuturor documentelor s-a încheiat.");
            logger.log("Coada de imprimare a fost procesată.");
            refresh.run();
            return;
        }

        currentDocument = queue.poll();
        currentPage = 0;
        phase = 0;

        currentDocument.setStatus("Se pregătește");
        showStage("Verificarea memoriei pentru: "
                + currentDocument.getName());

        logger.log("Pregătire document: " + currentDocument.getName());
        refresh.run();

        startTimer(3000, this::nextMemoryPhase);
    }

    private void nextMemoryPhase() {
        if (currentDocument == null) {
            return;
        }

        phase++;

        if (phase == 1) {
            showStage("Căutarea unui bloc de memorie...");
            logger.log("Căutare bloc de memorie.");
            startTimer(3000, this::nextMemoryPhase);

        } else if (phase == 2) {
            showStage("Alocarea memoriei...");
            logger.log("Alocare memorie pentru "
                    + currentDocument.getName());

            startTimer(3000, this::allocateMemory);

        } else {
            allocateMemory();
        }
    }

    private void allocateMemory() {
        if (currentDocument == null) {
            return;
        }

        boolean success = memoryManager.allocate(
                currentDocument, memoryAlgorithm
        );

        if (!success) {
            currentDocument.setStatus("Memorie insuficientă");

            logger.log("Memorie insuficientă pentru "
                    + currentDocument.getName());

            refresh.run();
            nextDocument();
            return;
        }

        currentDocument.setStatus("Se imprimă");
        logger.log("Memorie alocată: "
                + currentDocument.getMemoryMB() + " MB.");

        showStage("Imprimare: " + currentDocument.getName());
        refresh.run();

        printNextPage();
    }

    private void printNextPage() {
        if (currentDocument == null) {
            return;
        }

        if (currentPage >= currentDocument.getPages()) {
            finishDocument();
            return;
        }

        startTimer(1500, () -> {
            currentPage++;

            int progress = (int) (
                    currentPage * 100.0 /
                            currentDocument.getPages()
            );

            currentDocument.setProgress(progress);
            showStage("Se imprimă pagina " + currentPage
                    + " din " + currentDocument.getPages()
                    + ": " + currentDocument.getName());

            refresh.run();
            printNextPage();
        });
    }

    private void finishDocument() {
        currentDocument.setProgress(100);
        currentDocument.setStatus("Finalizat");
        currentDocument.registerUse();

        memoryManager.release(currentDocument);

        logger.log("Document finalizat: "
                + currentDocument.getName());

        logger.log("Memoria a fost eliberată.");

        refresh.run();
        currentDocument = null;
        nextDocument();
    }

    private void startTimer(int delay, Runnable action) {
        if (timer != null) {
            timer.stop();
        }

        timer = new Timer(delay, e -> action.run());
        timer.setRepeats(false);

        if (!paused) {
            timer.start();
        }
    }

    public void pause() {
        if (!running || paused) {
            return;
        }

        paused = true;

        if (timer != null) {
            timer.stop();
        }

        showStage("Imprimarea este întreruptă.");
        logger.log("Imprimare întreruptă.");
    }

    public void resume() {
        if (!running || !paused) {
            return;
        }

        paused = false;
        logger.log("Imprimare reluată.");

        if (timer != null) {
            timer.start();
        } else if (currentDocument != null) {
            printNextPage();
        }
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isPaused() {
        return paused;
    }

    private void showStage(String message) {
        if (stageListener != null) {
            stageListener.accept(message);
        }
    }
}
