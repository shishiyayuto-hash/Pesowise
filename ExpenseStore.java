package model;

import java.time.LocalDate;
import java.util.List;

/**
 * OOP Concept: Abstraction
 * Describes WHAT must be stored for one account, not HOW. ExpenseManager only knows this interface,
 * so the storage can be a MySQL database (JdbcExpenseStore) or anything else without changing it.
 */
public interface ExpenseStore {
    List<Expense> loadExpenses();
    List<BudgetEntry> loadBudgets();

    /** Saves a new expense and returns the ID the database gave it. */
    int insertExpense(String title, String category, double amount, LocalDate date, String notes);

    /** Returns false when no expense with that ID exists. */
    boolean updateExpense(Expense expense);

    boolean deleteExpense(int id);

    /** Deletes several expenses at once. Returns how many rows were really deleted. */
    int deleteExpenses(java.util.List<Integer> ids);

    /** Saves a new budget entry and returns the ID the database gave it. */
    int insertBudget(BudgetEntry entry);

    /** Changes the date, note and amount of a budget entry. Returns false if it does not exist. */
    boolean updateBudget(BudgetEntry entry);

    /** Deletes budget entries. Returns how many rows were really deleted. */
    int deleteBudgets(java.util.List<Integer> ids);
}
