package ui;

import model.*;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.table.TableRowSorter;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import javax.swing.plaf.FontUIResource;

/**
 * OOP Concepts: Inheritance, Polymorphism, Composition
 * MainFrame extends JFrame (Inheritance) and composes UI components,
 * holding an instance of ExpenseManager (Composition) to coordinate user interaction.
 */
public class MainFrame extends JFrame {
    // Limits of the database columns (see database/schema.sql)
    private static final String CATEGORY_PLACEHOLDER = "Select category";
    // Red notes shown when a required field is left blank
    private static final String BLANK_DESCRIPTION = "Description shouldn't be blank.";
    private static final String BLANK_CATEGORY = "Category shouldn't be blank. Please select one.";
    private static final String BLANK_AMOUNT = "Amount shouldn't be blank.";
    private static final String BLANK_DATE = "Date shouldn't be blank.";
    private static final int MAX_TITLE = 255, MAX_NOTE = 255, MAX_NAME = 100, MAX_EMAIL = 150;
    private static final double MAX_AMOUNT = 9_999_999_999.99;   // DECIMAL(12,2)

    // Encapsulated data controller
    private final ExpenseManager manager;

    // Design system color constants
    private static final Color BG_CANVAS = Theme.BG_CANVAS;
    private static final Color CARD_BG = Theme.CARD_BG;
    private static final Color BORDER_COLOR = Theme.BORDER;
    private static final Color TEXT_MAIN = Theme.TEXT_MAIN;
    private static final Color TEXT_MUTED = Theme.TEXT_MUTED;
    private static final Color PRIMARY_BTN = Theme.PRIMARY;
    private static final Color DANGER_BTN = Theme.DANGER;
    private static final Color SUCCESS_COLOR = Theme.SUCCESS;
    private static final Color ROW_SELECTED = Theme.ROW_SELECTED;

    // Fonts come from the shared Theme (Inter, else Segoe UI, else the default sans-serif)
    public static Font getRegular(float size) {
        return Theme.regular(size);
    }

    public static Font getBold(float size) {
        return Theme.bold(size);
    }

    // Applies a uniform font size across all Swing UI manager defaults
    public static void applyGlobalUIFont(Font baseFont) {
        FontUIResource f = new FontUIResource(baseFont);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource || (key != null && key.toString().endsWith(".font"))) {
                UIManager.put(key, f);
            }
        }
    }

    // Scaled font tokens
    private final Font fontTitle = getBold(22f);
    private final Font fontSubtitle = getRegular(14f);
    private final Font fontHeader = getBold(17f);
    private final Font fontLabel = getBold(14f);
    private final Font fontInput = getRegular(14f);
    private final Font fontButton = getBold(14f);
    private final Font fontMetric = getBold(26f);
    private final Font fontTable = getRegular(14f);
    private final Font fontTableBold = getBold(14f);

    // Form input components (Expenses Entry Form)
    private JTextField titleField;
    private JComboBox<String> categoryCombo;
    private JTextField amountField;
    private JTextField dateField;
    private FieldHint titleHint, categoryHint, amountHint, dateHint;   // red messages under the Add Expense fields
    private JTextArea notesArea;

    // Overview metric labels
    private JLabel totalExpenseLabel;
    private JLabel budgetDisplayLabel;
    private JLabel remainingLabel;
    private JLabel todayLabel;
    private JLabel yesterdayLabel;
    private JLabel weekLabel;
    private JLabel yearLabel;

    // Navigation and account
    private static final String PAGE_DASHBOARD = "dashboard", PAGE_ADD = "add", PAGE_BUDGET = "budget",
            PAGE_RECORDS = "records", PAGE_REPORT = "report", PAGE_ACCOUNT = "account";
    private final AccountManager accounts;
    private final Account account;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel welcomeLabel = new JLabel();
    private final java.util.Map<String, JButton> navButtons = new java.util.HashMap<>();

    // Budget page
    private JTextField budgetAmountField;
    private JTextField budgetNoteField;
    private DefaultTableModel budgetModel;
    private JTable budgetTable;
    private JLabel budgetTotalLabel;

    // Expense report page
    private JComboBox<String> reportCategoryCombo;
    private JTextField reportFromField;
    private JTextField reportToField;
    private DefaultTableModel reportModel;
    private JLabel reportTotalLabel;

    // Account page
    private JTextField accountNameField;
    private JTextField accountEmailField;
    private JPasswordField currentPassField;
    private JPasswordField newPassField;
    private JPasswordField confirmPassField;
    private JProgressBar budgetProgressBar;
    private JLabel progressCaptionLabel;
    private DefaultTableModel categoryModel;

    // Table and search components (Records Section)
    private JTable expenseTable;
    private TableRowSorter<DefaultTableModel> expenseSorter;
    private JComboBox<String> sortByCombo;
    private JButton sortOrderBtn;
    private boolean sortAscending = true;
    private boolean syncingSort = false;
    private DefaultTableModel tableModel;
    private JComboBox<String> filterCategoryCombo;
    private JTextField searchField;
    private JLabel tableCountLabel;

    // Constructs the frame for one logged-in account and builds the views
    public MainFrame(AccountManager accounts, Account account) {
        super(Theme.APP_NAME);
        this.accounts = accounts;
        this.account = account;
        this.manager = accounts.getExpenseManager(account);
        initUI();
        showPage(PAGE_DASHBOARD);
    }

    // Switches the visible page (and refreshes the numbers on it)
    public void showPage(String page) {
        manager.reload();          // read the latest rows from the database
        refreshAllViews();
        if (PAGE_ACCOUNT.equals(page)) {
            accountNameField.setText(account.getFullName());
            accountEmailField.setText(account.getEmail());
        }
        cards.show(content, page);
        navButtons.forEach((name, btn) -> highlight(btn, name.equals(page)));
    }

    // Builds the primary window: top bar, menu bar, side navigation and pages
    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 780);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        setJMenuBar(createMenuBar());

        welcomeLabel.setFont(getBold(14f));
        welcomeLabel.setForeground(TEXT_MUTED);

        JScrollPane dashboardScroll = new JScrollPane(createOverviewPanel(),
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        dashboardScroll.setBorder(null);
        dashboardScroll.getVerticalScrollBar().setUnitIncrement(16);

        content.setBackground(BG_CANVAS);
        content.add(dashboardScroll, PAGE_DASHBOARD);
        content.add(createManagePanel(), PAGE_ADD);
        content.add(createBudgetPanel(), PAGE_BUDGET);
        content.add(createRecordsPanel(), PAGE_RECORDS);
        content.add(createReportPanel(), PAGE_REPORT);
        content.add(createAccountPanel(), PAGE_ACCOUNT);

        JPanel rootPanel = new JPanel(new BorderLayout(0, 0));
        rootPanel.setBackground(BG_CANVAS);
        rootPanel.add(Theme.topBar("Track spending, manage budgets, and review expense history", welcomeLabel),
                BorderLayout.NORTH);
        rootPanel.add(createSidebar(), BorderLayout.WEST);
        rootPanel.add(content, BorderLayout.CENTER);
        setContentPane(rootPanel);
    }

    // Menu bar: Menu (pages) and Account (details, logout, exit), styled flat to match the rest
    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();
        bar.setBackground(CARD_BG);
        bar.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_COLOR));

        JMenu menu = flatMenu("Menu");
        menu.add(createMenuItem("Dashboard", AppIcons.Kind.DASHBOARD, PAGE_DASHBOARD));
        menu.add(createMenuItem("Add Expense", AppIcons.Kind.ADD, PAGE_ADD));
        menu.add(createMenuItem("Budget", AppIcons.Kind.BUDGET, PAGE_BUDGET));
        menu.add(createMenuItem("Expense Records", AppIcons.Kind.LIST, PAGE_RECORDS));
        menu.add(createMenuItem("Expense Report", AppIcons.Kind.REPORT, PAGE_REPORT));

        JMenu accountMenu = flatMenu("Account");
        accountMenu.add(createMenuItem("Account Details", AppIcons.Kind.ACCOUNT, PAGE_ACCOUNT));
        accountMenu.addSeparator();
        JMenuItem logout = flatItem("Logout", AppIcons.Kind.LOGOUT);
        logout.addActionListener(e -> logout());
        accountMenu.add(logout);
        JMenuItem exit = flatItem("Exit", AppIcons.Kind.EXIT);
        exit.addActionListener(e -> System.exit(0));
        accountMenu.add(exit);

        bar.add(menu);
        bar.add(accountMenu);
        return bar;
    }

    private JMenu flatMenu(String text) {
        JMenu m = new JMenu(text);
        m.setFont(getBold(14f));
        m.setForeground(TEXT_MAIN);
        m.setBackground(CARD_BG);
        m.getPopupMenu().setBorder(new LineBorder(BORDER_COLOR, 1));
        return m;
    }

    private JMenuItem flatItem(String text, AppIcons.Kind icon) {
        JMenuItem item = new JMenuItem(text, AppIcons.glyph(icon, 14, TEXT_MAIN));
        item.setFont(getRegular(14f));
        item.setForeground(TEXT_MAIN);
        item.setBackground(CARD_BG);
        return item;
    }

    private JMenuItem createMenuItem(String text, AppIcons.Kind icon, String page) {
        JMenuItem item = flatItem(text, icon);
        item.addActionListener(e -> showPage(page));
        return item;
    }

    // Left navigation: flat white panel, the current page is highlighted
    private JPanel createSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(CARD_BG);
        side.setBorder(new CompoundBorder(new MatteBorder(0, 0, 0, 1, BORDER_COLOR), new EmptyBorder(16, 12, 16, 12)));
        side.add(createNavButton("Dashboard", AppIcons.Kind.DASHBOARD, PAGE_DASHBOARD));
        side.add(Box.createRigidArea(new Dimension(0, 4)));
        side.add(createNavButton("Add Expense", AppIcons.Kind.ADD, PAGE_ADD));
        side.add(Box.createRigidArea(new Dimension(0, 4)));
        side.add(createNavButton("Budget", AppIcons.Kind.BUDGET, PAGE_BUDGET));
        side.add(Box.createRigidArea(new Dimension(0, 4)));
        side.add(createNavButton("Expense Records", AppIcons.Kind.LIST, PAGE_RECORDS));
        side.add(Box.createRigidArea(new Dimension(0, 4)));
        side.add(createNavButton("Expense Report", AppIcons.Kind.REPORT, PAGE_REPORT));
        side.add(Box.createRigidArea(new Dimension(0, 4)));
        side.add(createNavButton("My Account", AppIcons.Kind.ACCOUNT, PAGE_ACCOUNT));
        side.add(Box.createVerticalGlue());

        JButton out = styleNav(new JButton("Logout", AppIcons.glyph(AppIcons.Kind.LOGOUT, 16, TEXT_MAIN)), false);
        out.addActionListener(e -> logout());
        side.add(out);
        return side;
    }

    private JButton createNavButton(String text, AppIcons.Kind icon, String page) {
        JButton b = styleNav(new JButton(text, AppIcons.glyph(icon, 16, TEXT_MAIN)), false);
        b.addActionListener(e -> showPage(page));
        navButtons.put(page, b);
        return b;
    }

    private JButton styleNav(JButton b, boolean active) {
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setPreferredSize(new Dimension(190, 40));
        b.setMaximumSize(new Dimension(Short.MAX_VALUE, 40));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setIconTextGap(10);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(8, 12, 8, 12));
        b.setForeground(TEXT_MAIN);
        highlight(b, active);
        return b;
    }

    private void highlight(JButton b, boolean active) {
        b.setBackground(active ? Theme.NAV_ACTIVE : CARD_BG);
        b.setFont(active ? getBold(14f) : getRegular(14f));
    }

    // Opens the login window again, then closes this one
    private void logout() {
        new LoginFrame(accounts).setVisible(true);
        dispose();
    }

    // Builds the dashboard: six summary cards, budget progress and spending by category
    private JPanel createOverviewPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 20));
        panel.setBackground(BG_CANVAS);
        panel.setBorder(new EmptyBorder(20, 24, 20, 24));

        todayLabel = new JLabel("PHP 0.00", SwingConstants.LEFT);
        yesterdayLabel = new JLabel("PHP 0.00", SwingConstants.LEFT);
        weekLabel = new JLabel("PHP 0.00", SwingConstants.LEFT);
        totalExpenseLabel = new JLabel("PHP 0.00", SwingConstants.LEFT);
        yearLabel = new JLabel("PHP 0.00", SwingConstants.LEFT);
        budgetDisplayLabel = new JLabel("PHP 0.00", SwingConstants.LEFT);
        remainingLabel = new JLabel("PHP 0.00", SwingConstants.LEFT);

        JPanel metricsGrid = new JPanel(new GridLayout(2, 3, 16, 16));
        metricsGrid.setOpaque(false);
        metricsGrid.add(createMetricCard("Today's Expenses", todayLabel, "Spent today"));
        metricsGrid.add(createMetricCard("Yesterday", yesterdayLabel, "Spent yesterday"));
        metricsGrid.add(createMetricCard("Last 7 Days", weekLabel, "Including today"));
        metricsGrid.add(createMetricCard("Total Expenses", totalExpenseLabel, "All recorded expenses"));
        metricsGrid.add(createMetricCard("Current Year", yearLabel, "Spent in " + LocalDate.now().getYear()));
        metricsGrid.add(createMetricCard("Total Budget Allowance", budgetDisplayLabel, "All budget you added"));

        JPanel centerCard = new JPanel();
        centerCard.setLayout(new BoxLayout(centerCard, BoxLayout.Y_AXIS));
        centerCard.setBackground(CARD_BG);
        centerCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(20, 22, 20, 22)));

        JLabel progressTitle = new JLabel("Budget Utilization Status");
        progressTitle.setFont(fontHeader);
        progressTitle.setForeground(TEXT_MAIN);
        progressTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel remainingRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        remainingRow.setOpaque(false);
        remainingRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel remainingTitle = new JLabel("Remaining budget:");
        remainingTitle.setFont(fontLabel);
        remainingTitle.setForeground(TEXT_MAIN);
        remainingLabel.setFont(fontHeader);
        remainingLabel.setBorder(new EmptyBorder(0, 8, 0, 0));
        remainingRow.add(remainingTitle);
        remainingRow.add(remainingLabel);

        progressCaptionLabel = new JLabel("Current spending percentage");
        progressCaptionLabel.setFont(fontSubtitle);
        progressCaptionLabel.setForeground(TEXT_MUTED);
        progressCaptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        budgetProgressBar = new JProgressBar(0, 100);
        budgetProgressBar.setPreferredSize(new Dimension(800, 20));
        budgetProgressBar.setMaximumSize(new Dimension(Short.MAX_VALUE, 20));
        budgetProgressBar.setStringPainted(true);
        budgetProgressBar.setFont(getBold(13f));
        budgetProgressBar.setBackground(Theme.SECONDARY_BG);
        budgetProgressBar.setForeground(PRIMARY_BTN);
        budgetProgressBar.setBorder(new LineBorder(BORDER_COLOR, 1));
        budgetProgressBar.setUI(new BasicProgressBarUI());
        budgetProgressBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        centerCard.add(progressTitle);
        centerCard.add(Box.createRigidArea(new Dimension(0, 4)));
        centerCard.add(remainingRow);
        centerCard.add(progressCaptionLabel);
        centerCard.add(Box.createRigidArea(new Dimension(0, 10)));
        centerCard.add(budgetProgressBar);
        centerCard.add(Box.createRigidArea(new Dimension(0, 22)));

        // Spending per category for the current month
        String month = YearMonth.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
        JLabel categoryTitle = new JLabel("Spending by Category - " + month);
        categoryTitle.setFont(fontHeader);
        categoryTitle.setForeground(TEXT_MAIN);
        categoryTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        categoryModel = new DefaultTableModel(new String[]{"Category", "Amount (PHP)", "Share of Spending"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable categoryTable = new JTable(categoryModel);
        categoryTable.setFont(fontTable);
        categoryTable.setRowHeight(26);
        categoryTable.setRowSelectionAllowed(false);
        categoryTable.setFocusable(false);
        categoryTable.setGridColor(BORDER_COLOR);
        categoryTable.getTableHeader().setFont(fontTableBold);
        categoryTable.getTableHeader().setBackground(Theme.TABLE_HEADER);
        DefaultTableCellRenderer rightAligned = new DefaultTableCellRenderer();
        rightAligned.setHorizontalAlignment(SwingConstants.RIGHT);
        categoryTable.getColumnModel().getColumn(1).setCellRenderer(rightAligned);
        categoryTable.getColumnModel().getColumn(2).setCellRenderer(rightAligned);
        JScrollPane categoryScroll = new JScrollPane(categoryTable);
        categoryScroll.setBorder(new LineBorder(BORDER_COLOR, 1));
        categoryScroll.getViewport().setBackground(CARD_BG);
        categoryScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        categoryScroll.setPreferredSize(new Dimension(800, 170));

        centerCard.add(categoryTitle);
        centerCard.add(Box.createRigidArea(new Dimension(0, 10)));
        centerCard.add(categoryScroll);

        panel.add(metricsGrid, BorderLayout.NORTH);
        panel.add(centerCard, BorderLayout.CENTER);
        return panel;
    }

    // Helper factory method creating reusable metric card panels
    private JPanel createMetricCard(String title, JLabel valueLabel, String subtext) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(18, 20, 18, 20)));

        JLabel titleLbl = new JLabel(title.toUpperCase());
        titleLbl.setFont(getBold(12f));
        titleLbl.setForeground(TEXT_MUTED);

        valueLabel.setFont(fontMetric);
        valueLabel.setForeground(TEXT_MAIN);

        JLabel subLbl = new JLabel(subtext);
        subLbl.setFont(getRegular(12f));
        subLbl.setForeground(TEXT_MUTED);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLbl, BorderLayout.SOUTH);
        return card;
    }

    // White bordered panel used for the cards on the new pages
    private JPanel cardPanel(LayoutManager layout, int padding) {
        JPanel p = new JPanel(layout);
        p.setBackground(CARD_BG);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(padding, padding, padding, padding)));
        return p;
    }

    private JPanel headingBlock(String heading, String sub) {
        JPanel box = new JPanel(new GridLayout(2, 1, 0, 4));
        box.setOpaque(false);
        JLabel h = new JLabel(heading);
        h.setFont(fontHeader);
        h.setForeground(TEXT_MAIN);
        JLabel s = new JLabel(sub);
        s.setFont(fontSubtitle);
        s.setForeground(TEXT_MUTED);
        box.add(h);
        box.add(s);
        return box;
    }

    // Plain read-only table styling; the listed columns are right-aligned
    private void styleSimpleTable(JTable table, int... rightColumns) {
        table.setFont(fontTable);
        table.setRowHeight(30);
        table.setGridColor(BORDER_COLOR);
        table.setSelectionBackground(ROW_SELECTED);
        table.setSelectionForeground(TEXT_MAIN);
        table.getTableHeader().setFont(fontTableBold);
        table.getTableHeader().setBackground(Theme.TABLE_HEADER);
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int col : rightColumns) {
            table.getColumnModel().getColumn(col).setCellRenderer(right);
        }
    }

    private DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // Budget page: add money to the budget allowance
    private JPanel createBudgetPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(BG_CANVAS);
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel formCard = cardPanel(new BorderLayout(0, 14), 22);
        formCard.add(headingBlock("Add Budget", "Every amount you add increases your Total Budget Allowance."),
                BorderLayout.NORTH);

        budgetAmountField = createStyledTextField(12);
        budgetNoteField = createStyledTextField(22);
        JButton addBtn = createStyledButton("Add Budget", PRIMARY_BTN, Color.WHITE, AppIcons.Kind.ADD);
        addBtn.addActionListener(e -> handleAddBudget());

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        row.setOpaque(false);
        JLabel amountLbl = new JLabel("Amount (PHP):");
        amountLbl.setFont(fontLabel);
        JLabel noteLbl = new JLabel("Note:");
        noteLbl.setFont(fontLabel);
        row.add(amountLbl);
        row.add(budgetAmountField);
        row.add(noteLbl);
        row.add(budgetNoteField);
        row.add(addBtn);
        formCard.add(row, BorderLayout.CENTER);

        budgetModel = readOnlyModel("ID", "Date", "Note", "Amount (PHP)");
        budgetTable = new JTable(budgetModel);
        styleSimpleTable(budgetTable, 3);
        budgetTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);   // Ctrl/Shift + click selects several rows
        DefaultTableCellRenderer centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        budgetTable.getColumnModel().getColumn(0).setCellRenderer(centered);
        budgetTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        budgetTable.getColumnModel().getColumn(0).setMaxWidth(90);
        JScrollPane scroll = new JScrollPane(budgetTable);
        scroll.setBorder(new LineBorder(BORDER_COLOR, 1));
        scroll.getViewport().setBackground(CARD_BG);

        // Bottom bar: Update / Delete on the left, the total on the right
        JPanel bottom = cardPanel(new BorderLayout(12, 0), 12);
        JPanel budgetActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        budgetActions.setOpaque(false);
        JButton updateBudgetBtn = createStyledButton("Update Budget", new Color(51, 65, 85), Color.WHITE, AppIcons.Kind.EDIT);
        updateBudgetBtn.addActionListener(e -> handleUpdateBudget());
        JButton deleteBudgetBtn = createStyledButton("Delete Selected", DANGER_BTN, Color.WHITE, AppIcons.Kind.TRASH);
        deleteBudgetBtn.setToolTipText("Ctrl / Shift + click rows to select several");
        deleteBudgetBtn.addActionListener(e -> handleDeleteBudget());
        JButton selectAllBudgetBtn = createStyledButton("Select All", Theme.SECONDARY_BG, TEXT_MAIN);
        selectAllBudgetBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(10, 18, 10, 18)));
        selectAllBudgetBtn.addActionListener(e -> budgetTable.selectAll());
        budgetActions.add(updateBudgetBtn);
        budgetActions.add(deleteBudgetBtn);
        budgetActions.add(selectAllBudgetBtn);

        budgetTotalLabel = new JLabel();
        budgetTotalLabel.setFont(fontHeader);
        budgetTotalLabel.setForeground(PRIMARY_BTN);
        bottom.add(budgetActions, BorderLayout.WEST);
        bottom.add(budgetTotalLabel, BorderLayout.EAST);

        panel.add(formCard, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    // Expense report page: a table of expenses with category and date filters
    private JPanel createReportPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(BG_CANVAS);
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel bar = cardPanel(new FlowLayout(FlowLayout.LEFT, 10, 0), 14);

        reportCategoryCombo = new JComboBox<>();
        reportCategoryCombo.addItem("All");
        for (String c : ExpenseManager.CATEGORIES) reportCategoryCombo.addItem(c);
        reportCategoryCombo.setFont(fontInput);
        reportCategoryCombo.setBackground(CARD_BG);
        reportCategoryCombo.setPreferredSize(new Dimension(150, 36));
        reportCategoryCombo.addActionListener(e -> refreshReport(true));

        reportFromField = createStyledTextField(9);
        reportToField = createStyledTextField(9);
        reportFromField.setToolTipText("YYYY-MM-DD, or leave empty");
        reportToField.setToolTipText("YYYY-MM-DD, or leave empty");

        JButton generateBtn = createStyledButton("Generate", PRIMARY_BTN, Color.WHITE, AppIcons.Kind.REPORT);
        generateBtn.addActionListener(e -> refreshReport(true));
        JButton resetBtn = createStyledButton("Reset", Theme.SECONDARY_BG, TEXT_MAIN);
        resetBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(9, 17, 9, 17)));
        resetBtn.addActionListener(e -> {
            reportCategoryCombo.setSelectedIndex(0);
            reportFromField.setText("");
            reportToField.setText("");
            refreshReport(true);
        });

        bar.add(boldLabel("Category:"));
        bar.add(reportCategoryCombo);
        bar.add(boldLabel("From:"));
        bar.add(reportFromField);
        bar.add(boldLabel("To:"));
        bar.add(reportToField);
        bar.add(generateBtn);
        bar.add(resetBtn);

        reportModel = readOnlyModel("Date", "Description", "Category", "Amount (PHP)", "Notes");
        JTable table = new JTable(reportModel);
        styleSimpleTable(table, 3);
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(220);
        table.getColumnModel().getColumn(2).setPreferredWidth(140);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(240);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(BORDER_COLOR, 1));
        scroll.getViewport().setBackground(CARD_BG);

        JPanel bottom = cardPanel(new FlowLayout(FlowLayout.LEFT, 12, 0), 12);
        reportTotalLabel = new JLabel();
        reportTotalLabel.setFont(fontHeader);
        reportTotalLabel.setForeground(PRIMARY_BTN);
        bottom.add(reportTotalLabel);

        JLabel hint = new JLabel("Dates use YYYY-MM-DD. Leave From / To empty to include every date.");
        hint.setFont(getRegular(12f));
        hint.setForeground(TEXT_MUTED);
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(bar, BorderLayout.NORTH);
        top.add(hint, BorderLayout.SOUTH);

        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(fontLabel);
        l.setForeground(TEXT_MAIN);
        return l;
    }

    // Account page: edit your details and change your password
    private JPanel createAccountPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_CANVAS);
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));

        // Details card
        JPanel detailsCard = cardPanel(new BorderLayout(0, 14), 22);
        detailsCard.add(headingBlock("Account Details", "View and update your personal information."),
                BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JTextField usernameField = createStyledTextField(25);
        usernameField.setText(account.getUsername());
        usernameField.setEditable(false);
        usernameField.setBackground(Theme.TABLE_HEADER);
        accountNameField = createStyledTextField(25);
        accountEmailField = createStyledTextField(25);
        addFormItem(grid, gbc, 0, "Username", usernameField);
        addFormItem(grid, gbc, 1, "Full name *", accountNameField);
        addFormItem(grid, gbc, 2, "Email *", accountEmailField);
        detailsCard.add(grid, BorderLayout.CENTER);
        JPanel detailsActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        detailsActions.setOpaque(false);
        JButton saveBtn = createStyledButton("Save Details", PRIMARY_BTN, Color.WHITE);
        saveBtn.addActionListener(e -> handleSaveAccount());
        detailsActions.add(saveBtn);
        detailsCard.add(detailsActions, BorderLayout.SOUTH);

        // Password card
        JPanel passCard = cardPanel(new BorderLayout(0, 14), 22);
        passCard.add(headingBlock("Change Password", "Use at least 6 characters."), BorderLayout.NORTH);
        JPanel passGrid = new JPanel(new GridBagLayout());
        passGrid.setOpaque(false);
        // Password boxes with an eye button to show / hide what was typed
        PasswordInput currentPassInput = new PasswordInput(25, fontInput);
        PasswordInput newPassInput = new PasswordInput(25, fontInput);
        PasswordInput confirmPassInput = new PasswordInput(25, fontInput);
        currentPassField = currentPassInput.getField();
        newPassField = newPassInput.getField();
        confirmPassField = confirmPassInput.getField();
        addFormItem(passGrid, gbc, 0, "Current password *", currentPassInput);
        addFormItem(passGrid, gbc, 1, "New password *", newPassInput);
        addFormItem(passGrid, gbc, 2, "Confirm new password *", confirmPassInput);
        passCard.add(passGrid, BorderLayout.CENTER);
        JPanel passActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        passActions.setOpaque(false);
        JButton changeBtn = createStyledButton("Change Password", PRIMARY_BTN, Color.WHITE);
        changeBtn.addActionListener(e -> handleChangePassword());
        passActions.add(changeBtn);
        passCard.add(passActions, BorderLayout.SOUTH);

        // Danger zone: delete the whole account
        JPanel deleteCard = cardPanel(new BorderLayout(14, 0), 22);
        deleteCard.add(headingBlock("Delete Account",
                "Permanently deletes your account, all your expenses and all your budget entries."), BorderLayout.CENTER);
        JButton deleteAccountBtn = createStyledButton("Delete My Account", DANGER_BTN, Color.WHITE, AppIcons.Kind.TRASH);
        deleteAccountBtn.addActionListener(e -> handleDeleteAccount());
        JPanel deleteAction = new JPanel(new GridBagLayout());
        deleteAction.setOpaque(false);
        deleteAction.add(deleteAccountBtn);
        deleteCard.add(deleteAction, BorderLayout.EAST);

        JPanel all = new JPanel(new GridLayout(3, 1, 0, 16));
        all.setOpaque(false);
        all.add(detailsCard);
        all.add(passCard);
        all.add(deleteCard);
        panel.add(all, BorderLayout.NORTH);

        // The page scrolls when the window is small
        JScrollPane scroll = new JScrollPane(panel, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(BG_CANVAS);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    // Deletes the logged-in account after the user types the password again
    private void handleDeleteAccount() {
        PasswordInput confirmInput = new PasswordInput(20, fontInput);
        JLabel warning = new JLabel("<html><body style='width:360px'>This permanently deletes the account <b>"
                + account.getUsername() + "</b> together with <b>all of its expenses and budget entries</b>. "
                + "This cannot be undone.<br><br>Type your password to confirm:</body></html>");
        warning.setFont(getRegular(14f));
        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.add(warning, BorderLayout.NORTH);
        box.add(confirmInput, BorderLayout.CENTER);

        Object[] options = {"Delete Account", "Cancel"};
        while (JOptionPane.showOptionDialog(this, box, "Delete Account", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]) == 0) {   // Cancel is the default button
            String error = accounts.deleteAccount(account, new String(confirmInput.getField().getPassword()));
            if (error != null) {
                showNotice(error, JOptionPane.WARNING_MESSAGE);
                confirmInput.getField().setText("");
                continue;
            }
            showNotice("Your account was deleted.", JOptionPane.INFORMATION_MESSAGE);
            new LoginFrame(accounts).setVisible(true);
            dispose();
            return;
        }
    }

    // Expenses Entry Form: Contains only Add Expense and Clear Form buttons
    private JPanel createManagePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_CANVAS);
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel formCard = new JPanel(new BorderLayout(0, 20));
        formCard.setBackground(CARD_BG);
        formCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(26, 26, 26, 26)
        ));

        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBox.setOpaque(false);
        JLabel formHeading = new JLabel("Expenses Entry Form");
        formHeading.setFont(fontHeader);
        formHeading.setForeground(TEXT_MAIN);

        JLabel formSub = new JLabel("Fill in the fields below to record a new expense item.");
        formSub.setFont(fontSubtitle);
        formSub.setForeground(TEXT_MUTED);

        titleBox.add(formHeading);
        titleBox.add(formSub);
        formCard.add(titleBox, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        titleField = createStyledTextField(25);
        // First item is a placeholder, so the user must choose a category on purpose
        String[] categoryChoices = new String[ExpenseManager.CATEGORIES.length + 1];
        categoryChoices[0] = CATEGORY_PLACEHOLDER;
        System.arraycopy(ExpenseManager.CATEGORIES, 0, categoryChoices, 1, ExpenseManager.CATEGORIES.length);
        categoryCombo = new JComboBox<>(categoryChoices);
        categoryCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (CATEGORY_PLACEHOLDER.equals(value) && !isSelected) c.setForeground(TEXT_MUTED);   // grey placeholder
                return c;
            }
        });
        categoryCombo.setFont(fontInput);
        categoryCombo.setBackground(CARD_BG);
        categoryCombo.setForeground(TEXT_MAIN);
        categoryCombo.setPreferredSize(new Dimension(200, 38));

        amountField = createStyledTextField(25);
        dateField = createStyledTextField(25);
        dateField.setText(LocalDate.now().toString());

        notesArea = new JTextArea(4, 25);
        notesArea.setFont(fontInput);
        notesArea.setForeground(TEXT_MAIN);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane notesScroll = new JScrollPane(notesArea);
        notesScroll.setBorder(new LineBorder(BORDER_COLOR, 1));

        titleHint = new FieldHint(titleField);
        categoryHint = new FieldHint(categoryCombo);
        categoryCombo.addActionListener(e -> {
            if (categoryCombo.getSelectedIndex() > 0) categoryHint.clear();   // a real category was chosen
        });
        amountHint = new FieldHint(amountField);
        dateHint = new FieldHint(dateField);

        // Wrong characters are blocked while typing and the reason is shown in red under the field
        InputRules.limitInput(titleField, titleHint, text -> text.length() <= MAX_TITLE,
                "Description can be at most " + MAX_TITLE + " characters.");
        InputRules.limitInput(amountField, amountHint, text -> text.matches("\\d{0,10}(\\.\\d{0,2})?"),
                "Amount: numbers only, for example 150.50 (up to 2 decimal places).");
        InputRules.limitInput(dateField, dateHint, text -> text.matches("[0-9-]{0,10}"),
                "Date: numbers and dashes only (YYYY-MM-DD).");
        dateField.getDocument().addDocumentListener(new DocumentListener() {
            private void check() {
                String text = dateField.getText().trim();
                if (text.length() == 10 && dateProblem(text) != null) dateHint.show(dateProblem(text));
            }
            @Override public void insertUpdate(DocumentEvent e) { check(); }
            @Override public void removeUpdate(DocumentEvent e) { }
            @Override public void changedUpdate(DocumentEvent e) { }
        });

        // Leaving a required field blank (clicking away or pressing Tab) shows the red note right away
        InputRules.warnIfBlank(titleField, titleHint, () -> titleField.getText().trim().isEmpty(), BLANK_DESCRIPTION);
        InputRules.warnIfBlank(categoryCombo, categoryHint, () -> categoryCombo.getSelectedIndex() <= 0, BLANK_CATEGORY);
        InputRules.warnIfBlank(amountField, amountHint, () -> amountField.getText().trim().isEmpty(), BLANK_AMOUNT);
        InputRules.warnIfBlank(dateField, dateHint, () -> dateField.getText().trim().isEmpty(), BLANK_DATE);

        int row = 0;
        addFormItem(grid, gbc, row++, "Description / Title *", titleField);
        addHintRow(grid, gbc, row++, titleHint);
        addFormItem(grid, gbc, row++, "Category *", categoryCombo);
        addHintRow(grid, gbc, row++, categoryHint);
        addFormItem(grid, gbc, row++, "Amount (PHP) *", amountField);
        addHintRow(grid, gbc, row++, amountHint);
        addFormItem(grid, gbc, row++, "Date (YYYY-MM-DD) *", dateField);
        addHintRow(grid, gbc, row++, dateHint);
        addFormItem(grid, gbc, row++, "Notes", notesScroll);

        formCard.add(grid, BorderLayout.CENTER);

        // Actions: strictly Add Expense and Clear Form
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        actions.setOpaque(false);

        JButton addBtn = createStyledButton("Add Expense", PRIMARY_BTN, Color.WHITE, AppIcons.Kind.ADD);
        addBtn.addActionListener(e -> handleAddExpense());

        JButton clearBtn = createStyledButton("Clear Form", Theme.SECONDARY_BG, TEXT_MAIN);
        clearBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(9, 17, 9, 17)));
        clearBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(10, 18, 10, 18)));
        clearBtn.addActionListener(e -> clearForm());

        actions.add(addBtn);
        actions.add(clearBtn);

        formCard.add(actions, BorderLayout.SOUTH);
        panel.add(formCard, BorderLayout.NORTH);

        return panel;
    }

    // Returns what is wrong with a date text, or null if it is fine
    private String dateProblem(String text) {
        LocalDate parsed;
        try {
            parsed = LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            return "Not a valid date. Use YYYY-MM-DD, for example " + LocalDate.now() + ".";
        }
        return parsed.isAfter(LocalDate.now()) ? "The date cannot be in the future." : null;
    }

    // Checks every field of the Add Expense form at once and marks all wrong ones in red
    private boolean validateAddForm() {
        JComponent firstWrong = null;

        if (titleField.getText().trim().isEmpty()) {
            titleHint.show(BLANK_DESCRIPTION);
            firstWrong = titleField;
        } else {
            titleHint.clear();
        }

        if (categoryCombo.getSelectedIndex() <= 0) {
            categoryHint.show(BLANK_CATEGORY);
            if (firstWrong == null) firstWrong = categoryCombo;
        } else {
            categoryHint.clear();
        }

        String amountText = amountField.getText().trim();
        String amountProblem = null;
        if (amountText.isEmpty()) {
            amountProblem = BLANK_AMOUNT;
        } else {
            try {
                if (!(Double.parseDouble(amountText) > 0)) amountProblem = "Amount must be greater than zero.";
            } catch (NumberFormatException e) {
                amountProblem = "Enter a valid amount, for example 150.50.";
            }
        }
        if (amountProblem != null) {
            amountHint.show(amountProblem);
            if (firstWrong == null) firstWrong = amountField;
        } else {
            amountHint.clear();
        }

        String dateText = dateField.getText().trim();
        String dateIssue = dateText.isEmpty() ? BLANK_DATE : dateProblem(dateText);
        if (dateIssue != null) {
            dateHint.show(dateIssue);
            if (firstWrong == null) firstWrong = dateField;
        } else {
            dateHint.clear();
        }

        if (firstWrong != null) {
            firstWrong.requestFocus();
            return false;
        }
        return true;
    }

    // Puts a field's red hint on its own row, under the field
    private void addHintRow(JPanel panel, GridBagConstraints gbc, int row, FieldHint hint) {
        Insets old = gbc.insets;
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 0.78;
        gbc.insets = new Insets(0, 8, 0, 8);
        panel.add(hint, gbc);
        gbc.insets = old;
    }

    // Helper to add labeled rows into the GridBagLayout form
    private void addFormItem(JPanel panel, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.22;
        JLabel lbl = new JLabel(label);
        lbl.setFont(fontLabel);
        lbl.setForeground(TEXT_MAIN);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.78;
        panel.add(comp, gbc);
    }

    // Expense Records & History: Houses Table, Search, and Update & Delete actions
    private JPanel createRecordsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(BG_CANVAS);
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));

        // Filter and Search Toolbar
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(CARD_BG);
        bar.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(14, 18, 14, 18)
        ));

        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftControls.setOpaque(false);

        JLabel filterLbl = new JLabel("Category:");
        filterLbl.setFont(fontLabel);
        filterLbl.setForeground(TEXT_MAIN);

        String[] filterOptions = {"All", "Food & Dining", "Transportation", "Utilities", "Education", "Entertainment", "Health", "Shopping", "Others"};
        filterCategoryCombo = new JComboBox<>(filterOptions);
        filterCategoryCombo.setFont(fontInput);
        filterCategoryCombo.setBackground(CARD_BG);
        filterCategoryCombo.setForeground(TEXT_MAIN);
        filterCategoryCombo.setPreferredSize(new Dimension(180, 36));
        filterCategoryCombo.addActionListener(e -> applyFilter());

        JLabel searchLbl = new JLabel("Search:");
        searchLbl.setFont(fontLabel);
        searchLbl.setForeground(TEXT_MAIN);

        searchField = createStyledTextField(15);
        searchField.setPreferredSize(new Dimension(200, 36));

        searchField.addActionListener(e -> applyFilter()); // Enter key also searches

        JButton searchBtn = createStyledButton("Search", PRIMARY_BTN, Color.WHITE, AppIcons.Kind.SEARCH);
        searchBtn.addActionListener(e -> applyFilter());

        JButton resetBtn = createStyledButton("Reset", Theme.SECONDARY_BG, TEXT_MAIN);
        resetBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(9, 17, 9, 17)));
        resetBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(8, 14, 8, 14)));
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            filterCategoryCombo.setSelectedIndex(0);
            applyFilter();
        });

        // Second row: sort by any column, ascending or descending (clicking a column header does the same)
        JPanel sortControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        sortControls.setOpaque(false);
        JLabel sortLbl = new JLabel("Sort by:");
        sortLbl.setFont(fontLabel);
        sortLbl.setForeground(TEXT_MAIN);
        sortByCombo = new JComboBox<>(new String[]{"ID", "Description", "Category", "Amount", "Date", "Notes"});
        sortByCombo.setFont(fontInput);
        sortByCombo.setBackground(CARD_BG);
        sortByCombo.setForeground(TEXT_MAIN);
        sortByCombo.setPreferredSize(new Dimension(180, 36));
        sortByCombo.addActionListener(e -> applySortFromControls());
        sortOrderBtn = createStyledButton("\u2191 Ascending", Theme.SECONDARY_BG, TEXT_MAIN);
        sortOrderBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(8, 14, 8, 14)));
        sortOrderBtn.setToolTipText("Click to switch between ascending and descending");
        sortOrderBtn.addActionListener(e -> {
            sortAscending = !sortAscending;
            updateSortOrderButton();
            applySortFromControls();
        });
        sortControls.add(sortLbl);
        sortControls.add(sortByCombo);
        sortControls.add(sortOrderBtn);

        leftControls.add(filterLbl);
        leftControls.add(filterCategoryCombo);
        leftControls.add(Box.createRigidArea(new Dimension(8, 0)));
        leftControls.add(searchLbl);
        leftControls.add(searchField);
        leftControls.add(searchBtn);
        leftControls.add(resetBtn);

        tableCountLabel = new JLabel("0 records found");
        tableCountLabel.setFont(getBold(14f));
        tableCountLabel.setForeground(TEXT_MUTED);

        JPanel barRows = new JPanel(new GridLayout(2, 1, 0, 12));
        barRows.setOpaque(false);
        barRows.add(leftControls);
        barRows.add(sortControls);
        bar.add(barRows, BorderLayout.WEST);

        // Records Table
        String[] columnNames = {"ID", "Description", "Category", "Amount (PHP)", "Date", "Notes"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        expenseTable = new JTable(tableModel);
        expenseTable.setFont(fontTable);
        expenseTable.setForeground(TEXT_MAIN);
        expenseTable.setRowHeight(38);
        expenseTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);   // Ctrl/Shift + click selects several rows
        expenseTable.setShowGrid(true);
        expenseTable.setGridColor(BORDER_COLOR);
        expenseTable.setSelectionBackground(ROW_SELECTED);
        expenseTable.setSelectionForeground(TEXT_MAIN);

        JTableHeader header = expenseTable.getTableHeader();
        header.setFont(getBold(14f));
        header.setBackground(Theme.TABLE_HEADER);
        header.setForeground(TEXT_MAIN);
        header.setPreferredSize(new Dimension(0, 40));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        // Custom cell renderer: polymorphism in Swing table rendering
        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                if (isSelected) {
                    c.setBackground(ROW_SELECTED);
                    c.setForeground(TEXT_MAIN);
                } else {
                    c.setBackground(row % 2 == 0 ? CARD_BG : Theme.ROW_ALT);
                    c.setForeground(TEXT_MAIN);
                }
                if (col == 3) {
                    setHorizontalAlignment(SwingConstants.RIGHT);
                    setFont(fontTableBold);
                } else if (col == 0) {
                    setHorizontalAlignment(SwingConstants.CENTER);
                    setFont(fontTableBold);
                } else {
                    setHorizontalAlignment(SwingConstants.LEFT);
                    setFont(fontTable);
                }
                return c;
            }
        };

        for (int i = 0; i < expenseTable.getColumnCount(); i++) {
            expenseTable.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        expenseTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        expenseTable.getColumnModel().getColumn(1).setPreferredWidth(230);
        expenseTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        expenseTable.getColumnModel().getColumn(3).setPreferredWidth(140);
        expenseTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        expenseTable.getColumnModel().getColumn(5).setPreferredWidth(280);

        // Sorting: click a column header, or use the Sort by controls above the table
        expenseSorter = new TableRowSorter<>(tableModel);
        Comparator<Object> textOrder = (x, y) -> String.CASE_INSENSITIVE_ORDER.compare(x.toString(), y.toString());
        Comparator<Object> moneyOrder = (x, y) -> Double.compare(
                Double.parseDouble(x.toString().replace(",", "")), Double.parseDouble(y.toString().replace(",", "")));
        expenseSorter.setComparator(1, textOrder);
        expenseSorter.setComparator(2, textOrder);
        expenseSorter.setComparator(3, moneyOrder);     // "1,250.00" must sort as a number, not as text
        expenseSorter.setComparator(5, textOrder);      // ID (column 0) is a number and Date (column 4) is yyyy-MM-dd, so they sort correctly as is
        expenseTable.setRowSorter(expenseSorter);
        expenseSorter.setSortKeys(List.of(new RowSorter.SortKey(0, SortOrder.ASCENDING)));
        expenseSorter.addRowSorterListener(e -> {
            if (e.getType() != javax.swing.event.RowSorterEvent.Type.SORT_ORDER_CHANGED) return;
            List<? extends RowSorter.SortKey> keys = expenseSorter.getSortKeys();
            if (keys.isEmpty()) return;
            syncingSort = true;                          // a header click updates the Sort by controls
            sortByCombo.setSelectedIndex(keys.get(0).getColumn());
            sortAscending = keys.get(0).getSortOrder() == SortOrder.ASCENDING;
            updateSortOrderButton();
            syncingSort = false;
        });

        JScrollPane tableScroll = new JScrollPane(expenseTable);
        tableScroll.setBorder(new LineBorder(BORDER_COLOR, 1));
        tableScroll.getViewport().setBackground(CARD_BG);

        // Bottom Action Bar: Update Record & Delete Record
        JPanel bottomRecordActions = new JPanel(new BorderLayout(12, 0));
        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        leftActions.setOpaque(false);
        bottomRecordActions.setBackground(CARD_BG);
        bottomRecordActions.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(8, 14, 8, 14)
        ));

        JButton updateBtn = createStyledButton("Update Record", new Color(51, 65, 85), Color.WHITE, AppIcons.Kind.EDIT);
        updateBtn.addActionListener(e -> handleUpdateExpenseInRecords());

        JButton deleteBtn = createStyledButton("Delete Selected", DANGER_BTN, Color.WHITE, AppIcons.Kind.TRASH);
        deleteBtn.addActionListener(e -> handleDeleteExpenseInRecords());

        JButton selectAllBtn = createStyledButton("Select All", Theme.SECONDARY_BG, TEXT_MAIN);
        selectAllBtn.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(10, 18, 10, 18)));
        selectAllBtn.addActionListener(e -> expenseTable.selectAll());

        JLabel tipLbl = new JLabel("Ctrl / Shift + click: select many");
        tipLbl.setFont(getRegular(13f));
        tipLbl.setForeground(TEXT_MUTED);

        leftActions.add(updateBtn);
        leftActions.add(deleteBtn);
        leftActions.add(selectAllBtn);
        leftActions.add(Box.createRigidArea(new Dimension(6, 0)));
        leftActions.add(tipLbl);
        bottomRecordActions.add(leftActions, BorderLayout.WEST);
        bottomRecordActions.add(tableCountLabel, BorderLayout.EAST);   // record count stays on one line, at the right

        panel.add(bar, BorderLayout.NORTH);
        panel.add(tableScroll, BorderLayout.CENTER);
        panel.add(bottomRecordActions, BorderLayout.SOUTH);

        return panel;
    }

    // Creates consistent input text fields
    private JTextField createStyledTextField(int columns) {
        return styleField(new JTextField(columns));
    }

    private <T extends JTextField> T styleField(T field) {
        field.setFont(fontInput);
        field.setForeground(TEXT_MAIN);
        field.setCaretColor(TEXT_MAIN);
        field.setBackground(CARD_BG);
        field.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1),
                new EmptyBorder(8, 12, 8, 12)
        ));
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 38));
        return field;
    }

    // Creates styled button components
    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(fontButton);
        btn.setForeground(fg);
        btn.setBackground(bg);
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(10, 18, 10, 18));
        return btn;
    }

    // Same button with an icon in front of the text
    private JButton createStyledButton(String text, Color bg, Color fg, AppIcons.Kind icon) {
        JButton btn = createStyledButton(text, bg, fg);
        btn.setIcon(AppIcons.glyph(icon, 16, fg));
        btn.setIconTextGap(8);
        return btn;
    }

    // Validates inputs and delegates expense addition to ExpenseManager
    private void handleAddExpense() {
        // Wrong fields are marked in red with a message under them; nothing is saved until all are fine
        if (!validateAddForm()) return;

        String title = titleField.getText().trim();
        String category = (String) categoryCombo.getSelectedItem();
        double amount = Math.round(Double.parseDouble(amountField.getText().trim()) * 100) / 100.0;   // centavos only
        LocalDate date = LocalDate.parse(dateField.getText().trim());
        String notes = notesArea.getText().trim();

        // Delegate persistence to controller
        manager.addExpense(title, category, amount, date, notes);
        showNotice("Expense record added successfully.", JOptionPane.INFORMATION_MESSAGE);
        clearForm();
        refreshAllViews();
    }

    // Updates an existing record selected from the records table
    private void handleUpdateExpenseInRecords() {
        if (expenseTable.getSelectedRowCount() > 1) {
            showNotice("Please select only one record to update.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int selectedRow = expenseTable.getSelectedRow();
        if (selectedRow != -1) selectedRow = expenseTable.convertRowIndexToModel(selectedRow);   // table may be sorted
        if (selectedRow == -1) {
            showNotice("Please select a record from the table to update.", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = Integer.parseInt(tableModel.getValueAt(selectedRow, 0).toString());
        String currentTitle = tableModel.getValueAt(selectedRow, 1).toString();
        String currentCategory = tableModel.getValueAt(selectedRow, 2).toString();
        String currentAmount = tableModel.getValueAt(selectedRow, 3).toString().replace(",", "");
        String currentDate = tableModel.getValueAt(selectedRow, 4).toString();
        String currentNotes = tableModel.getValueAt(selectedRow, 5).toString();

        // Modal Update Dialog for clean user experience
        JPanel editPanel = new JPanel(new GridLayout(5, 2, 8, 10));
        // Description and category are shown but locked (grey); only amount, date and notes can be changed
        JTextField editTitleField = new JTextField(currentTitle);
        editTitleField.setEditable(false);
        editTitleField.setBackground(Theme.SECONDARY_BG);
        JTextField editCategoryField = new JTextField(currentCategory);
        editCategoryField.setEditable(false);
        editCategoryField.setBackground(Theme.SECONDARY_BG);
        JTextField editAmountField = new JTextField(currentAmount);
        JTextField editDateField = new JTextField(currentDate);
        JTextField editNotesField = new JTextField(currentNotes);

        editPanel.add(new JLabel("Description (locked) :"));
        editPanel.add(editTitleField);
        editPanel.add(new JLabel("Category (locked) :"));
        editPanel.add(editCategoryField);
        editPanel.add(new JLabel("Amount (PHP) * :"));
        editPanel.add(editAmountField);
        editPanel.add(new JLabel("Date (YYYY-MM-DD) * :"));
        editPanel.add(editDateField);
        editPanel.add(new JLabel("Notes :"));
        editPanel.add(editNotesField);

        // Reopen the dialog until the input is valid or the user cancels, keeping what was typed
        while (JOptionPane.showConfirmDialog(this, editPanel, "Update Record #" + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String newAmountStr = editAmountField.getText().trim();
            String newDateStr = editDateField.getText().trim();
            String newNotes = editNotesField.getText().trim();

            double newAmount;
            try {
                newAmount = Double.parseDouble(newAmountStr);
            } catch (NumberFormatException e) {
                showNotice("Invalid numeric amount.", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            if (!Double.isFinite(newAmount) || newAmount <= 0 || newAmount > MAX_AMOUNT) {
                showNotice("Amount must be a number greater than zero.", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            newAmount = Math.round(newAmount * 100) / 100.0;

            LocalDate newDate;
            try {
                newDate = LocalDate.parse(newDateStr);
            } catch (DateTimeParseException e) {
                showNotice("Invalid date format (YYYY-MM-DD).", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            if (newDate.isAfter(LocalDate.now())) {
                showNotice("Date cannot be in the future.", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            // Perform update via manager
            if (manager.updateExpense(id, newAmount, newDate, newNotes)) {
                showNotice("Record #" + id + " updated successfully.", JOptionPane.INFORMATION_MESSAGE);
                refreshAllViews();
            }
            break;
        }
    }

    // Deletes the selected record(s) from the records table (one or many at once)
    private void handleDeleteExpenseInRecords() {
        int[] rows = expenseTable.getSelectedRows();
        for (int i = 0; i < rows.length; i++) rows[i] = expenseTable.convertRowIndexToModel(rows[i]);   // table may be sorted
        if (rows.length == 0) {
            showNotice("Please select one or more records from the table to delete.", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<Integer> ids = new ArrayList<>();
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < rows.length; i++) {
            ids.add(Integer.parseInt(tableModel.getValueAt(rows[i], 0).toString()));
            if (i < 5) names.append("\n  - ").append(tableModel.getValueAt(rows[i], 1));
        }
        if (rows.length > 5) names.append("\n  ...and ").append(rows.length - 5).append(" more");

        String question = rows.length == 1
                ? "Are you sure you want to delete record #" + ids.get(0) + " (" + tableModel.getValueAt(rows[0], 1) + ")?"
                : "Are you sure you want to delete these " + rows.length + " records?" + names + "\n\nThis cannot be undone.";

        int choice = JOptionPane.showConfirmDialog(this, question, "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;

        int deleted = manager.deleteExpenses(ids);
        if (deleted == 0) {
            showNotice("Nothing was deleted. The selected records no longer exist.", JOptionPane.WARNING_MESSAGE);
        } else if (deleted == 1) {
            showNotice("1 record deleted successfully.", JOptionPane.INFORMATION_MESSAGE);
        } else {
            showNotice(deleted + " records deleted successfully.", JOptionPane.INFORMATION_MESSAGE);
        }
        refreshAllViews();
    }

    // Changes the amount, date and note of the selected budget entry
    private void handleUpdateBudget() {
        if (budgetTable.getSelectedRowCount() > 1) {
            showNotice("Please select only one budget entry to update.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int selectedRow = budgetTable.getSelectedRow();
        if (selectedRow == -1) {
            showNotice("Please select a budget entry from the table to update.", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = Integer.parseInt(budgetModel.getValueAt(selectedRow, 0).toString());
        JTextField editDateField = new JTextField(budgetModel.getValueAt(selectedRow, 1).toString());
        JTextField editNoteField = new JTextField(budgetModel.getValueAt(selectedRow, 2).toString());
        JTextField editAmountField = new JTextField(budgetModel.getValueAt(selectedRow, 3).toString().replace(",", ""));

        JPanel editPanel = new JPanel(new GridLayout(3, 2, 8, 10));
        editPanel.add(new JLabel("Amount (PHP) * :"));
        editPanel.add(editAmountField);
        editPanel.add(new JLabel("Date (YYYY-MM-DD) * :"));
        editPanel.add(editDateField);
        editPanel.add(new JLabel("Note :"));
        editPanel.add(editNoteField);

        // Reopen the dialog until the input is valid or the user cancels, keeping what was typed
        while (JOptionPane.showConfirmDialog(this, editPanel, "Update Budget Entry #" + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String note = editNoteField.getText().trim();
            if (note.length() > MAX_NOTE) {
                showNotice("Note is too long (maximum " + MAX_NOTE + " characters).", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            double amount;
            try {
                amount = Double.parseDouble(editAmountField.getText().trim());
            } catch (NumberFormatException e) {
                showNotice("Invalid numeric amount.", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            if (!Double.isFinite(amount) || amount <= 0 || amount > MAX_AMOUNT) {
                showNotice("Amount must be a number greater than zero.", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            amount = Math.round(amount * 100) / 100.0;

            LocalDate date;
            try {
                date = LocalDate.parse(editDateField.getText().trim());
            } catch (DateTimeParseException e) {
                showNotice("Invalid date format (YYYY-MM-DD).", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            if (date.isAfter(LocalDate.now())) {
                showNotice("Date cannot be in the future.", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            if (manager.updateBudget(id, amount, date, note)) {
                showNotice("Budget entry #" + id + " updated successfully.", JOptionPane.INFORMATION_MESSAGE);
                refreshAllViews();
            } else {
                showNotice("That budget entry no longer exists.", JOptionPane.WARNING_MESSAGE);
                refreshAllViews();
            }
            break;
        }
    }

    // Deletes the selected budget entries (one or many at once)
    private void handleDeleteBudget() {
        int[] rows = budgetTable.getSelectedRows();
        if (rows.length == 0) {
            showNotice("Please select one or more budget entries from the table to delete.", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<Integer> ids = new ArrayList<>();
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < rows.length; i++) {
            ids.add(Integer.parseInt(budgetModel.getValueAt(rows[i], 0).toString()));
            if (i < 5) {
                names.append("\n  - ").append(budgetModel.getValueAt(rows[i], 1))
                        .append("  PHP ").append(budgetModel.getValueAt(rows[i], 3));
            }
        }
        if (rows.length > 5) names.append("\n  ...and ").append(rows.length - 5).append(" more");

        String question = rows.length == 1
                ? "Are you sure you want to delete budget entry #" + ids.get(0) + " (PHP " + budgetModel.getValueAt(rows[0], 3) + ")?"
                : "Are you sure you want to delete these " + rows.length + " budget entries?" + names
                + "\n\nYour Total Budget Allowance will go down. This cannot be undone.";

        if (JOptionPane.showConfirmDialog(this, question, "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        int deleted = manager.deleteBudgets(ids);
        if (deleted == 0) {
            showNotice("Nothing was deleted. The selected entries no longer exist.", JOptionPane.WARNING_MESSAGE);
        } else if (deleted == 1) {
            showNotice("1 budget entry deleted successfully.", JOptionPane.INFORMATION_MESSAGE);
        } else {
            showNotice(deleted + " budget entries deleted successfully.", JOptionPane.INFORMATION_MESSAGE);
        }
        refreshAllViews();
    }

    // Adds an amount to the budget allowance
    private void handleAddBudget() {
        double amount;
        try {
            amount = Double.parseDouble(budgetAmountField.getText().trim());
        } catch (NumberFormatException e) {
            showNotice("Please enter a valid budget amount.", JOptionPane.WARNING_MESSAGE);
            budgetAmountField.requestFocus();
            return;
        }
        if (!Double.isFinite(amount) || amount <= 0 || amount > MAX_AMOUNT) {
            showNotice("Budget amount must be a number greater than zero.", JOptionPane.WARNING_MESSAGE);
            budgetAmountField.requestFocus();
            return;
        }
        if (budgetNoteField.getText().trim().length() > MAX_NOTE) {
            showNotice("Note is too long (maximum " + MAX_NOTE + " characters).", JOptionPane.WARNING_MESSAGE);
            budgetNoteField.requestFocus();
            return;
        }
        amount = Math.round(amount * 100) / 100.0;
        manager.addBudget(amount, budgetNoteField.getText().trim());
        budgetAmountField.setText("");
        budgetNoteField.setText("");
        refreshAllViews();
        showNotice(String.format("Added PHP %,.2f to your budget.", amount), JOptionPane.INFORMATION_MESSAGE);
    }

    // Saves the name and email of the logged-in account
    private void handleSaveAccount() {
        String name = accountNameField.getText().trim();
        String email = accountEmailField.getText().trim();
        if (name.isEmpty()) {
            showNotice("Full name cannot be empty.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!AccountManager.isValidEmail(email)) {
            showNotice("Please enter a valid email address.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (name.length() > MAX_NAME || email.length() > MAX_EMAIL) {
            showNotice("Name (max " + MAX_NAME + ") or email (max " + MAX_EMAIL + ") is too long.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        account.setFullName(name);
        account.setEmail(email);
        accounts.saveAccount(account);
        refreshAllViews();
        showNotice("Account details saved.", JOptionPane.INFORMATION_MESSAGE);
    }

    // Changes the password after checking the current one
    private void handleChangePassword() {
        String current = new String(currentPassField.getPassword());
        String next = new String(newPassField.getPassword());
        String confirm = new String(confirmPassField.getPassword());
        if (!account.checkPassword(current)) {
            showNotice("Current password is wrong.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (next.length() < 6) {
            showNotice("New password must be at least 6 characters.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!next.equals(confirm)) {
            showNotice("New passwords do not match.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        account.setPassword(next);
        accounts.saveAccount(account);
        currentPassField.setText("");
        newPassField.setText("");
        confirmPassField.setText("");
        showNotice("Password changed.", JOptionPane.INFORMATION_MESSAGE);
    }

    // Resets entry form fields to initial blank state
    private void clearForm() {
        titleField.setText("");
        categoryCombo.setSelectedIndex(0);
        amountField.setText("");
        dateField.setText(LocalDate.now().toString());
        notesArea.setText("");
        titleHint.clear();
        categoryHint.clear();
        amountHint.clear();
        dateHint.clear();
    }

    // Applies the Sort by column and the Ascending / Descending choice to the records table
    private void applySortFromControls() {
        if (syncingSort || expenseSorter == null) return;
        expenseSorter.setSortKeys(List.of(new RowSorter.SortKey(sortByCombo.getSelectedIndex(),
                sortAscending ? SortOrder.ASCENDING : SortOrder.DESCENDING)));
    }

    private void updateSortOrderButton() {
        sortOrderBtn.setText(sortAscending ? "\u2191 Ascending" : "\u2193 Descending");
    }

    // Filters and populates table rows according to category and search terms
    private void applyFilter() {
        String selectedCategory = (String) filterCategoryCombo.getSelectedItem();
        String query = searchField.getText().trim().toLowerCase();

        tableModel.setRowCount(0);
        List<Expense> expenses = manager.getAllExpenses();
        int count = 0;

        for (Expense exp : expenses) {
            boolean categoryMatch = "All".equalsIgnoreCase(selectedCategory) || exp.getCategory().equalsIgnoreCase(selectedCategory);
            boolean queryMatch = query.isEmpty() ||
                    exp.getTitle().toLowerCase().contains(query) ||
                    exp.getNotes().toLowerCase().contains(query) ||
                    String.valueOf(exp.getId()).equals(query);

            if (categoryMatch && queryMatch) {
                count++;
                tableModel.addRow(new Object[]{
                        exp.getId(),
                        exp.getTitle(),
                        exp.getCategory(),
                        String.format("%,.2f", exp.getAmount()),
                        exp.getDate().toString(),
                        exp.getNotes()
                });
            }
        }
        if (tableCountLabel != null) {
            tableCountLabel.setText(count + " records found");
        }
    }

    // Fills the report table using the category and date filters
    private void refreshReport(boolean showErrors) {
        LocalDate from = null;
        LocalDate to = null;
        try {
            if (!reportFromField.getText().trim().isEmpty()) from = LocalDate.parse(reportFromField.getText().trim());
            if (!reportToField.getText().trim().isEmpty()) to = LocalDate.parse(reportToField.getText().trim());
        } catch (DateTimeParseException e) {
            if (showErrors) showNotice("Use the date format YYYY-MM-DD, or leave it empty.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (from != null && to != null && from.isAfter(to)) {
            if (showErrors) showNotice("The 'From' date cannot be after the 'To' date.", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String category = (String) reportCategoryCombo.getSelectedItem();
        List<Expense> rows = new ArrayList<>();
        for (Expense exp : manager.getAllExpenses()) {
            boolean categoryOk = "All".equals(category) || exp.getCategory().equals(category);
            boolean fromOk = from == null || !exp.getDate().isBefore(from);
            boolean toOk = to == null || !exp.getDate().isAfter(to);
            if (categoryOk && fromOk && toOk) rows.add(exp);
        }
        rows.sort(Comparator.comparing(Expense::getDate).thenComparing(Expense::getId).reversed());

        reportModel.setRowCount(0);
        double total = 0;
        for (Expense exp : rows) {
            total += exp.getAmount();
            reportModel.addRow(new Object[]{exp.getDate().toString(), exp.getTitle(), exp.getCategory(),
                    String.format("%,.2f", exp.getAmount()), exp.getNotes()});
        }
        reportTotalLabel.setText(rows.size() + " record(s)     Total: " + money(total));
    }

    private static String money(double amount) {
        return String.format("PHP %,.2f", amount);
    }

    // Synchronizes all UI components with the underlying ExpenseManager state
    private void refreshAllViews() {
        applyFilter();
        refreshReport(false);

        LocalDate today = LocalDate.now();
        double total = manager.getTotalExpenses();
        double budget = manager.getTotalBudget();
        double remaining = manager.getRemainingBudget();

        welcomeLabel.setText("Welcome, " + account.getFullName() + "   ");
        todayLabel.setText(money(manager.getTotalOn(today)));
        yesterdayLabel.setText(money(manager.getTotalOn(today.minusDays(1))));
        weekLabel.setText(money(manager.getTotalBetween(today.minusDays(6), today)));
        totalExpenseLabel.setText(money(total));
        yearLabel.setText(money(manager.getTotalForYear(today.getYear())));
        budgetDisplayLabel.setText(money(budget));
        remainingLabel.setText(money(remaining));
        remainingLabel.setForeground(remaining < 0 ? DANGER_BTN : SUCCESS_COLOR);

        // The caption shows the real percentage; the bar itself stops at 100
        long percentage = budget > 0 ? Math.round((total / budget) * 100) : 0;
        budgetProgressBar.setValue((int) Math.min(100, percentage));

        if (budget <= 0) {
            budgetProgressBar.setForeground(PRIMARY_BTN);
            progressCaptionLabel.setText("No budget yet - add one on the Budget page");
        } else if (total > budget) {
            budgetProgressBar.setForeground(DANGER_BTN);
            progressCaptionLabel.setText(String.format("Over budget by PHP %,.2f", total - budget));
        } else if (percentage >= 80) {
            budgetProgressBar.setForeground(Theme.WARNING); // Amber
            progressCaptionLabel.setText(percentage + "% spent - Approaching budget limit");
        } else {
            budgetProgressBar.setForeground(PRIMARY_BTN);
            progressCaptionLabel.setText(percentage + "% of your budget allowance spent");
        }

        // Spending by category (current month)
        java.util.Map<String, Double> categoryTotals = manager.getCategoryTotals();
        double monthTotal = 0;
        for (double amount : categoryTotals.values()) monthTotal += amount;
        final double shareBase = monthTotal;
        categoryModel.setRowCount(0);
        categoryTotals.forEach((category, amount) -> categoryModel.addRow(new Object[]{
                category,
                String.format("%,.2f", amount),
                String.format("%.1f%%", amount / shareBase * 100)
        }));

        // Budget history
        budgetModel.setRowCount(0);
        for (BudgetEntry entry : manager.getBudgetEntries()) {
            budgetModel.addRow(new Object[]{entry.getId(), entry.getDate().toString(), entry.getNote(),
                    String.format("%,.2f", entry.getAmount())});
        }
        budgetTotalLabel.setText("Total budget allowance: " + money(budget));
    }

    // Dialog helper for uniform notification popups
    private void showNotice(String message, int messageType) {
        JOptionPane.showMessageDialog(this, message, "Notice", messageType);
    }
}
