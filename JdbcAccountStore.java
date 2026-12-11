package db;

import model.Account;
import model.AccountStore;
import model.StorageException;

import java.sql.*;

/** Saves accounts in the users table. */
public class JdbcAccountStore implements AccountStore {
    private final DatabaseManager db;

    public JdbcAccountStore(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public Account find(String username) {
        String sql = "SELECT user_id, full_name, username, email, password_hash FROM users WHERE username = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Account a = Account.fromStored(rs.getString("full_name"), rs.getString("username"),
                        rs.getString("email"), rs.getString("password_hash"));
                a.setId(rs.getInt("user_id"));
                return a;
            }
        } catch (SQLException e) {
            throw new StorageException("Could not read the account.\n" + DatabaseManager.explain(e), e);
        }
    }

    @Override
    public boolean insert(Account account) {
        String sql = "INSERT INTO users (username, full_name, email, password_hash) VALUES (?, ?, ?, ?)";
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, account.getUsername());
            ps.setString(2, account.getFullName());
            ps.setString(3, account.getEmail());
            ps.setString(4, account.getPasswordHash());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) account.setId(keys.getInt(1));
            }
            return true;
        } catch (SQLException e) {
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) return false;   // duplicate username
            throw new StorageException("Could not create the account.\n" + DatabaseManager.explain(e), e);
        }
    }

    @Override
    public void delete(Account account) {
        // expenses and budget_entries have ON DELETE CASCADE, so the user's rows go with the account
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, account.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not delete the account.\n" + DatabaseManager.explain(e), e);
        }
    }

    @Override
    public void update(Account account) {
        String sql = "UPDATE users SET full_name = ?, email = ?, password_hash = ? WHERE user_id = ?";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, account.getFullName());
            ps.setString(2, account.getEmail());
            ps.setString(3, account.getPasswordHash());
            ps.setInt(4, account.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not save the account.\n" + DatabaseManager.explain(e), e);
        }
    }
}
