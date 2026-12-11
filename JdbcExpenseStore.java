package db;

import model.BudgetEntry;
import model.Expense;
import model.ExpenseStore;
import model.StorageException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves one account's expenses and budget entries in the expenses and budget_entries tables.
 * Every query is filtered by user_id, so accounts can never see each other's data.
 * Dates are sent and read as 'YYYY-MM-DD' text, which avoids time-zone shifts.
 */
public class JdbcExpenseStore implements ExpenseStore {
    private final DatabaseManager db;
    private final int userId;

    public JdbcExpenseStore(DatabaseManager db, int userId) {
        this.db = db;
        this.userId = userId;
    }

    private static BigDecimal money(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private static LocalDate date(String text) {
        return LocalDate.parse(text.substring(0, 10));
    }

    @Override
    public List<Expense> loadExpenses() {
        String sql = "SELECT expense_id, title, category, amount, expense_date, notes FROM expenses "
                + "WHERE user_id = ? ORDER BY expense_date, expense_id";
        List<Expense> list = new ArrayList<>();
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String notes = rs.getString("notes");
                    list.add(new Expense(rs.getInt("expense_id"), rs.getString("title"), rs.getString("category"),
                            rs.getBigDecimal("amount").doubleValue(), date(rs.getString("expense_date")),
                            notes == null ? "" : notes));
                }
            }
        } catch (SQLException e) {
            throw new StorageException("Could not load the expenses.\n" + DatabaseManager.explain(e), e);
        }
        return list;
    }

    @Override
    public List<BudgetEntry> loadBudgets() {
        String sql = "SELECT budget_id, entry_date, note, amount FROM budget_entries WHERE user_id = ? ORDER BY entry_date, budget_id";
        List<BudgetEntry> list = new ArrayList<>();
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new BudgetEntry(rs.getInt("budget_id"), date(rs.getString("entry_date")), rs.getString("note"),
                            rs.getBigDecimal("amount").doubleValue()));
                }
            }
        } catch (SQLException e) {
            throw new StorageException("Could not load the budget.\n" + DatabaseManager.explain(e), e);
        }
        return list;
    }

    @Override
    public int insertExpense(String title, String category, double amount, LocalDate date, String notes) {
        String sql = "INSERT INTO expenses (user_id, title, category, amount, expense_date, notes) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, title);
            ps.setString(3, category);
            ps.setBigDecimal(4, money(amount));
            ps.setString(5, date.toString());
            ps.setString(6, notes);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new StorageException("The database did not return an ID for the new expense.", null);
        } catch (SQLException e) {
            throw new StorageException("Could not save the expense.\n" + DatabaseManager.explain(e), e);
        }
    }

    // Only the amount, date and notes can be changed; the description and category are never updated
    @Override
    public boolean updateExpense(Expense e) {
        String sql = "UPDATE expenses SET amount = ?, expense_date = ?, notes = ? "
                + "WHERE expense_id = ? AND user_id = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, money(e.getAmount()));
            ps.setString(2, e.getDate().toString());
            ps.setString(3, e.getNotes());
            ps.setInt(4, e.getId());
            ps.setInt(5, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new StorageException("Could not update the expense.\n" + DatabaseManager.explain(ex), ex);
        }
    }

    @Override
    public boolean deleteExpense(int id) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM expenses WHERE expense_id = ? AND user_id = ?")) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new StorageException("Could not delete the expense.\n" + DatabaseManager.explain(e), e);
        }
    }

    @Override
    public int deleteExpenses(List<Integer> ids) {
        if (ids.isEmpty()) return 0;
        StringBuilder sql = new StringBuilder("DELETE FROM expenses WHERE user_id = ? AND expense_id IN (");
        for (int i = 0; i < ids.size(); i++) sql.append(i == 0 ? "?" : ",?");
        sql.append(")");
        // One statement: either all selected rows are deleted or none (InnoDB is atomic per statement)
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            ps.setInt(1, userId);
            for (int i = 0; i < ids.size(); i++) ps.setInt(i + 2, ids.get(i));
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not delete the expenses.\n" + DatabaseManager.explain(e), e);
        }
    }

    @Override
    public int insertBudget(BudgetEntry b) {
        String sql = "INSERT INTO budget_entries (user_id, entry_date, note, amount) VALUES (?, ?, ?, ?)";
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, b.getDate().toString());
            ps.setString(3, b.getNote());
            ps.setBigDecimal(4, money(b.getAmount()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            throw new StorageException("The database did not return an ID for the new budget entry.", null);
        } catch (SQLException e) {
            throw new StorageException("Could not save the budget entry.\n" + DatabaseManager.explain(e), e);
        }
    }

    @Override
    public boolean updateBudget(BudgetEntry b) {
        String sql = "UPDATE budget_entries SET entry_date = ?, note = ?, amount = ? WHERE budget_id = ? AND user_id = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, b.getDate().toString());
            ps.setString(2, b.getNote());
            ps.setBigDecimal(3, money(b.getAmount()));
            ps.setInt(4, b.getId());
            ps.setInt(5, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new StorageException("Could not update the budget entry.\n" + DatabaseManager.explain(e), e);
        }
    }

    @Override
    public int deleteBudgets(List<Integer> ids) {
        if (ids.isEmpty()) return 0;
        StringBuilder sql = new StringBuilder("DELETE FROM budget_entries WHERE user_id = ? AND budget_id IN (");
        for (int i = 0; i < ids.size(); i++) sql.append(i == 0 ? "?" : ",?");
        sql.append(")");
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            ps.setInt(1, userId);
            for (int i = 0; i < ids.size(); i++) ps.setInt(i + 2, ids.get(i));
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not delete the budget entries.\n" + DatabaseManager.explain(e), e);
        }
    }
}
