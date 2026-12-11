package model;

/** Storage for user accounts (implemented with the users table in the database). */
public interface AccountStore {
    /** Returns the account with this (lower-case) username, or null if there is none. */
    Account find(String username);

    /** Saves a new account and sets its ID. Returns false if the username is already taken. */
    boolean insert(Account account);

    /** Saves changed name, email and password of an existing account. */
    void update(Account account);

    /** Deletes the account. The database also removes all of its expenses and budget entries. */
    void delete(Account account);
}
