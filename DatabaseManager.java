package db;

import model.StorageException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Opens connections to the MySQL / MariaDB server that comes with XAMPP and creates the
 * database and tables the first time the app runs.
 * Settings are read from db.properties (see that file); the defaults match a fresh XAMPP install.
 */
public final class DatabaseManager {
    private final String host;
    private final int port;
    private final String database;
    private final String user;
    private final String password;
    private final String scheme;      // "mysql" or "mariadb", depending on which driver jar is present

    private DatabaseManager(Properties p) {
        this.host = p.getProperty("db.host", "localhost").trim();
        try {
            this.port = Integer.parseInt(p.getProperty("db.port", "3306").trim());
        } catch (NumberFormatException e) {
            throw new StorageException("db.port in db.properties must be a number (for example 3306).", e);
        }
        this.database = p.getProperty("db.name", "pesowise").trim();
        this.user = p.getProperty("db.user", "root").trim();
        this.password = p.getProperty("db.password", "");
        if (!database.matches("[A-Za-z0-9_]+")) {
            throw new StorageException("db.name in db.properties may only contain letters, numbers and underscores.", null);
        }
        this.scheme = detectScheme();
    }

    /** Reads db.properties from the folder you start the app in, or from the folder of the jar. */
    public static DatabaseManager fromConfig() {
        Properties p = new Properties();
        File file = findConfig();
        if (file != null) {
            try (InputStream in = new FileInputStream(file)) {
                p.load(in);
            } catch (IOException e) {
                throw new StorageException("Could not read " + file.getPath(), e);
            }
        }
        return new DatabaseManager(p);
    }

    private static File findConfig() {
        File inWorkingDir = new File("db.properties");
        if (inWorkingDir.isFile()) return inWorkingDir;
        try {
            File jar = new File(DatabaseManager.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File dir = jar.isDirectory() ? jar : jar.getParentFile();
            for (int i = 0; i < 2 && dir != null; i++, dir = dir.getParentFile()) {   // jar folder, then its parent (bin/)
                File f = new File(dir, "db.properties");
                if (f.isFile()) return f;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static String detectScheme() {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); return "mysql"; } catch (ClassNotFoundException ignored) {}
        try { Class.forName("org.mariadb.jdbc.Driver"); return "mariadb"; } catch (ClassNotFoundException ignored) {}
        throw new StorageException("No MySQL/MariaDB JDBC driver was found. Put mysql-connector-j-x.x.x.jar "
                + "in the lib folder (see README).", null);
    }

    /** Turns a raw SQL error into a message a student (or the instructor) can understand. */
    public static String explain(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        String text = String.valueOf(e.getMessage());
        int code = e.getErrorCode();
        if (state.startsWith("08") || text.contains("Communications link failure") || text.contains("Connection refused")
                || text.contains("Could not connect to address")) {
            return "Cannot reach the MySQL server. Open the XAMPP Control Panel and click Start next to MySQL.";
        }
        if (code == 1045) return "MySQL refused the user name or password. Check db.user and db.password in db.properties.";
        if (code == 1049) return "The database does not exist yet.";
        if (code == 1142 || code == 1044) return "This MySQL user is not allowed to do that. Use a user with enough rights (root in XAMPP).";
        if (state.startsWith("22")) return "A value is too long or not valid for the database column.";
        if (state.startsWith("23")) return "The database rejected the data because it breaks a rule (a required value, a unique value or a limit).";
        return "Database error: " + text;
    }

    private String url(String databaseName) {
        String base = "jdbc:" + scheme + "://" + host + ":" + port + "/" + databaseName;
        // Connector/J needs these for a plain local XAMPP server; the MariaDB driver needs none
        return scheme.equals("mysql") ? base + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" : base;
    }

    /** A new connection to the PesoWise database. Always close it (try-with-resources). */
    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url(database), user, password);
    }

    /** Creates the database and the three tables if they do not exist yet. Safe to run every start. */
    public void initialize() {
        try (Connection c = DriverManager.getConnection(url(""), user, password);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database
                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException e) {
            throw new StorageException("Could not connect to MySQL at " + host + ":" + port
                    + " as '" + user + "'.\n" + explain(e), e);
        }
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS users ("
                    + " user_id INT AUTO_INCREMENT PRIMARY KEY,"
                    + " username VARCHAR(50) NOT NULL UNIQUE,"
                    + " full_name VARCHAR(100) NOT NULL,"
                    + " email VARCHAR(150) NOT NULL,"
                    + " password_hash CHAR(64) NOT NULL,"
                    + " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS expenses ("
                    + " expense_id INT AUTO_INCREMENT PRIMARY KEY,"
                    + " user_id INT NOT NULL,"
                    + " title VARCHAR(255) NOT NULL,"
                    + " category VARCHAR(50) NOT NULL,"
                    + " amount DECIMAL(12,2) NOT NULL,"
                    + " expense_date DATE NOT NULL,"
                    + " notes TEXT,"
                    + " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + " INDEX idx_expenses_user_date (user_id, expense_date),"
                    + " CONSTRAINT chk_expense_amount CHECK (amount > 0),"
                    + " CONSTRAINT fk_expenses_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS budget_entries ("
                    + " budget_id INT AUTO_INCREMENT PRIMARY KEY,"
                    + " user_id INT NOT NULL,"
                    + " entry_date DATE NOT NULL,"
                    + " note VARCHAR(255) NOT NULL DEFAULT '',"
                    + " amount DECIMAL(12,2) NOT NULL,"
                    + " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + " INDEX idx_budget_user (user_id),"
                    + " CONSTRAINT chk_budget_amount CHECK (amount > 0),"
                    + " CONSTRAINT fk_budget_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        } catch (SQLException e) {
            throw new StorageException("Could not create the PesoWise tables.\n" + explain(e), e);
        }
    }
}
