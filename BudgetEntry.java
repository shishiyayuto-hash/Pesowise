package model;

import java.time.LocalDate;

/** One amount the user added to the budget allowance (one row of the budget_entries table). */
public class BudgetEntry {
    private final int id;            // budget_id in the database (0 = not saved yet)
    private LocalDate date;
    private String note;
    private double amount;

    public BudgetEntry(int id, LocalDate date, String note, double amount) {
        this.id = id;
        this.date = date;
        this.note = note;
        this.amount = amount;
    }

    /** A new entry that is not saved yet. */
    public BudgetEntry(LocalDate date, String note, double amount) {
        this(0, date, note, amount);
    }

    public int getId() { return id; }
    public LocalDate getDate() { return date; }
    public String getNote() { return note; }
    public double getAmount() { return amount; }
    public void setDate(LocalDate date) { this.date = date; }
    public void setNote(String note) { this.note = note; }
    public void setAmount(double amount) { this.amount = amount; }
}
