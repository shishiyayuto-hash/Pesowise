package model;

import java.time.LocalDate;

/**
 * OOP Concept: Encapsulation
 * Represents a single financial expense record.
 * All properties are private and only accessible via public getters and setters.
 */
public class Expense {
    // Unique identifier for each expense record
    private int id;
    
    // Core expense attributes
    private String title;
    private String category;
    private double amount;
    private LocalDate date;
    private String notes;

    // Constructor to initialize an Expense object with all required fields
    public Expense(int id, String title, String category, double amount, LocalDate date, String notes) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.date = date;
        this.notes = notes;
    }

    // Getters and Setters: Controlled access to encapsulated properties
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
