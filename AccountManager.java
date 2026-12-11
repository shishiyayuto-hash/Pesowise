package model;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Handles login and sign-up, and gives each account its own ExpenseManager.
 * It only talks to the AccountStore / ExpenseStore interfaces, never to SQL directly.
 */
public class AccountManager {
    private final AccountStore store;
    private final Function<Account, ExpenseStore> expenseStores;   // makes the expense storage for one account
    private final Map<String, ExpenseManager> data = new HashMap<>();

    public AccountManager(AccountStore store, Function<Account, ExpenseStore> expenseStores) {
        this.store = store;
        this.expenseStores = expenseStores;
        if (store.find("admin") == null) {
            // Demo account so you can log in right away
            Account demo = new Account("Demo User", "admin", "demo@example.com", "admin123");
            if (store.insert(demo)) getExpenseManager(demo).addSampleData();   // demo data only for the demo account
        }
    }

    /** Returns the account if the login is correct, otherwise null. */
    public Account login(String username, String password) {
        Account a = store.find(username.trim().toLowerCase());
        return (a != null && a.checkPassword(password)) ? a : null;
    }

    /** Creates an account. Returns an error message, or null if it worked. */
    public String register(String fullName, String username, String email, String password) {
        username = username.trim().toLowerCase();
        if (fullName.trim().isEmpty()) return "Please enter your full name.";
        if (fullName.trim().length() > 100) return "Full name is too long (maximum 100 characters).";
        if (!username.matches("[a-z0-9_]{3,50}")) return "Username needs 3-50 letters, numbers or underscores.";
        if (!isValidEmail(email) || email.trim().length() > 150) return "Please enter a valid email address.";
        if (password.length() < 6) return "Password must be at least 6 characters.";
        boolean saved = store.insert(new Account(fullName.trim(), username, email.trim(), password));
        return saved ? null : "That username is already taken.";
    }

    public static boolean isValidEmail(String email) {
        return email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    /** Each account has its own expenses and budget (its own rows in the database). */
    public ExpenseManager getExpenseManager(Account account) {
        return data.computeIfAbsent(account.getUsername(),
                name -> new ExpenseManager(expenseStores.apply(account)));
    }

    /** Deletes the account (and all its data) after checking the password. Returns an error message, or null if it worked. */
    public String deleteAccount(Account account, String password) {
        if (!account.checkPassword(password)) return "Wrong password. Your account was not deleted.";
        store.delete(account);
        data.remove(account.getUsername());
        return null;
    }

    /** Call this after an account's details or password were changed. */
    public void saveAccount(Account account) {
        store.update(account);
    }
}
