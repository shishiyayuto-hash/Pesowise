import db.DatabaseManager;
import db.JdbcAccountStore;
import db.JdbcExpenseStore;
import model.AccountManager;
import ui.LoginFrame;
import ui.Theme;

import javax.swing.*;

/**
 * OOP Concept: Application Entry Point
 * Main sets up the look of the app, connects to the MySQL database (XAMPP), and opens the
 * login window on the Event Dispatch Thread (EDT) for thread safety.
 */
public class Main {
    public static void main(String[] args) {
        // Anything that goes wrong later (database or invalid input) is shown in a message box instead of disappearing
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            String message = error instanceof model.StorageException
                    ? "Something went wrong with the database:\n\n" + error.getMessage()
                    : error instanceof IllegalArgumentException
                    ? "Invalid input:\n\n" + error.getMessage()
                    : "Unexpected problem:\n\n" + error;
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    message, Theme.APP_NAME, JOptionPane.ERROR_MESSAGE));
        });

        // One font and one color palette for the whole app
        Theme.install();

        AccountManager accounts;
        try {
            DatabaseManager database = DatabaseManager.fromConfig();
            database.initialize();            // creates the database and tables on the first run
            accounts = new AccountManager(new JdbcAccountStore(database),
                    account -> new JdbcExpenseStore(database, account.getId()));
        } catch (RuntimeException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null,
                    e.getMessage() + "\n\nChecklist:\n"
                            + "1. Open the XAMPP Control Panel and click Start next to MySQL.\n"
                            + "2. Check the host, user and password in db.properties.\n"
                            + "3. Make sure the MySQL driver jar (mysql-connector-j) is inside the lib folder.",
                    Theme.APP_NAME + " - Cannot connect to the database", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        // Safely launch the login window on the Swing Event Dispatch Thread
        final AccountManager ready = accounts;
        SwingUtilities.invokeLater(() -> new LoginFrame(ready).setVisible(true));
    }
}
