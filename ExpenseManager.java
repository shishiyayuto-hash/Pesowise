package model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OOP Concepts: Abstraction, Separation of Concerns, Single Responsibility
 * ExpenseManager acts as the business logic and data controller for ONE user.
 * It keeps a copy of the user's rows in memory for fast calculations and writes every change
 * through an ExpenseStore (the MySQL database), so UI code never touches SQL.
 */
public class ExpenseManager {
    public static final String[] CATEGORIES = {"Food & Dining", "Transportation", "Utilities",
            "Education", "Entertainment", "Health", "Shopping", "Others"};

    public static final int MAX_TEXT = 255;
    public static final double MAX_AMOUNT = 9_999_999_999.99;   // DECIMAL(12,2)

    // In-memory copies of the database rows
    private final List<Expense> expenses = new ArrayList<>();
    private final List<BudgetEntry> budgets = new ArrayList<>();

    // Where the data is saved (the database)
    private final ExpenseStore store;

    public ExpenseManager(ExpenseStore store) {
        this.store = store;
        reload();
    }

    /** Reads this user's rows from the database again (also picks up changes made in phpMyAdmin). */
    public synchronized void reload() {
        List<Expense> freshExpenses = store.loadExpenses();
        List<BudgetEntry> freshBudgets = store.loadBudgets();
        expenses.clear();
        expenses.addAll(freshExpenses);
        budgets.clear();
        budgets.addAll(freshBudgets);
    }

    // ---------- Validation (second line of defense after the screen's own checks) ----------
    private static void validateExpense(String title, String category, double amount, LocalDate date, String notes) {
        if (title == null || title.trim().isEmpty()) throw new IllegalArgumentException("The description cannot be empty.");
        if (title.length() > MAX_TEXT) throw new IllegalArgumentException("The description is too long (maximum " + MAX_TEXT + " characters).");
        if (!java.util.Arrays.asList(CATEGORIES).contains(category)) throw new IllegalArgumentException("Unknown category: " + category);
        validateChangeable(amount, date, notes);
    }

    // The fields that may still be changed after a record is saved
    private static void validateChangeable(double amount, LocalDate date, String notes) {
        validateAmount(amount);
        if (date == null) throw new IllegalArgumentException("The date is required.");
        if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("The date cannot be in the future.");
        if (notes == null) throw new IllegalArgumentException("Notes cannot be null (use an empty text).");
    }

    private static void validateAmount(double amount) {
        if (!Double.isFinite(amount) || amount <= 0 || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException(String.format("The amount must be greater than zero and not more than %,.2f.", MAX_AMOUNT));
        }
    }

    // ---------- Expenses ----------
    // The database is written first; the in-memory list only changes if that worked
    public synchronized void addExpense(String title, String category, double amount, LocalDate date, String notes) {
        validateExpense(title, category, amount, date, notes);
        int id = store.insertExpense(title, category, amount, date, notes);
        expenses.add(new Expense(id, title, category, amount, date, notes));
    }

    // Finds an existing expense by ID and changes ONLY its amount, date and notes.
    // The description and category of a saved record cannot be changed.
    public synchronized boolean updateExpense(int id, double amount, LocalDate date, String notes) {
        validateChangeable(amount, date, notes);
        for (Expense exp : expenses) {
            if (exp.getId() == id) {
                Expense changed = new Expense(id, exp.getTitle(), exp.getCategory(), amount, date, notes);
                if (!store.updateExpense(changed)) return false;
                exp.setAmount(amount);
                exp.setDate(date);
                exp.setNotes(notes);
                return true;
            }
        }
        return false;
    }

    // Removes an expense record matching the given ID
    public synchronized boolean deleteExpense(int id) {
        boolean deleted = store.deleteExpense(id);
        expenses.removeIf(exp -> exp.getId() == id);
        return deleted;
    }

    // Removes many expense records at once; returns how many were deleted
    public synchronized int deleteExpenses(List<Integer> ids) {
        int deleted = store.deleteExpenses(ids);
        java.util.Set<Integer> gone = new java.util.HashSet<>(ids);
        expenses.removeIf(exp -> gone.contains(exp.getId()));
        return deleted;
    }

    // Returns a defensive copy of the expenses list to protect internal state
    public synchronized List<Expense> getAllExpenses() {
        return new ArrayList<>(expenses);
    }

    // ---------- Budget ----------
    // Adds money to the budget allowance
    public synchronized void addBudget(double amount, String note) {
        validateBudget(amount, LocalDate.now(), note);
        BudgetEntry entry = new BudgetEntry(LocalDate.now(), note, amount);
        int id = store.insertBudget(entry);
        budgets.add(new BudgetEntry(id, entry.getDate(), note, amount));
    }

    // Changes the amount, date and note of a saved budget entry
    public synchronized boolean updateBudget(int id, double amount, LocalDate date, String note) {
        validateBudget(amount, date, note);
        for (BudgetEntry b : budgets) {
            if (b.getId() == id) {
                if (!store.updateBudget(new BudgetEntry(id, date, note, amount))) return false;
                b.setAmount(amount);
                b.setDate(date);
                b.setNote(note);
                return true;
            }
        }
        return false;
    }

    // Removes budget entries (one or many); returns how many were deleted
    public synchronized int deleteBudgets(List<Integer> ids) {
        int deleted = store.deleteBudgets(ids);
        java.util.Set<Integer> gone = new java.util.HashSet<>(ids);
        budgets.removeIf(b -> gone.contains(b.getId()));
        return deleted;
    }

    private static void validateBudget(double amount, LocalDate date, String note) {
        validateAmount(amount);
        if (date == null) throw new IllegalArgumentException("The date is required.");
        if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("The date cannot be in the future.");
        if (note == null || note.length() > MAX_TEXT) throw new IllegalArgumentException("The note is too long (maximum " + MAX_TEXT + " characters).");
    }

    public synchronized List<BudgetEntry> getBudgetEntries() {
        return new ArrayList<>(budgets);
    }

    // Total budget allowance = sum of every budget entry
    public synchronized double getTotalBudget() {
        double total = 0;
        for (BudgetEntry b : budgets) total += b.getAmount();
        return total;
    }

    // ---------- Calculations used by the dashboard and report ----------
    public synchronized double getTotalExpenses() {
        return sum(null, null);
    }

    public synchronized double getRemainingBudget() {
        return getTotalBudget() - getTotalExpenses();
    }

    public synchronized double getTotalOn(LocalDate day) {
        return sum(day, day);
    }

    // Both dates are included
    public synchronized double getTotalBetween(LocalDate from, LocalDate to) {
        return sum(from, to);
    }

    public synchronized double getTotalForYear(int year) {
        return sum(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    // Groups the current month's spending by category
    public synchronized Map<String, Double> getCategoryTotals() {
        YearMonth currentMonth = YearMonth.now();
        Map<String, Double> totals = new LinkedHashMap<>();
        for (Expense exp : expenses) {
            if (YearMonth.from(exp.getDate()).equals(currentMonth)) {
                totals.merge(exp.getCategory(), exp.getAmount(), Double::sum);
            }
        }
        return totals;
    }

    // from / to are inclusive; null means "no limit"
    private double sum(LocalDate from, LocalDate to) {
        double total = 0;
        for (Expense exp : expenses) {
            boolean afterStart = from == null || !exp.getDate().isBefore(from);
            boolean beforeEnd = to == null || !exp.getDate().isAfter(to);
            if (afterStart && beforeEnd) total += exp.getAmount();
        }
        return total;
    }

    // Starter records for the demo account
    public synchronized void addSampleData() {
        LocalDate today = LocalDate.now();
        addBudget(10000.0, "Starting budget");
        addExpense("Groceries & Snacks", "Food & Dining", 1250.0, today, "Supermarket run");
        addExpense("Bus & Train Fare", "Transportation", 350.0, today.minusDays(1), "Commute pass");
        addExpense("Internet & Fiber Bill", "Utilities", 1500.0, today.minusDays(3), "Monthly broadband");
    }
}
