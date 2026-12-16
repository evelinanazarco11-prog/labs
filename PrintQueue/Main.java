
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Main extends JFrame {

    private final MemoryManager memoryManager;
    private final ReplacementManager replacementManager;
    private final ActivityLogger logger;
    private final PrintManager printManager;

    private final List<Document> documents = new ArrayList<>();

    private DefaultTableModel tableModel;
    private JTable documentTable;

    private JTextArea journalArea;
    private JLabel memoryLabel;
    private JLabel stageLabel;

    private JButton startButton;
    private JButton pauseButton;
    private JButton resumeButton;

    public Main() {
        setTitle("PrintQueue - Sistem de imprimare");
        setSize(1050, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        memoryManager = new MemoryManager();
        replacementManager = new ReplacementManager();

        logger = new ActivityLogger(message -> {
            if (journalArea != null) {
                journalArea.append(message + "\n");
            }
        });

        printManager = new PrintManager(
                memoryManager,
                logger,
                this::refreshInterface,
                message -> stageLabel.setText(message)
        );

        createInterface();
        refreshInterface();
    }

    private void createInterface() {
        setLayout(new BorderLayout(10, 10));

        JLabel title = new JLabel(
                "PrintQueue - Gestionarea imprimării",
                SwingConstants.CENTER
        );

        title.setFont(new Font("Arial", Font.BOLD, 22));
        add(title, BorderLayout.NORTH);

        String[] columns = {
                "Document",
                "Pagini",
                "Memorie (MB)",
                "Prioritate",
                "Stare",
                "Progres (%)"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        documentTable = new JTable(tableModel);
        documentTable.setRowHeight(25);

        JScrollPane tableScroll = new JScrollPane(documentTable);

        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
        centerPanel.add(tableScroll, BorderLayout.CENTER);

        stageLabel = new JLabel("Aplicația este pregătită.");
        centerPanel.add(stageLabel, BorderLayout.SOUTH);

        add(centerPanel, BorderLayout.CENTER);

        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.setPreferredSize(new Dimension(300, 0));

        memoryLabel = new JLabel();
        memoryLabel.setVerticalAlignment(SwingConstants.TOP);

        JPanel memoryPanel = new JPanel(new BorderLayout());
        memoryPanel.setBorder(
                BorderFactory.createTitledBorder("Gestionarea memoriei")
        );
        memoryPanel.add(memoryLabel, BorderLayout.CENTER);

        journalArea = new JTextArea();
        journalArea.setEditable(false);
        journalArea.setLineWrap(true);

        JScrollPane journalScroll = new JScrollPane(journalArea);

        JPanel journalPanel = new JPanel(new BorderLayout());
        journalPanel.setBorder(
                BorderFactory.createTitledBorder("Jurnalul activității")
        );
        journalPanel.add(journalScroll, BorderLayout.CENTER);

        JButton clearJournalButton = new JButton("Golește jurnalul");
        clearJournalButton.addActionListener(e -> {
            logger.clear();
            journalArea.setText("");
        });

        journalPanel.add(clearJournalButton, BorderLayout.SOUTH);

        rightPanel.add(memoryPanel, BorderLayout.NORTH);
        rightPanel.add(journalPanel, BorderLayout.CENTER);

        add(rightPanel, BorderLayout.EAST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));

        JButton addButton = new JButton("Adaugă document");
        JButton deleteButton = new JButton("Șterge document");
        JButton replaceButton = new JButton("Înlocuiește document");

        startButton = new JButton("Start imprimare");
        pauseButton = new JButton("Pauză");
        resumeButton = new JButton("Continuare");

        addButton.addActionListener(e -> addDocument());
        deleteButton.addActionListener(e -> deleteDocument());
        replaceButton.addActionListener(e -> replaceDocument());

        startButton.addActionListener(e -> startPrinting());
        pauseButton.addActionListener(e -> printManager.pause());
        resumeButton.addActionListener(e -> printManager.resume());

        buttons.add(addButton);
        buttons.add(deleteButton);
        buttons.add(replaceButton);
        buttons.add(startButton);
        buttons.add(pauseButton);
        buttons.add(resumeButton);

        add(buttons, BorderLayout.SOUTH);
    }

    private void addDocument() {
        JFileChooser chooser = new JFileChooser();

        int result = chooser.showOpenDialog(this);

        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        String pagesText = JOptionPane.showInputDialog(
                this, "Introduceți numărul de pagini:"
        );

        if (pagesText == null) {
            return;
        }

        try {
            int pages = Integer.parseInt(pagesText);

            if (pages <= 0) {
                throw new NumberFormatException();
            }

            String[] priorities = {
                    "1 - Scăzută",
                    "2 - Medie",
                    "3 - Ridicată"
            };

            String selected = (String) JOptionPane.showInputDialog(
                    this,
                    "Selectați prioritatea documentului:",
                    "Prioritate",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    priorities,
                    priorities[1]
            );

            if (selected == null) {
                return;
            }

            int priority = Integer.parseInt(
                    selected.substring(0, 1)
            );

            long fileSize = file.length();

            int memoryMB = (int) Math.max(
                    1,
                    Math.ceil((fileSize / (1024.0 * 1024.0)) * 2)
            );

            Document document = new Document(
                    file, pages, memoryMB, priority
            );

            documents.add(document);

            logger.log("Document adăugat: " + file.getName());
            logger.log("Memorie necesară: " + memoryMB + " MB.");
            logger.log("Prioritate: " + priority);

            refreshInterface();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Introduceți un număr valid de pagini.",
                    "Eroare",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void deleteDocument() {
        int row = documentTable.getSelectedRow();

        if (row == -1) {
            showMessage("Selectați un document.");
            return;
        }

        Document document = documents.get(
                documentTable.convertRowIndexToModel(row)
        );

        if ("Se imprimă".equals(document.getStatus())
                || "Se pregătește".equals(document.getStatus())) {
            showMessage("Documentul este în procesare și nu poate fi șters.");
            return;
        }

        documents.remove(document);

        logger.log("Document șters: " + document.getName());
        refreshInterface();
    }

    private void replaceDocument() {
        int row = documentTable.getSelectedRow();

        if (row == -1) {
            showMessage("Selectați documentul care va fi înlocuit.");
            return;
        }

        Document selected = documents.get(
                documentTable.convertRowIndexToModel(row)
        );

        if (!"Finalizat".equals(selected.getStatus())) {
            showMessage("Se pot înlocui doar documentele finalizate.");
            return;
        }

        String[] algorithms = {"FIFO", "LRU", "LFU"};

        String algorithm = (String) JOptionPane.showInputDialog(
                this,
                "Selectați algoritmul de înlocuire:",
                "Înlocuirea documentului",
                JOptionPane.QUESTION_MESSAGE,
                null,
                algorithms,
                algorithms[0]
        );

        if (algorithm == null) {
            return;
        }

        JFileChooser chooser = new JFileChooser();

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        String pagesText = JOptionPane.showInputDialog(
                this, "Introduceți numărul de pagini:"
        );

        if (pagesText == null) {
            return;
        }

        try {
            int pages = Integer.parseInt(pagesText);

            if (pages <= 0) {
                throw new NumberFormatException();
            }

            String[] priorities = {
                    "1 - Scăzută",
                    "2 - Medie",
                    "3 - Ridicată"
            };

            String selectedPriority = (String) JOptionPane.showInputDialog(
                    this,
                    "Selectați prioritatea:",
                    "Prioritate",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    priorities,
                    priorities[1]
            );

            if (selectedPriority == null) {
                return;
            }

            int priority = Integer.parseInt(
                    selectedPriority.substring(0, 1)
            );

            int memoryMB = (int) Math.max(
                    1,
                    Math.ceil(
                            (file.length() / (1024.0 * 1024.0)) * 2
                    )
            );

            Document replacement = replacementManager.replaceDocument(
                    documents,
                    file,
                    pages,
                    memoryMB,
                    priority,
                    algorithm
            );

            if (replacement == null) {
                showMessage("Nu există documente finalizate pentru înlocuire.");
                return;
            }

            logger.log("Algoritm de înlocuire: " + algorithm);
            logger.log("Document înlocuit cu: " + file.getName());

            refreshInterface();

        } catch (NumberFormatException ex) {
            showMessage("Numărul de pagini introdus nu este valid.");
        }
    }

    private void startPrinting() {
        if (printManager.isRunning()) {
            showMessage("Procesul de imprimare este deja pornit.");
            return;
        }

        String[] algorithms = {"FCFS", "SJF", "Priority"};

        String schedulingAlgorithm = (String) JOptionPane.showInputDialog(
                this,
                "Selectați algoritmul de planificare:",
                "Planificarea imprimării",
                JOptionPane.QUESTION_MESSAGE,
                null,
                algorithms,
                algorithms[0]
        );

        if (schedulingAlgorithm == null) {
            return;
        }

        String[] memoryAlgorithms = {
                "First Fit",
                "Best Fit",
                "Worst Fit"
        };

        String memoryAlgorithm = (String) JOptionPane.showInputDialog(
                this,
                "Selectați algoritmul de gestionare a memoriei:",
                "Gestionarea memoriei",
                JOptionPane.QUESTION_MESSAGE,
                null,
                memoryAlgorithms,
                memoryAlgorithms[0]
        );

        if (memoryAlgorithm == null) {
            return;
        }

        printManager.start(
                new ArrayList<>(documents),
                schedulingAlgorithm,
                memoryAlgorithm
        );

        refreshInterface();
    }

    private void refreshInterface() {
        if (tableModel == null) {
            return;
        }

        tableModel.setRowCount(0);

        for (Document document : documents) {
            tableModel.addRow(new Object[]{
                    document.getName(),
                    document.getPages(),
                    document.getMemoryMB(),
                    document.getPriority(),
                    document.getStatus(),
                    document.getProgress()
            });
        }

        if (memoryLabel != null) {
            memoryLabel.setText(
                    "<html>"
                            + "Memorie totală: "
                            + memoryManager.getTotalMemory() + " MB<br><br>"
                            + "Memorie utilizată: "
                            + memoryManager.getUsedMemory() + " MB<br><br>"
                            + "Memorie liberă: "
                            + memoryManager.getFreeMemory() + " MB<br><br>"
                            + "Blocuri alocate: "
                            + memoryManager.getAllocatedCount()
                            + "</html>"
            );
        }
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Main app = new Main();
            app.setVisible(true);
        });
    }
}
