# PesoWise - Database System Project Guide

Use this for the title page, the demonstration and the screenshot pages.

**Project Title:** PesoWise - Personal Expense Tracker
**Programming Language Used:** Java (Swing for the screens, JDBC for the database)
**Database Management System:** MySQL / MariaDB (XAMPP), viewed with phpMyAdmin

---

## 1. Database design

Database name: `pesowise`

```
users (1) ───────< expenses (many)
  user_id  PK         expense_id  PK
  username  UNIQUE    user_id  FK -> users.user_id
  full_name           title
  email               category
  password_hash       amount  DECIMAL(12,2)  > 0
  created_at          expense_date  DATE
                      notes
users (1) ───────< budget_entries (many)
                      budget_id  PK
                      user_id  FK -> users.user_id
                      entry_date  DATE
                      note
                      amount  DECIMAL(12,2)  > 0
```

One user has many expenses and many budget entries. A foreign key links each row to its owner, and `ON DELETE CASCADE` removes a user's rows when the user is deleted.

| Table | Purpose | Important rules |
|---|---|---|
| `users` | Accounts | `username` is UNIQUE, password is stored as a SHA-256 hash (never plain text) |
| `expenses` | Every recorded expense | `amount` must be > 0 (CHECK), `user_id` must exist (foreign key) |
| `budget_entries` | Money added to the budget allowance | `amount` must be > 0 (CHECK), `user_id` must exist (foreign key) |

The tables are created automatically on the first run (`DatabaseManager.initialize()`). The same SQL is in `database/schema.sql`.

---

## 2. Rubric checklist: where each criterion is met

| Criterion | How the project meets it | Where in the code | What to show |
|---|---|---|---|
| **1. CREATE** (15) | Add Expense saves a row in `expenses`. Add Budget saves a row in `budget_entries`. Create Account saves a row in `users`. | `JdbcExpenseStore.insertExpense()`, `insertBudget()`, `JdbcAccountStore.insert()` | Add an expense, then refresh `expenses` in phpMyAdmin and show the new row. |
| **2. READ** (15) | Expense Records, Expense Report, Dashboard totals and Budget history are read from the database. Search, category filter and sorting (any column, ascending or descending) work on the loaded rows. | `JdbcExpenseStore.loadExpenses()`, `loadBudgets()`, `JdbcAccountStore.find()` | Open Expense Records. Edit a value in phpMyAdmin and show that it appears in the app after switching pages. |
| **3. UPDATE** (15) | Update Record changes the amount, date and notes of an expense (the description and category are locked and the database never updates them). My Account changes name, email and password. Update Budget changes the amount, date and note of a budget entry. | `JdbcExpenseStore.updateExpense()`, `updateBudget()`, `JdbcAccountStore.update()` | Select a record, click Update Record, change it, then show the changed row in phpMyAdmin. |
| **4. DELETE** (10) | My Account > Delete My Account removes the user and, through `ON DELETE CASCADE`, all of that user's expenses and budget entries. Delete Selected removes one or many expenses, or one or many budget entries, at once (Ctrl / Shift + click, or Select All) after a confirmation that lists them. | `JdbcExpenseStore.deleteExpense()`, `deleteExpenses()`, `deleteBudgets()`, `JdbcAccountStore.delete()` | Select several records, delete them, and show they are gone from the table in phpMyAdmin. |
| **5. Database connectivity** (10) | The app connects to MySQL with JDBC (Connector/J) using the settings in `db.properties`. It creates the database and tables if they are missing. Every value is sent with a `PreparedStatement`, and money is stored as `DECIMAL(12,2)` so the stored value equals what was typed. | `DatabaseManager.connect()`, `initialize()` | Show `db.properties`, the `pesowise` database in phpMyAdmin and the same numbers in the app and in the table. |
| **6. User interface** (10) | Organized screens: dashboard, add expense, budget, records, report, account. | `ui/` package | Walk through the menu. |
| **7. Data validation and error handling** (10) | Three layers: (1) the Add Expense, Login and Create Account forms block wrong characters while typing, show a red note under a field when it is left blank or wrong (Tab or click away), and mark every wrong field at once when you press the button; (2) `ExpenseManager` and `AccountManager` check the same rules again; (3) the database enforces NOT NULL, UNIQUE, CHECK (amount > 0), foreign keys, DECIMAL and DATE types. Database errors become clear messages. | `MainFrame.handle...()`, `InputRules`, `FieldHint`, `CreateAccountPanel`, `LoginFrame`, `ExpenseManager.validateExpense()`, `AccountManager.register()`, `DatabaseManager.explain()`, `Main` (error popup) | See the demonstration list below. |
| **9. Presentation and demonstration** (15) | See sections 3 to 5 of this guide. | - | - |

---

## 3. Demonstration order (about 5 minutes)

1. Show XAMPP Control Panel with MySQL running, then phpMyAdmin with the `pesowise` database and its 3 tables.
2. Log in as `admin / admin123` (this is a row in `users`).
3. **Create:** Add Expense, then show the new row in `expenses`.
4. **Read:** Expense Records, search and filter, then Sort by Amount and switch Ascending / Descending. Dashboard and Expense Report show totals.
5. **Update:** change a record, then show the changed row.
6. **Delete:** select several records (Ctrl / Shift + click), click Delete Selected, then show they are gone.
7. **Validation:** on the Login screen press Login with empty fields, then use a wrong password ("Wrong username or password."). In Create Account press Create Account with empty fields, use a short password, mismatched passwords or an existing username. On Add Expense try each of these and show the red message: press Add with empty fields or press Tab out of a blank field (red "shouldn't be blank" note), type letters or `-` in Amount (they are blocked), a 3rd decimal, a date like `2026-02-30`, a future date, wrong password, creating a username that already exists, a password shorter than 6 characters.
8. **Error handling:** stop MySQL in XAMPP, then use the app. It shows "Cannot reach the MySQL server...". Start MySQL again.
9. **Show password:** click the eye in the password box on Login to see what you typed.
10. **Delete account:** create a test account with an expense, then My Account > Delete My Account. In phpMyAdmin show that the user row and its expense rows are gone (cascade).
11. Create a second account and show that it sees none of the first account's expenses (`user_id` separates them).

SQL to run in the phpMyAdmin **SQL** tab while presenting:

```sql
SELECT user_id, username, full_name, email FROM users;

SELECT * FROM expenses ORDER BY expense_date DESC;

SELECT category, SUM(amount) AS total
FROM expenses WHERE user_id = 1 GROUP BY category;

SELECT u.username, e.title, e.amount, e.expense_date
FROM expenses e JOIN users u ON u.user_id = e.user_id;
```

---

## 4. Questions you may be asked

**Why MySQL?** It is free, comes with XAMPP, and stores data in tables with keys and rules, so the data stays correct and survives closing the app.

**How does Java talk to MySQL?** Through JDBC. The driver jar (Connector/J) in `lib` sends SQL to the server. `DatabaseManager` opens the connection.

**What is a PreparedStatement and why use it?** A SQL command with `?` placeholders. The values are sent separately, so typed text can never change the command (this prevents SQL injection).

**How are passwords protected?** Only a SHA-256 hash is stored in `users.password_hash`, never the real password.

**How do accounts stay separate?** Every expense and budget row has a `user_id`, and every query filters by it.

**What is the primary key / foreign key here?** Each table has its own named primary key: `user_id` in `users`, `expense_id` in `expenses`, `budget_id` in `budget_entries`. `user_id` in `expenses` and `budget_entries` is a foreign key to `users.user_id`.

**Why DECIMAL for money?** It stores exact centavos. Types like float can give results such as 0.30000000000000004.

**Where is the database code, and why is it separate from the screens?** In the `db` package. The screens only call `ExpenseManager`, which uses the `ExpenseStore` interface. That keeps the screens free of SQL.

**What happens if the database is off?** `StorageException` carries a readable message and the app shows it in a popup instead of crashing.

---

## 5. Screenshot pages (one screenshot per page, with a short explanation)

Suggested set and sample explanations:

1. **phpMyAdmin, database structure:** "The `pesowise` database has three tables: users, expenses and budget_entries."
2. **phpMyAdmin, `expenses` structure tab:** "Each column has a data type. `amount` is DECIMAL, `user_id` is a foreign key."
3. **Login screen:** "Users log in with an account stored in the `users` table."
4. **Add Expense (filled in) and the new row in phpMyAdmin:** "CREATE: the new expense is saved in the database."
5. **Expense Records:** "READ: saved expenses are retrieved from the database. Search and category filter are available."
6. **Update Record dialog and the changed row in phpMyAdmin:** "UPDATE: the selected record is edited and saved."
7. **Several records selected, the delete confirmation, and the table after deleting:** "DELETE: one or many selected records are removed from the database in one step."
8. **Budget page and Dashboard:** "Budget entries are saved in `budget_entries`; the dashboard totals are computed from the stored rows."
9. **Add Expense with red messages under the fields (press Add with empty fields):** "Invalid input is blocked or flagged in red under the field, and nothing is saved until it is fixed."
10. **Database-off message:** "If MySQL is not running the user gets an understandable error."
