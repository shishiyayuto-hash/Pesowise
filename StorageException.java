package model;

/** Thrown when the database (or any other storage) fails. Unchecked so the UI code stays simple. */
public class StorageException extends RuntimeException {
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
