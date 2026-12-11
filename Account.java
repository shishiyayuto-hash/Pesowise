package model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** A user account. The password is stored as a hash, never as plain text. */
public class Account {
    private int id;                       // primary key in the users table (0 = not saved yet)
    private String fullName;
    private final String username;
    private String email;
    private String passwordHash;

    public Account(String fullName, String username, String email, String password) {
        this.fullName = fullName;
        this.username = username;
        this.email = email;
        this.passwordHash = hash(password);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    // Used when loading an account from the database (the password is already hashed)
    public static Account fromStored(String fullName, String username, String email, String passwordHash) {
        Account a = new Account(fullName, username, email, "");
        a.passwordHash = passwordHash;
        return a;
    }

    public String getPasswordHash() { return passwordHash; }

    public boolean checkPassword(String password) { return passwordHash.equals(hash(password)); }
    public void setPassword(String password) { this.passwordHash = hash(password); }

    private static String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
