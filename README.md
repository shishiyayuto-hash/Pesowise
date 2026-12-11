# PesoWise - Personal Expense Tracker

A desktop financial management system made using Java Swing, Object-Oriented Programming (OOP) and a MySQL database (XAMPP). It allows users to record daily expenses, group transactions by category, manage a budget allowance, and check their spending through a graphical interface. Users log in with their own account, and every account has its own expenses and budget.

---

## Direct File Links and OOP Concepts

1. Encapsulation

src/model/Expense.java
- All data (id, title, category, amount, date, notes) are set to private.
- Public getters and setters allow safe access and changes to the data.

2. Abstraction
   
src/model/ExpenseManager.java
- Handles expense calculations and record updates separately from the GUI, and saves them through the ExpenseStore interface (the MySQL database).
- Returns copied lists to protect the original stored data.

3. Inheritance

src/ui/MainFrame.java
- MainFrame extends JFrame to use its built-in window functions and features.

4. Polymorphism

src/ui/MainFrame.java
- Overrides DefaultTableCellRenderer to change text alignment, table appearance, and row colors.

5. Application Entry Point

src/Main.java
- Sets font smoothing settings and safely starts MainFrame using the Swing Event Dispatch Thread (EDT).

---

## Project Structure

```
PesoWise/
├── src/
│   ├── Main.java                  # Sets the design, connects to the database, opens the login window
│   ├── model/
│   │   ├── Expense.java           # Stores information about one expense
│   │   ├── BudgetEntry.java       # One amount added to the budget allowance
│   │   ├── ExpenseManager.java    # Expense, budget and report calculations
│   │   ├── ExpenseStore.java      # Interface: what must be saved for one account
│   │   ├── Account.java           # One user account (password is stored as a hash)
│   │   ├── AccountManager.java    # Login, create account, and each account's own data
│   │   ├── AccountStore.java      # Interface: what must be saved for accounts
│   │   └── StorageException.java  # Error thrown when the database fails
│   ├── db/
│   │   ├── DatabaseManager.java   # Reads db.properties, connects to MySQL, creates the tables
│   │   ├── JdbcAccountStore.java  # Saves accounts in the users table
│   │   └── JdbcExpenseStore.java  # Saves expenses and budget in their tables
│   └── ui/
│       ├── LoginFrame.java        # Login page
│       ├── CreateAccountPanel.java # Create Account form
│       ├── PasswordInput.java     # Password box with the eye button
│       ├── FieldHint.java         # Red note under a field
│       ├── InputRules.java        # Blocks wrong characters, warns on blank fields
│       ├── MainFrame.java         # Main window: menu, side navigation and all pages
│       ├── Theme.java             # Design system: colors, fonts and shared components
│       └── AppIcons.java          # Logo and icons drawn in code
├── database/
│   └── schema.sql                 # The same tables, for phpMyAdmin (optional)
├── DATABASE_GUIDE.md              # Rubric checklist, demo order, questions and screenshot list
├── lib/                           # Put the MySQL JDBC driver jar here
├── bin/                           # Contains compiled Java files (.class)
├── db.properties                  # Database host, user, password
├── PesoWise.jar                   # Application file
├── run.bat / run.sh               # Start the app with the driver from lib/
└── README.md                      # Project guide and file explanations
```

---

## File Breakdown and Architecture

### 1. src/model/Expense.java

Role: Model Entity  
OOP Principle: Encapsulation

- Represents one expense record.
- Contains private data:
  - id (int): Unique ID for each record.
  - title (String): Expense name or description.
  - category (String): Expense group (Food & Dining, Transportation, Utilities, etc.).
  - amount (double): Cost in Philippine Pesos (PHP).
  - date (LocalDate): Date of the transaction.
  - notes (String): Optional comments or details.
- Uses public getters and setters to safely access and change data.

---

### 2. src/model/ExpenseManager.java

Role: Controller / Business Logic  
OOP Principle: Abstraction and Separation of Concerns

- Handles expense rules, calculations and record updates.
- Never writes SQL. Every change goes to an ExpenseStore, so the storage can change without touching the logic or the GUI.
- Keeps a copy of the account's rows in memory and writes to the database first; the copy only changes if the database accepted the change.
- Main functions:
  - addExpense(...): Saves a new expense in the database (the database gives it its ID).
  - updateExpense(...): Finds a record using its ID and saves the change.
  - deleteExpense(...): Removes an expense using its ID.
  - getTotalExpenses(): Calculates the total amount spent.
  - getTotalOn(), getTotalBetween(), getTotalForYear(): Calculate today, yesterday, last 7 days and current year totals for the dashboard.
  - addBudget(), getTotalBudget(): Add money to the budget and total the Budget Allowance.
  - getCategoryTotals(): Groups the current month's spending by category.
  - getRemainingBudget(): Calculates how much money is left from the budget.
  - reload(): Reads the account's rows from the database again (called every time you open a page).

The saved data remains available even after closing and reopening the application, and you can see it in phpMyAdmin.

---

### 3. src/ui/MainFrame.java

Role: Presentation Layer (GUI)  
OOP Principles: Inheritance, Polymorphism

- Inheritance: Extends javax.swing.JFrame to create the application window.
- Polymorphism: Overrides DefaultTableCellRenderer to change text appearance, align money values to the right, and apply different row colors.

The window has a menu bar (Menu and Account), side buttons with icons, and six pages:

1. Dashboard
   - Today's Expenses, Yesterday, Last 7 Days, Total Expenses, Current Year, Total Budget Allowance
   - Remaining budget, budget progress bar, and spending by category for the month

2. Add Expense
   - Allows users to enter expense details.
   - Checks that the amount is a positive number and the date is valid and not in the future.

3. Budget
   - Add money to the budget allowance with an optional note.
   - Shows every budget entry and the total allowance.

4. Expense Records
   - Displays saved expenses in a table, with search and category filter.
   - Update Record (pop-up dialog) and Delete Record (asks for confirmation).

5. Expense Report
   - A table of expenses (newest first) that can be filtered by category and by date range, with a total.

6. My Account (Account Details)
   - Shows the username, and lets the user change the full name, email and password.

---

### 4. src/Main.java

Role: Entry Point
- Starts the Java application and sets font smoothing for clearer text.
- Sets the cross-platform look and feel and the shared fonts and colors.
- Uses SwingUtilities.invokeLater() to safely open the LoginFrame on the Swing Event Dispatch Thread (EDT).

### 5. Account system (src/model/Account.java, AccountManager.java, src/ui/LoginFrame.java)

- Account (Encapsulation): private name, username, email and password hash. The password is never stored as plain text.
- AccountManager: logs users in, creates accounts with validation, and gives each account its own ExpenseManager. Accounts live in the `users` table.
- LoginFrame: the login page. A demo account is created on the first run: username admin, password admin123.

### 6. Database (src/db/ and src/model/*Store.java)

- ExpenseStore and AccountStore (Abstraction): interfaces that say WHAT is saved, not HOW.
- JdbcExpenseStore and JdbcAccountStore (Polymorphism): the MySQL versions of those interfaces. They use PreparedStatement, so user input can never change the SQL.
- DatabaseManager: reads db.properties, opens connections, and creates the database and tables when they do not exist.
- Every query is filtered by `user_id`, so each account only sees its own expenses and budget.

Tables: `users` (key user_id), `expenses` (key expense_id), `budget_entries` (key budget_id) (see database/schema.sql). If you used an older version of PesoWise, drop the old `pesowise` database once so the tables are recreated with these key names. Deleting a user also deletes their rows.
Rules enforced by the database: required values (NOT NULL), unique usernames, amounts greater than zero (CHECK), valid owners (foreign keys), exact money (DECIMAL) and real dates (DATE).
Database errors are turned into clear messages by DatabaseManager.explain().

For the project presentation see DATABASE_GUIDE.md.

Expense Records can be sorted by any column, ascending or descending (Sort by + the Ascending / Descending button, or click a column header). Password boxes have an eye button to show or hide the password. My Account has Delete My Account: it asks for your password, then deletes the account and, by cascade, all its expenses and budget entries.

The Budget page can update an entry (amount, date, note) and delete one or many entries (Ctrl / Shift + click, or Select All). Login and Create Account show red notes under blank or wrong fields, like Add Expense.

Update Record can only change the amount, date and notes; the description and category are locked.

Add Expense shows a red message under a field when its input is wrong or left blank (wrong characters are blocked while typing). Expense Records allows selecting several rows (Ctrl / Shift + click, or Select All) and deleting them together with Delete Selected.

### 7. Design (src/ui/Theme.java, AppIcons.java)

PesoWise uses the same design system as the Expense Tracker:
- Light slate canvas, flat white cards with a 1px border, no gradients, bevels or shadows.
- Dark navy primary buttons, grey secondary buttons, red only for delete.
- Small uppercase grey labels above big numbers on the dashboard cards.
- One clean font everywhere (Inter if installed, otherwise Segoe UI, otherwise the default sans-serif).
- Theme holds the colors, fonts and shared pieces (top bar, card, buttons, text fields), so every window looks the same. Change the app name in one place: Theme.APP_NAME.
- AppIcons draws the logo and all small icons in code, so no image files are needed.

---

## Database Setup (XAMPP)

1. Install XAMPP, open the XAMPP Control Panel and click Start next to MySQL (Apache is not needed).
2. Download the MySQL JDBC driver (Connector/J, "Platform Independent" ZIP) from https://dev.mysql.com/downloads/connector/j/ and copy the file mysql-connector-j-x.x.x.jar into the lib folder.
3. Open db.properties. A fresh XAMPP works with the defaults (user root, empty password). Change them only if you changed them in XAMPP.
4. Run the app. On the first start it creates the database `pesowise` and its tables by itself. You can look at the data in phpMyAdmin (http://localhost/phpmyadmin).

If you would rather create the tables yourself, import database/schema.sql in phpMyAdmin (Import tab).

If the app says it cannot connect: check that MySQL shows "Running" in the XAMPP Control Panel, that the user and password in db.properties are right, and that the driver jar is inside lib.

## How to Run the Application

Requires Java 17 or newer and MySQL running in XAMPP.

Log in with the demo account (admin / admin123) or press Create Account.

Option 1: Run script
Double-click run.bat (Windows) or run ./run.sh (Mac/Linux). They start PesoWise.jar together with the driver in lib.

Option 2: Terminal
java -cp "PesoWise.jar;lib/*" Main      (on Mac/Linux use a colon: PesoWise.jar:lib/*)

Option 3: Visual Studio Code
1. Open the project folder in VS Code (the Java extensions load every jar in lib automatically).
2. Open src/Main.java.
3. Click the Run button.

Note: double-clicking PesoWise.jar alone will not work, because Java then cannot see the driver in lib. Use run.bat.

## Definitions Of Terms
- OOP (Object-Oriented Programming) - A way of programming that organizes code into objects and classes.
- Java Swing - A Java tool used to create desktop applications with buttons, tables, forms, and windows.
- GUI (Graphical User Interface) - The visual part of a program that users interact with.
- Encapsulation - Keeping data private and controlling how it can be accessed or changed.
- Abstraction - Hiding complicated processes and showing only the necessary functions.
- Inheritance - Allowing one class to use the properties and functions of another class.
- Polymorphism - Allowing a method or class to have different behaviors through overriding.
- Separation of Concerns - Dividing a program into different parts, with each part handling a specific task.
- Model Entity - A class that represents and stores information about something, such as an expense.
- Controller - A part of the program that handles operations and processes data.
- Business Logic - The rules and calculations that make the system work.
- MySQL - A database system that stores data in tables. XAMPP includes it (as MariaDB, which works the same way).
- XAMPP - A free package that runs a MySQL database and a web server on your own computer.
- SQL (Structured Query Language) - The language used to read and change data in a database.
- JDBC (Java Database Connectivity) - The Java way to talk to a database. It needs a driver jar (Connector/J for MySQL).
- PreparedStatement - A SQL command with placeholders (?) for the values, which keeps user input from changing the command.
- Primary Key / Foreign Key - A primary key is the unique ID of a row. A foreign key (user_id) points to a row in another table.
- Interface - A list of methods a class promises to have. ExpenseStore is an interface that JdbcExpenseStore follows.
- phpMyAdmin - A web page that comes with XAMPP for looking at and editing the database.
- Getter - A method used to get or read a private value.
- Setter - A method used to change a private value.
- JFrame - A Java Swing class used to create an application window.
- DefaultTableCellRenderer - A Java class used to change the appearance of table cells.
- Override - Replacing an inherited method with a customized version.
- Java Streams - A Java feature used to process and calculate data, such as getting the total expenses.
- LocalDate - A Java class used to store dates without time.
- Data Persistence - Keeping saved data (here, in the database) even after closing the application.
- JAR (Java Archive) - A file that packages Java program files so they can be run or shared.
- Bytecode (.class) - The compiled form of Java source code that the Java Virtual Machine can run.
- JVM (Java Virtual Machine) - The software that runs Java programs.
- EDT (Event Dispatch Thread) - The thread responsible for running Swing GUI tasks.
- SwingUtilities.invokeLater() - A method used to safely start GUI tasks on the EDT.
- Look and Feel - Controls how the application's buttons, windows, and other components look.
- Font Anti-Aliasing - A setting that makes text look smoother and less pixelated.
- Modal Dialog - A pop-up window that requires the user to respond before returning to the main window.
- KPI (Key Performance Indicator) - An important number used to monitor performance. In this system, it includes the allocated budget, total expenses, and remaining balance.
