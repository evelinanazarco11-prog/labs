
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import javax.swing.Timer;
import javax.swing.SwingUtilities;

public class PrintManager {

    private final Queue<Document> queue = new LinkedList<>();
    private final List<Document> documents = new ArrayList<>();

    private final MemoryManager memoryManager;
    private final ReplacementManager replacementManager;
    private final ActivityLogger logger;
    private final Runnable onUpdate;

    private Document currentDocument;
    private Timer timer;

    private int preparationStage = 0;
    private long nextOrder = 1;

    private boolean paused = false;

    private String stageDescription =
            "Așteaptă începerea procesării.";

    public PrintManager(MemoryManager memoryManager,
                        ReplacementManager replacementManager,
                        ActivityLogger logger,
                        Runnable onUpdate) {

        this.memoryManager = memoryManager;
        this.replacementManager = replacementManager;
        this.logger = logger;
        this.onUpdate = onUpdate;
    }

    public void addDocument(File file, int pages) {

        Document document = new Document(file, pages, nextOrder++);

        if (document.getMemoryMB() > 512) {
            logger.log("Documentul " + document.getName()
                    + " depășește memoria disponibilă.");
            onUpdate.run();
            return;
        }

        documents.add(document);
        queue.add(document);

        logger.log("Document adăugat: " + document.getName()
                + ". Memorie calculată: "
                + document.getMemoryMB() + " MB.");

        onUpdate.run();
    }

    public void removeDocument(Document document) {

        if (document == currentDocument) {
            logger.log("Ștergere refuzată: documentul este în procesare.");
            onUpdate.run();
            return;
        }

        if (documents.remove(document)) {

            queue.remove(document);

            logger.log("Document eliminat din aplicație: "
                    + document.getName());

            onUpdate.run();
        }
    }

    public void replaceDocument(File file, int pages, String algorithm) {

        Document oldDocument =
                replacementManager.selectDocument(documents, algorithm);

        if (oldDocument == null) {
            logger.log("Înlocuire imposibilă: nu există documente finalizate.");
            onUpdate.run();
            return;
        }

        Document newDocument = new Document(file, pages, nextOrder++);

        if (newDocument.getMemoryMB() > 512) {
            logger.log("Documentul nou depășește memoria disponibilă.");
            onUpdate.run();
            return;
        }

        documents.remove(oldDocument);

        documents.add(newDocument);
        queue.add(newDocument);

        logger.log("Algoritm de înlocuire: " + algorithm + ".");
        logger.log("Document înlocuit: " + oldDocument.getName() + ".");
        logger.log("Document nou adăugat: " + newDocument.getName() + ".");

        onUpdate.run();
    }

    public List<Document> getDocuments() {
        return documents;
    }

    public void registerDocumentUse(Document document) {

        if (document.getStatus().equals("Finalizat")) {
            document.registerUse();

            logger.log("Document consultat: " + document.getName());
        }
    }

    public void startProcessing() {

        if (currentDocument != null) {
            return;
        }

        paused = false;
        processNextDocument();
    }

    private void processNextDocument() {

        if (queue.isEmpty()) {

            stageDescription = "Toate documentele au fost procesate.";
            onUpdate.run();
            return;
        }

        currentDocument = queue.peek();

        if (currentDocument.getStatus().equals("Memorie insuficientă")) {
            currentDocument = null;
            stageDescription = "Eliminați sau reîncercați documentul cu memorie insuficientă.";
            onUpdate.run();
            return;
        }

        currentDocument.setStatus("În pregătire");
        currentDocument.setProgress(0);
        currentDocument.setCurrentPage(0);

        preparationStage = 0;

        logger.log("Începe pregătirea: " + currentDocument.getName());

        stageDescription = "Se verifică memoria disponibilă.";

        timer = new Timer(3000, event -> updateProcessing());
        timer.start();

        onUpdate.run();
    }

    private void updateProcessing() {

        if (paused || currentDocument == null) {
            return;
        }

        if (preparationStage == 0) {

            stageDescription = "Se verifică memoria disponibilă.";

            logger.log(stageDescription);
            preparationStage++;

        } else if (preparationStage == 1) {

            stageDescription = "Se caută un bloc de memorie potrivit.";

            logger.log(stageDescription);
            preparationStage++;

        } else if (preparationStage == 2) {

            stageDescription = "Se alocă "
                    + currentDocument.getMemoryMB() + " MB.";

            logger.log(stageDescription);

            boolean allocated = memoryManager.allocate(currentDocument);

            if (!allocated) {

                timer.stop();

                currentDocument.setStatus("Memorie insuficientă");

                logger.log("Alocare nereușită pentru "
                        + currentDocument.getName() + ".");

                currentDocument = null;

                stageDescription = "Nu există un bloc liber suficient de mare.";

                onUpdate.run();
                return;
            }

            logger.log("Memorie alocată pentru "
                    + currentDocument.getName() + ".");

            preparationStage++;

        } else if (preparationStage == 3) {

            currentDocument.setStatus("În imprimare");

            timer.setDelay(1500);
            timer.setInitialDelay(1500);

            logger.log("Începe imprimarea: "
                    + currentDocument.getName());

            stageDescription = "Documentul este în curs de imprimare.";

            preparationStage++;
        }

        if (currentDocument != null
                && currentDocument.getStatus().equals("În imprimare")) {

            int page = currentDocument.getCurrentPage() + 1;

            currentDocument.setCurrentPage(page);

            int progress = (int) (page * 100.0
                    / currentDocument.getPages());

            currentDocument.setProgress(progress);

            if (page == currentDocument.getPages()) {
                finishCurrentDocument();
            }
        }

        onUpdate.run();
    }

    private void finishCurrentDocument() {

        timer.stop();

        currentDocument.setProgress(100);
        currentDocument.setStatus("Finalizat");
        currentDocument.registerUse();

        memoryManager.release(currentDocument);

        logger.log("Document finalizat: "
                + currentDocument.getName());

        logger.log("Memorie eliberată: "
                + currentDocument.getMemoryMB() + " MB.");

        queue.remove(currentDocument);
        currentDocument = null;

        stageDescription =
                "Document finalizat. Memoria a fost eliberată.";

        onUpdate.run();

        SwingUtilities.invokeLater(this::processNextDocument);
    }

    public void setMemoryAlgorithm(String algorithm) {

        memoryManager.setAlgorithm(algorithm);

        logger.log("Algoritm de alocare selectat: " + algorithm);

        onUpdate.run();
    }

    public void setPaused(boolean paused) {

        this.paused = paused;

        if (timer != null && currentDocument != null) {

            if (paused) {
                timer.stop();
                stageDescription = "Simularea este în pauză.";
            } else {
                timer.start();
                stageDescription = "Simularea a fost reluată.";
            }
        }

        logger.log(paused
                ? "Simulare oprită temporar."
                : "Simulare continuată.");

        onUpdate.run();
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isProcessing() {
        return currentDocument != null;
    }

    public String getStageDescription() {
        return stageDescription;
    }

    public String getMemoryInformation() {
        return memoryManager.getInformation();
    }
}
