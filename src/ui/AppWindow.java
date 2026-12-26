package ui;

import backend.AiDetector;
import backend.CsvReader;
import backend.Detector;
import backend.Item;
import backend.Result;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;

public class AppWindow {

    // Ocean Blue palette + semantic risk colours
    static final Color ACCENT = new Color(14, 165, 233);
    static final Color COLOR_HIGH = new Color(220, 38, 38);
    static final Color COLOR_MEDIUM = new Color(217, 119, 6);
    static final Color COLOR_LOW = new Color(22, 163, 74);
    static final Color COLOR_MUTED = new Color(100, 116, 139);

    static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    static final Font FONT_SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 12);
    static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);

    static final class Theme {
        final Color headerStart, headerEnd;
        final Color windowBg, surface, subtleSurface, border;
        final Color textPrimary, textMuted;
        final Color rowEven, rowOdd, selectionBg, selectionFg;
        final Color tableHeaderBg, tableHeaderFg;
        final Color inputBg, inputFg;
        final Color warnBg, warnFg, warnBorder;
        final Color badgeBg, badgeFg, badgeBorder;
        final Color statusBg, statusFg;

        Theme(Color headerStart, Color headerEnd, Color windowBg, Color surface, Color subtleSurface,
              Color border, Color textPrimary, Color textMuted, Color rowEven, Color rowOdd,
              Color selectionBg, Color selectionFg, Color tableHeaderBg, Color tableHeaderFg,
              Color inputBg, Color inputFg, Color warnBg, Color warnFg, Color warnBorder,
              Color badgeBg, Color badgeFg, Color badgeBorder, Color statusBg, Color statusFg) {
            this.headerStart = headerStart;
            this.headerEnd = headerEnd;
            this.windowBg = windowBg;
            this.surface = surface;
            this.subtleSurface = subtleSurface;
            this.border = border;
            this.textPrimary = textPrimary;
            this.textMuted = textMuted;
            this.rowEven = rowEven;
            this.rowOdd = rowOdd;
            this.selectionBg = selectionBg;
            this.selectionFg = selectionFg;
            this.tableHeaderBg = tableHeaderBg;
            this.tableHeaderFg = tableHeaderFg;
            this.inputBg = inputBg;
            this.inputFg = inputFg;
            this.warnBg = warnBg;
            this.warnFg = warnFg;
            this.warnBorder = warnBorder;
            this.badgeBg = badgeBg;
            this.badgeFg = badgeFg;
            this.badgeBorder = badgeBorder;
            this.statusBg = statusBg;
            this.statusFg = statusFg;
        }
    }

    static final Theme LIGHT = new Theme(
            new Color(8, 47, 73), new Color(14, 116, 144),
            new Color(241, 245, 249), Color.WHITE, new Color(248, 250, 252),
            new Color(203, 213, 225),
            new Color(15, 23, 42), new Color(71, 85, 105),
            Color.WHITE, new Color(248, 250, 252),
            new Color(224, 242, 254), new Color(12, 74, 110),
            new Color(3, 105, 161), Color.WHITE,
            Color.WHITE, new Color(15, 23, 42),
            new Color(254, 242, 242), new Color(185, 28, 28), new Color(252, 165, 165),
            new Color(236, 254, 255), new Color(14, 116, 144), new Color(103, 232, 249),
            new Color(8, 47, 73), new Color(248, 250, 252)
    );

    static final Theme DARK = new Theme(
            new Color(2, 6, 23), new Color(8, 47, 73),
            new Color(11, 17, 32), new Color(17, 24, 39), new Color(30, 41, 59),
            new Color(51, 65, 85),
            new Color(241, 245, 249), new Color(148, 163, 184),
            new Color(17, 24, 39), new Color(23, 32, 51),
            new Color(12, 74, 110), new Color(240, 249, 255),
            new Color(7, 89, 133), new Color(248, 250, 252),
            new Color(30, 41, 59), new Color(248, 250, 252),
            new Color(69, 10, 10), new Color(252, 165, 165), new Color(153, 27, 27),
            new Color(8, 51, 68), new Color(103, 232, 249), new Color(21, 94, 117),
            new Color(2, 6, 23), new Color(226, 232, 240)
    );

    private Theme theme = LIGHT;
    private boolean darkMode = false;

    public JFrame frame;
    public JRadioButton chkUrl = new JRadioButton("URL", true);
    public JRadioButton chkMessage = new JRadioButton("MESSAGE");
    public JTextField txtInput = new JTextField(32);
    public JButton btnCheckOne = button("Check Input", ACCENT);
    public JButton btnBrowse = button("Browse CSV", new Color(71, 85, 105));
    public JButton btnScanCsv = button("Scan CSV File", ACCENT);
    public JButton btnClear = button("Clear Table", new Color(225, 29, 72));
    public JButton btnCancel = button("Cancel", new Color(234, 88, 12));
    public JButton btnTheme = button("Dark Mode", new Color(15, 23, 42));
    public JCheckBox chkAi = new JCheckBox("AI check (Gemini)");
    public JLabel lblFile = new JLabel("No CSV loaded (browse or drop a .csv file)");
    public JLabel lblStatus = new JLabel("Status: Ready");
    public JProgressBar bar = new JProgressBar(0, 100);
    public DefaultTableModel model;
    public JTable table;
    private TableRowSorter<DefaultTableModel> sorter;
    private RowRenderer rowRenderer;

    public Detector detector = new Detector();
    public AiDetector aiDetector = new AiDetector();
    public CsvReader csvReader = new CsvReader();
    public File csvFile = null;
    public int count = 1;

    // ---- Sprint 2 Concurrency ----
    public JSpinner spThreads = new JSpinner(new SpinnerNumberModel(4, 1, 16, 1));   // pool size
    public JSpinner spDelay = new JSpinner(new SpinnerNumberModel(0, 0, 5000, 500)); // fake work (ms)
    ExecutorService pool;
    AtomicBoolean stop = new AtomicBoolean();                                        // cancel flag
    AtomicInteger done = new AtomicInteger();                                        // shared counter
    ConcurrentHashMap<String, Integer> counts = new ConcurrentHashMap<>();           // High=.., Low=..
    ConcurrentLinkedQueue<String> history = new ConcurrentLinkedQueue<>();           // history log
    long start;
    private volatile boolean busy = false;

    // ---- Layout & Enhanced UI Components ----
    private JPanel rootPanel;
    private JPanel headerPanel;
    private JPanel controlsCard;
    private JPanel inputRow;
    private JPanel csvBar;
    private JPanel csvLeft;
    private JPanel execRight;
    private JPanel pnlWarning;
    private JLabel lblWarning;
    private JButton btnDismissWarn;
    private JLabel lblType;
    private JLabel lblThreads;
    private JLabel lblDelay;

    private JPanel statBar;
    private StatCard cardTotal, cardHigh, cardMedium, cardLow, cardNotVerified;
    private StatCard[] statCards;
    private String activeFilter = "ALL";

    private JScrollPane tableScroll;
    private JSplitPane splitPane;
    private JPanel inspectorPanel;
    private JPanel inspectorHeaderBar;
    private JLabel lblInspTitle;
    private CardLayout inspectorCards;
    private JPanel inspectorCardPanel;
    private JPanel inspEmptyPanel;
    private JLabel lblInspEmpty;
    private JPanel inspDetailPanel;
    private JPanel inspMetaBar;
    private JLabel lblInspRisk;
    private JLabel lblInspMeta;
    private JButton btnCopyContent;
    private JPanel inspInputPanel;
    private JLabel lblInputHdr;
    private JTextArea txtInspInput;
    private JScrollPane inspInputScroll;
    private JPanel inspAnalysisPanel;
    private JPanel inspAiPanel;
    private JLabel lblAiHdr;
    private JTextArea txtInspAi;
    private JScrollPane inspAiScroll;
    private JPanel inspRulesPanel;
    private JLabel lblRulesHdr;
    private JTextArea txtInspRules;
    private JScrollPane inspRulesScroll;
    private String currentInspectedContent = "";
    private Timer copyResetTimer;

    private JPanel statusPanel;

    public AppWindow() {
        frame = new JFrame("Threat Detection App");
        frame.setIconImage(logo(64));
        frame.setSize(1160, 760);
        frame.setMinimumSize(new Dimension(960, 620));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        rootPanel = new JPanel(new BorderLayout(0, 10));
        rootPanel.setBorder(new EmptyBorder(0, 0, 0, 0));
        frame.setContentPane(rootPanel);

        // 1. Header Banner (Ocean Blue gradient)
        headerPanel = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, theme.headerStart, getWidth(), getHeight(), theme.headerEnd));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        headerPanel.setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel titleBox = new JPanel(new BorderLayout(12, 0));
        titleBox.setOpaque(false);
        JLabel lblLogo = new JLabel(new ImageIcon(logo(40)));
        JPanel titleText = new JPanel(new GridLayout(2, 1, 0, 1));
        titleText.setOpaque(false);
        JLabel title = new JLabel("Threat Detection App");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Multi-threaded URL & Message Security Analyzer  ·  Sprint 2");
        subtitle.setFont(FONT_SMALL);
        subtitle.setForeground(new Color(186, 230, 253));
        titleText.add(title);
        titleText.add(subtitle);
        titleBox.add(lblLogo, BorderLayout.WEST);
        titleBox.add(titleText, BorderLayout.CENTER);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        headerRight.setOpaque(false);
        headerRight.add(btnTheme);
        headerPanel.add(titleBox, BorderLayout.WEST);
        headerPanel.add(headerRight, BorderLayout.EAST);

        // 2. Center Body Container
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10, 16, 8, 16));

        // 2a. Top Stack: Controls Card + Stat Cards
        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);

        controlsCard = new JPanel();
        controlsCard.setLayout(new BoxLayout(controlsCard, BoxLayout.Y_AXIS));

        // Row 1: Single Input Bar (GridBagLayout so input stretches cleanly)
        inputRow = new JPanel(new GridBagLayout());
        inputRow.setBorder(new EmptyBorder(10, 12, 8, 12));

        ButtonGroup group = new ButtonGroup();
        group.add(chkUrl);
        group.add(chkMessage);
        chkUrl.setFont(FONT_BOLD);
        chkMessage.setFont(FONT_BOLD);
        chkUrl.setFocusPainted(false);
        chkMessage.setFocusPainted(false);

        chkAi.setFont(FONT_BOLD);
        chkAi.setFocusPainted(false);
        chkAi.setToolTipText("Ask Gemini for a second opinion. The higher risk of rules / AI is shown.");
        chkAi.setSelected(aiDetector.isConfigured());

        txtInput.setFont(FONT);
        txtInput.setToolTipText("Enter a URL (https://...) or a suspicious message to check");

        lblType = new JLabel("Type:");
        lblType.setFont(FONT_BOLD);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = 0;
        gc.insets = new Insets(0, 0, 0, 8);
        gc.anchor = GridBagConstraints.WEST;

        gc.gridx = 0; inputRow.add(lblType, gc);
        gc.gridx = 1; inputRow.add(chkUrl, gc);
        gc.gridx = 2; inputRow.add(chkMessage, gc);
        gc.gridx = 3; gc.weightx = 1.0; gc.fill = GridBagConstraints.HORIZONTAL;
        inputRow.add(txtInput, gc);
        gc.gridx = 4; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        inputRow.add(chkAi, gc);
        gc.gridx = 5; gc.insets = new Insets(0, 0, 0, 0);
        inputRow.add(btnCheckOne, gc);

        // Row 2: CSV Controls (WEST) + Concurrency & Actions (EAST) — zero layout jumping!
        csvBar = new JPanel(new BorderLayout(12, 0));
        csvBar.setBorder(new EmptyBorder(6, 12, 10, 12));

        csvLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        lblFile.setFont(FONT_SMALL_BOLD);
        btnScanCsv.setVisible(false); // Hidden until user selects/drops a valid .csv file
        csvLeft.add(btnBrowse);
        csvLeft.add(lblFile);
        csvLeft.add(btnScanCsv);

        execRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        lblThreads = new JLabel("Threads:");
        lblThreads.setFont(FONT_BOLD);
        lblDelay = new JLabel("Delay ms:");
        lblDelay.setFont(FONT_BOLD);
        spThreads.setFont(FONT);
        spDelay.setFont(FONT);
        spThreads.setPreferredSize(new Dimension(56, 28));
        spDelay.setPreferredSize(new Dimension(74, 28));
        btnCancel.setEnabled(false);

        execRight.add(lblThreads);
        execRight.add(spThreads);
        execRight.add(lblDelay);
        execRight.add(spDelay);
        execRight.add(btnCancel);
        execRight.add(btnClear);

        csvBar.add(csvLeft, BorderLayout.WEST);
        csvBar.add(execRight, BorderLayout.EAST);

        // Row 3: Inline Warning Strip (hidden unless an invalid file is selected/dropped)
        pnlWarning = new JPanel(new BorderLayout(8, 0));
        pnlWarning.setVisible(false);
        lblWarning = new JLabel();
        lblWarning.setFont(FONT_SMALL_BOLD);
        btnDismissWarn = new JButton("×");
        btnDismissWarn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btnDismissWarn.setContentAreaFilled(false);
        btnDismissWarn.setBorderPainted(false);
        btnDismissWarn.setFocusPainted(false);
        btnDismissWarn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnDismissWarn.addActionListener(e -> hideWarning());
        pnlWarning.add(lblWarning, BorderLayout.CENTER);
        pnlWarning.add(btnDismissWarn, BorderLayout.EAST);

        controlsCard.add(inputRow);
        controlsCard.add(csvBar);
        controlsCard.add(pnlWarning);
        controlsCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        // 2b. Clickable Live Summary Stat Cards
        statBar = new JPanel(new GridLayout(1, 5, 10, 0));
        statBar.setOpaque(false);
        statBar.setBorder(new EmptyBorder(10, 0, 0, 0));
        statBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        cardTotal = new StatCard("Total", "ALL", ACCENT);
        cardHigh = new StatCard("High Risk", "High", COLOR_HIGH);
        cardMedium = new StatCard("Medium Risk", "Medium", COLOR_MEDIUM);
        cardLow = new StatCard("Low Risk", "Low", COLOR_LOW);
        cardNotVerified = new StatCard("Not Verified", "Not Verified", COLOR_MUTED);
        statCards = new StatCard[]{cardTotal, cardHigh, cardMedium, cardLow, cardNotVerified};
        for (StatCard c : statCards) {
            statBar.add(c);
        }

        topStack.add(controlsCard);
        topStack.add(statBar);

        // 3. Results Table + Sorter + Reusable ProgressBar Renderer
        model = new DefaultTableModel(
                new String[]{"ID", "Type", "Input Content", "Progress", "Risk Level", "Category", "Details", "Thread"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 3 ? Integer.class : Object.class;
            }
        };

        table = new JTable(model);
        table.setRowHeight(30);
        table.setFont(FONT);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        rowRenderer = new RowRenderer();
        table.setDefaultRenderer(Object.class, rowRenderer);
        table.setDefaultRenderer(Integer.class, rowRenderer);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        table.getTableHeader().setFont(FONT_BOLD);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 32));
        configureColumnWidths();

        tableScroll = new JScrollPane(table);

        // 4. Always-Visible Resizable Details Inspector Panel
        buildInspectorPanel();

        splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, inspectorPanel);
        splitPane.setResizeWeight(0.66);
        splitPane.setDividerSize(7);
        splitPane.setBorder(null);
        splitPane.setContinuousLayout(true);

        body.add(topStack, BorderLayout.NORTH);
        body.add(splitPane, BorderLayout.CENTER);

        // 5. Status Bar Footer
        statusPanel = new JPanel(new BorderLayout(12, 0));
        statusPanel.setBorder(new EmptyBorder(8, 16, 8, 16));
        lblStatus.setFont(FONT_SMALL_BOLD);
        bar.setStringPainted(true);
        bar.setFont(FONT_SMALL_BOLD);
        bar.setForeground(ACCENT);
        bar.setPreferredSize(new Dimension(260, 20));
        statusPanel.add(lblStatus, BorderLayout.CENTER);
        statusPanel.add(bar, BorderLayout.EAST);

        rootPanel.add(headerPanel, BorderLayout.NORTH);
        rootPanel.add(body, BorderLayout.CENTER);
        rootPanel.add(statusPanel, BorderLayout.SOUTH);

        // Listeners
        btnCheckOne.addActionListener(e -> checkSingle());
        txtInput.addActionListener(e -> checkSingle());
        btnBrowse.addActionListener(e -> chooseFile());
        btnScanCsv.addActionListener(e -> checkCsv());
        btnClear.addActionListener(e -> clearAll());
        btnCancel.addActionListener(e -> cancelScan());
        btnTheme.addActionListener(e -> toggleTheme());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) refreshInspector();
        });

        setupDragAndDrop();
        applyTheme();
        updateStatCards();
        frame.setVisible(true);
    }

    private void configureColumnWidths() {
        TableColumnModel cm = table.getColumnModel();
        int[] widths = {62, 76, 260, 96, 112, 155, 260, 120};
        for (int i = 0; i < widths.length; i++) {
            cm.getColumn(i).setPreferredWidth(widths[i]);
        }
        cm.getColumn(0).setMaxWidth(90);
        cm.getColumn(1).setMaxWidth(95);
        cm.getColumn(3).setMinWidth(85);
        cm.getColumn(3).setMaxWidth(120);
        cm.getColumn(4).setMinWidth(95);
        cm.getColumn(4).setMaxWidth(135);
    }

    private void buildInspectorPanel() {
        inspectorPanel = new JPanel(new BorderLayout());
        inspectorPanel.setMinimumSize(new Dimension(0, 155));

        inspectorHeaderBar = new JPanel(new BorderLayout());
        inspectorHeaderBar.setBorder(new EmptyBorder(6, 12, 6, 12));
        lblInspTitle = new JLabel("Row Details Inspector");
        lblInspTitle.setFont(FONT_SMALL_BOLD);
        inspectorHeaderBar.add(lblInspTitle, BorderLayout.WEST);

        inspectorCards = new CardLayout();
        inspectorCardPanel = new JPanel(inspectorCards);

        // Empty card
        inspEmptyPanel = new JPanel(new GridBagLayout());
        lblInspEmpty = new JLabel("Select a row to inspect full details");
        lblInspEmpty.setFont(FONT);
        inspEmptyPanel.add(lblInspEmpty);

        // Detail card
        inspDetailPanel = new JPanel(new BorderLayout(0, 8));
        inspDetailPanel.setBorder(new EmptyBorder(8, 12, 10, 12));

        inspMetaBar = new JPanel(new BorderLayout(10, 0));
        JPanel metaLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        metaLeft.setOpaque(false);
        lblInspRisk = new JLabel();
        lblInspRisk.setFont(FONT_BOLD);
        lblInspMeta = new JLabel();
        lblInspMeta.setFont(FONT_SMALL);
        metaLeft.add(lblInspRisk);
        metaLeft.add(lblInspMeta);

        btnCopyContent = button("Copy Content", new Color(71, 85, 105));
        btnCopyContent.setFont(FONT_SMALL_BOLD);
        btnCopyContent.addActionListener(e -> copyInspectedContent());

        inspMetaBar.add(metaLeft, BorderLayout.CENTER);
        inspMetaBar.add(btnCopyContent, BorderLayout.EAST);

        // Input content box
        inspInputPanel = new JPanel(new BorderLayout(0, 3));
        lblInputHdr = new JLabel("Input Content");
        lblInputHdr.setFont(FONT_SMALL_BOLD);
        txtInspInput = createReadOnlyArea(2);
        txtInspInput.setFont(FONT_MONO);
        inspInputScroll = new JScrollPane(txtInspInput);
        inspInputPanel.add(lblInputHdr, BorderLayout.NORTH);
        inspInputPanel.add(inspInputScroll, BorderLayout.CENTER);

        // Analysis split: AI Opinion (optional) + Rules Breakdown
        inspAnalysisPanel = new JPanel(new GridLayout(1, 2, 10, 0));

        inspAiPanel = new JPanel(new BorderLayout(0, 3));
        lblAiHdr = new JLabel("AI Opinion (Gemini)");
        lblAiHdr.setFont(FONT_SMALL_BOLD);
        txtInspAi = createReadOnlyArea(3);
        inspAiScroll = new JScrollPane(txtInspAi);
        inspAiPanel.add(lblAiHdr, BorderLayout.NORTH);
        inspAiPanel.add(inspAiScroll, BorderLayout.CENTER);

        inspRulesPanel = new JPanel(new BorderLayout(0, 3));
        lblRulesHdr = new JLabel("Rules Breakdown");
        lblRulesHdr.setFont(FONT_SMALL_BOLD);
        txtInspRules = createReadOnlyArea(3);
        inspRulesScroll = new JScrollPane(txtInspRules);
        inspRulesPanel.add(lblRulesHdr, BorderLayout.NORTH);
        inspRulesPanel.add(inspRulesScroll, BorderLayout.CENTER);

        inspAnalysisPanel.add(inspRulesPanel);

        JPanel inspCenter = new JPanel(new BorderLayout(0, 8));
        inspCenter.setOpaque(false);
        inspCenter.add(inspInputPanel, BorderLayout.NORTH);
        inspCenter.add(inspAnalysisPanel, BorderLayout.CENTER);

        inspDetailPanel.add(inspMetaBar, BorderLayout.NORTH);
        inspDetailPanel.add(inspCenter, BorderLayout.CENTER);

        inspectorCardPanel.add(inspEmptyPanel, "EMPTY");
        inspectorCardPanel.add(inspDetailPanel, "DETAIL");
        inspectorCards.show(inspectorCardPanel, "EMPTY");

        inspectorPanel.add(inspectorHeaderBar, BorderLayout.NORTH);
        inspectorPanel.add(inspectorCardPanel, BorderLayout.CENTER);
    }

    private static JTextArea createReadOnlyArea(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(FONT);
        area.setBorder(new EmptyBorder(6, 8, 6, 8));
        return area;
    }

    private void copyInspectedContent() {
        if (currentInspectedContent == null || currentInspectedContent.isEmpty()) return;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                new StringSelection(currentInspectedContent), null);
        btnCopyContent.setText("Copied!");
        if (copyResetTimer != null && copyResetTimer.isRunning()) copyResetTimer.stop();
        copyResetTimer = new Timer(1200, e -> btnCopyContent.setText("Copy Content"));
        copyResetTimer.setRepeats(false);
        copyResetTimer.start();
    }

    private void refreshInspector() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            currentInspectedContent = "";
            inspectorCards.show(inspectorCardPanel, "EMPTY");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= model.getRowCount()) {
            currentInspectedContent = "";
            inspectorCards.show(inspectorCardPanel, "EMPTY");
            return;
        }

        String id = str(model.getValueAt(modelRow, 0));
        String type = str(model.getValueAt(modelRow, 1));
        String content = str(model.getValueAt(modelRow, 2));
        String risk = str(model.getValueAt(modelRow, 4));
        String category = str(model.getValueAt(modelRow, 5));
        String details = str(model.getValueAt(modelRow, 6));
        String thread = str(model.getValueAt(modelRow, 7));

        currentInspectedContent = content;
        lblInspRisk.setText("● " + risk);
        lblInspRisk.setForeground(riskColor(risk));

        StringBuilder meta = new StringBuilder();
        meta.append("ID: ").append(id).append("   ·   Type: ").append(type);
        if (!category.isEmpty()) meta.append("   ·   ").append(category);
        if (!thread.isEmpty()) meta.append("   ·   Thread: ").append(thread);
        lblInspMeta.setText(meta.toString());

        txtInspInput.setText(content.isEmpty() ? "(empty input)" : content);
        txtInspInput.setCaretPosition(0);

        inspAnalysisPanel.removeAll();
        int splitIdx = details.indexOf(" | Rules");
        if (splitIdx >= 0) {
            String aiPart = details.substring(0, splitIdx).trim();
            String rulesPart = details.substring(splitIdx + 3).trim();
            txtInspAi.setText(aiPart);
            txtInspAi.setCaretPosition(0);
            txtInspRules.setText(rulesPart);
            txtInspRules.setCaretPosition(0);
            inspAnalysisPanel.setLayout(new GridLayout(1, 2, 10, 0));
            inspAnalysisPanel.add(inspAiPanel);
            inspAnalysisPanel.add(inspRulesPanel);
        } else {
            txtInspRules.setText(details.isEmpty() ? "Pending analysis..." : details);
            txtInspRules.setCaretPosition(0);
            inspAnalysisPanel.setLayout(new GridLayout(1, 1, 0, 0));
            inspAnalysisPanel.add(inspRulesPanel);
        }
        inspAnalysisPanel.revalidate();
        inspAnalysisPanel.repaint();

        inspectorCards.show(inspectorCardPanel, "DETAIL");
    }

    // ---------- CSV Loading & Inline Validation ----------

    private void chooseFile() {
        FileDialog dialog = new FileDialog(frame, "Select a CSV File", FileDialog.LOAD);
        dialog.setFile("*.csv");
        dialog.setVisible(true);
        if (dialog.getFile() != null) {
            loadCsvFile(new File(dialog.getDirectory(), dialog.getFile()));
        }
    }

    private void loadCsvFile(File candidate) {
        if (busy) {
            showWarning("Cannot load a new CSV file while a scan is running.");
            return;
        }
        CsvReader.ValidationResult vr = csvReader.validateCsv(candidate);
        if (!vr.valid) {
            showWarning(vr.message);
            // Keep any previously loaded valid csvFile and btnScanCsv visibility intact
            return;
        }
        hideWarning();
        csvFile = candidate;
        lblFile.setText(candidate.getName() + "  ·  " + vr.itemCount + (vr.itemCount == 1 ? " item" : " items"));
        lblFile.setToolTipText(candidate.getAbsolutePath());
        updateFileBadgeStyle();
        btnScanCsv.setVisible(true);
        csvBar.revalidate();
        csvBar.repaint();
    }

    private void showWarning(String message) {
        lblWarning.setText("⚠  " + message);
        pnlWarning.setVisible(true);
        controlsCard.revalidate();
        controlsCard.repaint();
    }

    private void hideWarning() {
        pnlWarning.setVisible(false);
        controlsCard.revalidate();
        controlsCard.repaint();
    }

    private void checkSingle() {
        hideWarning();
        String type = chkUrl.isSelected() ? "URL" : "MESSAGE";
        Item item = new Item("S-" + count++, type, txtInput.getText());
        runChecks(List.of(item));
    }

    private void checkCsv() {
        if (csvFile == null) {
            showWarning("Please select a valid .csv file first.");
            return;
        }
        CsvReader.ValidationResult vr = csvReader.validateCsv(csvFile);
        if (!vr.valid) {
            showWarning(vr.message);
            return;
        }
        hideWarning();
        try {
            runChecks(csvReader.readCsv(csvFile));
        } catch (Exception ex) {
            showWarning("Error reading CSV: " + ex.getMessage());
        }
    }

    // ---------- Sprint 2: Multi-threaded Execution ----------

    private void runChecks(List<Item> items) {
        if (items.isEmpty()) return;
        boolean ai = chkAi.isSelected();
        int delay = (Integer) spDelay.getValue();
        int first = model.getRowCount();
        int total = items.size();

        AtomicBoolean myStop = stop = new AtomicBoolean();
        done.set(0);
        counts.clear();
        bar.setValue(0);
        start = System.currentTimeMillis();

        for (Item it : items) {
            model.addRow(new Object[]{it.id, it.type, it.text, 0, "Waiting", "", "", ""});
        }
        updateStatCards();

        pool = Executors.newFixedThreadPool((Integer) spThreads.getValue());
        setBusy(true);

        for (int i = 0; i < total; i++) {
            Item item = items.get(i);
            int row = first + i;
            pool.submit(() -> {
                String th = Thread.currentThread().getName();
                ui(myStop, () -> {
                    model.setValueAt(10, row, 3);
                    model.setValueAt("Checking", row, 4);
                    model.setValueAt(th, row, 7);
                    refreshInspectorIfSelected(row);
                });
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException e) {
                    return; // fake work, stops cleanly on Cancel
                }
                Result r = detector.check(item);
                ui(myStop, () -> model.setValueAt(50, row, 3));
                Result res = ai ? aiDetector.enhance(item, r) : r;
                if (myStop.get()) return;

                counts.merge(res.risk, 1, Integer::sum);                 // atomic update
                history.add(java.time.LocalTime.now().withNano(0) + " [" + th + "] " + res.id + " -> " + res.risk);
                int d = done.incrementAndGet();                          // atomic counter

                ui(myStop, () -> {
                    model.setValueAt(100, row, 3);
                    model.setValueAt(res.risk, row, 4);
                    model.setValueAt(res.category, row, 5);
                    model.setValueAt(res.details, row, 6);
                    bar.setValue(d * 100 / total);
                    lblStatus.setText("Status: " + d + "/" + total + " " + counts);
                    updateStatCards();
                    refreshInspectorIfSelected(row);
                    if (d == total) finish("Done");
                });
            });
        }
    }

    private void refreshInspectorIfSelected(int modelRow) {
        int viewRow = table.getSelectedRow();
        if (viewRow >= 0 && table.convertRowIndexToModel(viewRow) == modelRow) {
            refreshInspector();
        }
    }

    // Workers never touch Swing: screen changes go to the UI thread (skipped after Cancel)
    private void ui(AtomicBoolean s, Runnable r) {
        SwingUtilities.invokeLater(() -> {
            if (!s.get()) r.run();
        });
    }

    // Non-blocking cancel: returns at once, running tasks are interrupted, waiting ones never start
    private void cancelScan() {
        stop.set(true);
        for (int r = 0; r < model.getRowCount(); r++) {
            if (!Integer.valueOf(100).equals(model.getValueAt(r, 3))) {
                model.setValueAt("Cancelled", r, 4);
            }
        }
        updateStatCards();
        refreshInspector();
        finish("Cancelled");
    }

    private void finish(String word) {
        if (pool != null) pool.shutdownNow();
        setBusy(false);
        lblStatus.setText("Status: " + word + ", " + done + " checked in "
                + (System.currentTimeMillis() - start) + " ms " + counts);
        try {
            Files.write(Path.of("history.log"), history, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) { }
        history.clear();
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        btnCheckOne.setEnabled(!busy);
        btnScanCsv.setEnabled(!busy);
        btnBrowse.setEnabled(!busy);
        btnClear.setEnabled(!busy);
        txtInput.setEnabled(!busy);
        chkUrl.setEnabled(!busy);
        chkMessage.setEnabled(!busy);
        chkAi.setEnabled(!busy);
        spThreads.setEnabled(!busy);
        spDelay.setEnabled(!busy);
        btnCancel.setEnabled(busy);
    }

    private void clearAll() {
        model.setRowCount(0);
        bar.setValue(0);
        setRiskFilter("ALL");
        updateStatCards();
        refreshInspector();
        lblStatus.setText("Status: Table cleared");
    }

    // ---------- Stat Cards & Risk Filtering ----------

    private void setRiskFilter(String key) {
        if (key.equals(activeFilter) && !"ALL".equals(key)) {
            activeFilter = "ALL";
        } else {
            activeFilter = key;
        }
        if ("ALL".equals(activeFilter)) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("^" + Pattern.quote(activeFilter) + "$", 4));
        }
        for (StatCard card : statCards) {
            card.applyTheme(theme, card.filterKey.equals(activeFilter));
        }
        refreshInspector();
    }

    private void updateStatCards() {
        int total = model.getRowCount();
        int high = 0, medium = 0, low = 0, notVerified = 0;
        for (int r = 0; r < total; r++) {
            String risk = str(model.getValueAt(r, 4));
            if ("High".equals(risk)) high++;
            else if ("Medium".equals(risk)) medium++;
            else if ("Low".equals(risk)) low++;
            else if ("Not Verified".equals(risk)) notVerified++;
        }
        cardTotal.setCount(total);
        cardHigh.setCount(high);
        cardMedium.setCount(medium);
        cardLow.setCount(low);
        cardNotVerified.setCount(notVerified);
    }

    // ---------- Drag & Drop (Loads & Validates, Never Auto-Scans) ----------

    private void setupDragAndDrop() {
        new DropTarget(frame, new DropTargetAdapter() {
            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent e) {
                try {
                    e.acceptDrop(DnDConstants.ACTION_COPY);
                    List<File> files = (List<File>) e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    if (files != null && !files.isEmpty()) {
                        File f = files.get(0);
                        SwingUtilities.invokeLater(() -> loadCsvFile(f));
                    }
                    e.dropComplete(true);
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> showWarning("Could not load dropped file: " + ex.getMessage()));
                    e.dropComplete(false);
                }
            }
        });
    }

    // ---------- Theme Management (Ocean Light / Deep Ocean Dark) ----------

    private void toggleTheme() {
        darkMode = !darkMode;
        theme = darkMode ? DARK : LIGHT;
        applyTheme();
    }

    private void applyTheme() {
        btnTheme.setText(darkMode ? "Light Mode" : "Dark Mode");

        rootPanel.setBackground(theme.windowBg);
        controlsCard.setBackground(theme.surface);
        controlsCard.setBorder(new LineBorder(theme.border, 1));

        inputRow.setBackground(theme.surface);
        csvBar.setBackground(theme.surface);
        csvBar.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, theme.border),
                new EmptyBorder(8, 12, 10, 12)));
        csvLeft.setBackground(theme.surface);
        execRight.setBackground(theme.surface);

        lblType.setForeground(theme.textPrimary);
        lblThreads.setForeground(theme.textPrimary);
        lblDelay.setForeground(theme.textPrimary);

        chkUrl.setBackground(theme.surface);
        chkUrl.setForeground(theme.textPrimary);
        chkMessage.setBackground(theme.surface);
        chkMessage.setForeground(theme.textPrimary);
        chkAi.setBackground(theme.surface);
        chkAi.setForeground(theme.textPrimary);

        txtInput.setBackground(theme.inputBg);
        txtInput.setForeground(theme.inputFg);
        txtInput.setCaretColor(theme.inputFg);
        txtInput.setBorder(new CompoundBorder(
                new LineBorder(theme.border, 1),
                new EmptyBorder(5, 8, 5, 8)));

        styleSpinner(spThreads);
        styleSpinner(spDelay);
        updateFileBadgeStyle();

        pnlWarning.setBackground(theme.warnBg);
        pnlWarning.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, theme.warnBorder),
                new EmptyBorder(6, 12, 6, 10)));
        lblWarning.setForeground(theme.warnFg);
        btnDismissWarn.setForeground(theme.warnFg);

        for (StatCard card : statCards) {
            card.applyTheme(theme, card.filterKey.equals(activeFilter));
        }

        table.setBackground(theme.surface);
        table.setForeground(theme.textPrimary);
        table.setGridColor(theme.border);
        table.setSelectionBackground(theme.selectionBg);
        table.setSelectionForeground(theme.selectionFg);
        table.getTableHeader().setBackground(theme.tableHeaderBg);
        table.getTableHeader().setForeground(theme.tableHeaderFg);

        tableScroll.setBorder(new LineBorder(theme.border, 1));
        tableScroll.getViewport().setBackground(theme.surface);
        splitPane.setBackground(theme.windowBg);

        inspectorPanel.setBackground(theme.surface);
        inspectorPanel.setBorder(new LineBorder(theme.border, 1));
        inspectorHeaderBar.setBackground(theme.subtleSurface);
        inspectorHeaderBar.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, theme.border),
                new EmptyBorder(6, 12, 6, 12)));
        lblInspTitle.setForeground(theme.textPrimary);

        inspEmptyPanel.setBackground(theme.surface);
        lblInspEmpty.setForeground(theme.textMuted);

        inspDetailPanel.setBackground(theme.surface);
        inspMetaBar.setBackground(theme.surface);
        lblInspMeta.setForeground(theme.textMuted);

        inspInputPanel.setBackground(theme.surface);
        lblInputHdr.setForeground(theme.textMuted);
        styleTextArea(txtInspInput, inspInputScroll);

        inspAnalysisPanel.setBackground(theme.surface);
        inspAiPanel.setBackground(theme.surface);
        lblAiHdr.setForeground(ACCENT);
        styleTextArea(txtInspAi, inspAiScroll);

        inspRulesPanel.setBackground(theme.surface);
        lblRulesHdr.setForeground(theme.textMuted);
        styleTextArea(txtInspRules, inspRulesScroll);

        statusPanel.setBackground(theme.statusBg);
        lblStatus.setForeground(theme.statusFg);
        bar.setBackground(theme.subtleSurface);

        headerPanel.repaint();
        table.repaint();
        rootPanel.revalidate();
        rootPanel.repaint();
    }

    private void updateFileBadgeStyle() {
        if (csvFile != null) {
            lblFile.setOpaque(true);
            lblFile.setBackground(theme.badgeBg);
            lblFile.setForeground(theme.badgeFg);
            lblFile.setBorder(new CompoundBorder(
                    new LineBorder(theme.badgeBorder, 1),
                    new EmptyBorder(4, 10, 4, 10)));
        } else {
            lblFile.setOpaque(false);
            lblFile.setForeground(theme.textMuted);
            lblFile.setBorder(new EmptyBorder(4, 4, 4, 4));
        }
    }

    private void styleSpinner(JSpinner sp) {
        sp.setBorder(new LineBorder(theme.border, 1));
        JComponent editor = sp.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) editor).getTextField();
            tf.setBackground(theme.inputBg);
            tf.setForeground(theme.inputFg);
            tf.setCaretColor(theme.inputFg);
        }
    }

    private void styleTextArea(JTextArea area, JScrollPane scroll) {
        area.setBackground(theme.subtleSurface);
        area.setForeground(theme.textPrimary);
        area.setCaretColor(theme.textPrimary);
        scroll.setBorder(new LineBorder(theme.border, 1));
        scroll.getViewport().setBackground(theme.subtleSurface);
    }

    // ---------- Helpers ----------

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private Color riskColor(String risk) {
        if ("Low".equals(risk)) return COLOR_LOW;
        if ("Medium".equals(risk)) return COLOR_MEDIUM;
        if ("High".equals(risk)) return COLOR_HIGH;
        return theme.textMuted;
    }

    // Shield-like rounded square logo with a white check mark
    static Image logo(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(ACCENT);
        g.fillRoundRect(0, 0, size, size, size / 2, size / 2);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(size / 9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(new int[]{size * 28 / 100, size * 44 / 100, size * 72 / 100},
                new int[]{size * 52 / 100, size * 68 / 100, size * 34 / 100}, 3);
        g.dispose();
        return img;
    }

    // Rounded button with smooth hover animation and disabled state styling
    static JButton button(String text, Color base) {
        JButton b = new JButton(text) {
            float hover = 0;
            final Timer timer = new Timer(15, e -> {
                float target = (isEnabled() && getModel().isRollover()) ? 1 : 0;
                hover += (target - hover) * 0.25f;
                if (Math.abs(target - hover) < 0.01f) {
                    hover = target;
                    ((Timer) e.getSource()).stop();
                }
                repaint();
            });

            {
                getModel().addChangeListener(e -> timer.start());
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill;
                if (!isEnabled()) {
                    fill = new Color(148, 163, 184);
                } else if (getModel().isPressed()) {
                    fill = base.darker();
                } else {
                    Color light = new Color(
                            Math.min(255, base.getRed() + 36),
                            Math.min(255, base.getGreen() + 36),
                            Math.min(255, base.getBlue() + 36));
                    fill = mix(base, light, hover);
                }
                g2.setColor(fill);
                int d = (isEnabled() && getModel().isPressed()) ? 1 : 0;
                g2.fillRoundRect(d, d, getWidth() - 2 * d, getHeight() - 2 * d, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setForeground(Color.WHITE);
        b.setFont(FONT_BOLD);
        b.setBorder(new EmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    static Color mix(Color a, Color b, float t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // Clickable live summary stat card (doubles as Risk Level filter)
    final class StatCard extends JPanel {
        final String filterKey;
        final Color accent;
        final JLabel lblTitle;
        final JLabel lblCount;

        StatCard(String title, String filterKey, Color accent) {
            super(new BorderLayout(0, 2));
            this.filterKey = filterKey;
            this.accent = accent;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("ALL".equals(filterKey)
                    ? "Show all rows"
                    : "Filter table by " + filterKey + " (click again to clear)");

            lblTitle = new JLabel(title);
            lblTitle.setFont(FONT_SMALL_BOLD);
            lblCount = new JLabel("0");
            lblCount.setFont(new Font("Segoe UI", Font.BOLD, 20));
            lblCount.setForeground(accent);

            add(lblTitle, BorderLayout.NORTH);
            add(lblCount, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setRiskFilter(filterKey);
                }
            });
        }

        void setCount(int n) {
            lblCount.setText(String.valueOf(n));
        }

        void applyTheme(Theme t, boolean active) {
            setBackground(active ? t.subtleSurface : t.surface);
            lblTitle.setForeground(active ? accent : t.textMuted);
            lblCount.setForeground(accent);
            if (active) {
                setBorder(new CompoundBorder(
                        new CompoundBorder(new MatteBorder(0, 4, 0, 0, accent), new LineBorder(accent, 1)),
                        new EmptyBorder(6, 10, 6, 10)));
            } else {
                setBorder(new CompoundBorder(
                        new CompoundBorder(new MatteBorder(0, 4, 0, 0, accent), new LineBorder(t.border, 1)),
                        new EmptyBorder(6, 10, 6, 10)));
            }
            repaint();
        }
    }

    // Alternating theme-aware rows, reusable JProgressBar, and coloured Risk Level cell
    final class RowRenderer extends DefaultTableCellRenderer {
        private final JProgressBar progressBar = new JProgressBar(0, 100);

        RowRenderer() {
            progressBar.setStringPainted(true);
            progressBar.setBorderPainted(false);
            progressBar.setFont(FONT_SMALL_BOLD);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            if (col == 3) { // Reusable progress bar (no per-repaint allocation)
                int val = (v instanceof Integer) ? (Integer) v : 0;
                progressBar.setValue(val);
                progressBar.setForeground(ACCENT);
                progressBar.setBackground(theme.subtleSurface);
                return progressBar;
            }

            super.getTableCellRendererComponent(t, v, sel, focus, row, col);
            setFont(FONT);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setForeground(sel ? theme.selectionFg : theme.textPrimary);
            setBackground(sel ? theme.selectionBg : (row % 2 == 0 ? theme.rowEven : theme.rowOdd));
            setToolTipText(v == null || v.toString().isEmpty() ? null : v.toString());

            if (col == 4) { // Risk Level
                String risk = String.valueOf(v);
                setForeground(riskColor(risk));
                setFont(FONT_BOLD);
                setText("● " + risk);
            }
            return this;
        }
    }
}
