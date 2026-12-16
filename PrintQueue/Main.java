
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;

public class Main extends JFrame {

    private final MemoryManager memoryManager;
    private final ReplacementManager replacementManager;
    private final ActivityLogger logger;
    private final PrintManager printManager;

    private DefaultTableModel tableModel;
    private JTable documentTable;

    private JComboBox<String> memoryAlgorithm;

    private JTextArea memoryInfo;
    private JTextArea activityInfo;

    private JLabel stageLabel;
    private JButton pauseButton;

    public Main() {

        setTitle("PrintQueue - Sistem de gestionare a imprimării");
        setSize(950, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        memoryManager = new MemoryManager();
        replacementManager = new ReplacementManager();
        logger = new ActivityLogger();

        printManager = new PrintManager(
                memoryManager,
                replacementManager,
                logger,
                this::refresh
        );

        createInterface();
        refresh();
    }

    private void createInterface() {

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Coada de imprimare", createQueuePanel());
        tabs.addTab("Gestionarea memoriei", createMemoryPanel());
        tabs.addTab("Jurnalul activității", createLogPanel());

        add(tabs);
    }

    // FEREASTRA 1: COADA DE IMPRIMARE

    private JPanel createQueuePanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        String[] columns = {
                "Document",
                "Pagini",
                "Memorie (MB)",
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

        documentTable.addMouseListener(
                new java.awt.event.MouseAdapter() {

                    @Override
                    public void mouseClicked(
                            java.awt.event.MouseEvent event) {

                        int row = documentTable.getSelectedRow();

                        if (row >= 0) {

                            Document document =
                                    printManager.getDocuments().get(row);

                            if (document.getStatus().equals("Finalizat")) {

                                printManager.registerDocumentUse(document);
                                refresh();
                            }
                        }
                    }
                }
        );

        panel.add(new JScrollPane(documentTable), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout());

        JButton addButton = new JButton("Adaugă document");
        JButton removeButton = new JButton("Șterge document");
        JButton replaceButton = new JButton("Înlocuiește document");
        JButton startButton = new JButton("Începe imprimarea");

        addButton.addActionListener(e -> addDocument());
        removeButton.addActionListener(e -> removeDocument());
        replaceButton.addActionListener(e -> replaceDocument());

        startButton.addActionListener(e ->
                printManager.startProcessing());

        controls.add(addButton);
        controls.add(removeButton);
        controls.add(replaceButton);
        controls.add(startButton);

        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    private void addDocument() {

        File file = chooseFile();

        if (file == null) {
            return;
        }

        Integer pages = askPages();

        if (pages == null) {
            return;
        }

        printManager.addDocument(file, pages);
    }

    private void removeDocument() {

        int row = documentTable.getSelectedRow();

        if (row < 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "Selectați un document din listă."
            );

            return;
        }

        Document document = printManager.getDocuments().get(row);

        int answer = JOptionPane.showConfirmDialog(
                this,
                "Doriți să eliminați documentul "
                        + document.getName() + "?",
                "Confirmare",
                JOptionPane.YES_NO_OPTION
        );

        if (answer == JOptionPane.YES_OPTION) {
            printManager.removeDocument(document);
        }
    }

    private void replaceDocument() {

        String[] algorithms = {"FIFO", "LRU", "LFU"};

        String algorithm = (String) JOptionPane.showInputDialog(
                this,
                "Selectați algoritmul de înlocuire:",
                "Algoritm de înlocuire",
                JOptionPane.QUESTION_MESSAGE,
                null,
                algorithms,
                algorithms[0]
        );

        if (algorithm == null) {
            return;
        }

        File file = chooseFile();

        if (file == null) {
            return;
        }

        Integer pages = askPages();

        if (pages == null) {
            return;
        }

        printManager.replaceDocument(file, pages, algorithm);
    }

    private File chooseFile() {

        JFileChooser chooser = new JFileChooser();

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "Documente PDF, TXT și DOCX",
                        "pdf", "txt", "docx"
                )
        );

        int result = chooser.showOpenDialog(this);

        if (result != JFileChooser.APPROVE_OPTION) {
            return null;
        }

        File file = chooser.getSelectedFile();

        if (!file.isFile() || !file.canRead()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Fișierul nu poate fi citit."
            );

            return null;
        }

        return file;
    }

    private Integer askPages() {

        String value = JOptionPane.showInputDialog(
                this,
                "Introduceți numărul de pagini:"
        );

        if (value == null) {
            return null;
        }

        try {

            int pages = Integer.parseInt(value);

            if (pages <= 0) {
                throw new NumberFormatException();
            }

            return pages;

        } catch (NumberFormatException exception) {

            JOptionPane.showMessageDialog(
                    this,
                    "Introduceți un număr pozitiv de pagini."
            );

            return null;
        }
    }

    // FEREASTRA 2: GESTIONAREA MEMORIEI

    private JPanel createMemoryPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));

        panel.setBorder(
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        );

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));

        top.add(new JLabel("Algoritm de alocare:"));

        memoryAlgorithm = new JComboBox<>(
                new String[]{"First Fit", "Best Fit", "Worst Fit"}
        );

        memoryAlgorithm.addActionListener(e -> {

            printManager.setMemoryAlgorithm(
                    (String) memoryAlgorithm.getSelectedItem()
            );
        });

        top.add(memoryAlgorithm);

        pauseButton = new JButton("Pauză");

        pauseButton.addActionListener(e -> {

            boolean pause = !printManager.isPaused();

            printManager.setPaused(pause);
        });

        top.add(pauseButton);

        panel.add(top, BorderLayout.NORTH);

        memoryInfo = new JTextArea();

        memoryInfo.setEditable(false);
        memoryInfo.setFont(
                new Font("Monospaced", Font.PLAIN, 14)
        );

        panel.add(
                new JScrollPane(memoryInfo),
                BorderLayout.CENTER
        );

        stageLabel = new JLabel(
                "Așteaptă începerea procesării."
        );

        stageLabel.setBorder(
                BorderFactory.createEmptyBorder(10, 5, 10, 5)
        );

        panel.add(stageLabel, BorderLayout.SOUTH);

        return panel;
    }

    // FEREASTRA 3: JURNALUL ACTIVITĂȚII

    private JPanel createLogPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));

        panel.setBorder(
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        );

        activityInfo = new JTextArea();

        activityInfo.setEditable(false);
        activityInfo.setFont(
                new Font("Monospaced", Font.PLAIN, 13)
        );

        panel.add(
                new JScrollPane(activityInfo),
                BorderLayout.CENTER
        );

        JButton clearButton = new JButton("Șterge jurnalul");

        clearButton.addActionListener(e -> {

            int answer = JOptionPane.showConfirmDialog(
                    this,
                    "Doriți să ștergeți toate înregistrările?",
                    "Confirmare",
                    JOptionPane.YES_NO_OPTION
            );

            if (answer == JOptionPane.YES_OPTION) {
                logger.clear();
                refresh();
            }
        });

        JPanel bottom = new JPanel();
        bottom.add(clearButton);

        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    // ACTUALIZAREA INTERFEȚEI

    private void refresh() {

        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refresh);
            return;
        }

        tableModel.setRowCount(0);

        for (Document document : printManager.getDocuments()) {

            tableModel.addRow(new Object[]{
                    document.getName(),
                    document.getPages(),
                    document.getMemoryMB(),
                    document.getStatus(),
                    document.getProgress()
            });
        }

        memoryInfo.setText(
                printManager.getMemoryInformation()
        );

        stageLabel.setText(
                printManager.getStageDescription()
        );

        activityInfo.setText(logger.getLog());

        activityInfo.setCaretPosition(
                activityInfo.getDocument().getLength()
        );

        pauseButton.setText(
                printManager.isPaused() ? "Continuă" : "Pauză"
        );
    }

    // PORNIREA APLICAȚIEI

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            Main application = new Main();
            application.setVisible(true);
        });
    }
}
