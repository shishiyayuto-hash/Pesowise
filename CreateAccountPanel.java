package ui;

import model.AccountManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The Create Account form. Wrong characters are blocked while typing, a blank or wrong field shows a
 * red note under it when you leave it (Tab / click away), and pressing Create Account marks every wrong
 * field at once. Nothing is saved until all fields are fine.
 */
public class CreateAccountPanel extends JPanel {
    // Red notes (same wording style as the Add Expense form)
    static final String BLANK_NAME = "Full name shouldn't be blank.";
    static final String BLANK_USERNAME = "Username shouldn't be blank.";
    static final String BLANK_EMAIL = "Email shouldn't be blank.";
    static final String BLANK_PASSWORD = "Password shouldn't be blank.";
    static final String BLANK_CONFIRM = "Confirm password shouldn't be blank.";

    private final AccountManager accounts;
    private final Consumer<String> onCreated;       // called with the new username

    private final JTextField nameField = Theme.field(new JTextField(22));
    private final JTextField userField = Theme.field(new JTextField(22));
    private final JTextField emailField = Theme.field(new JTextField(22));
    private final PasswordInput passInput = new PasswordInput(22);        // password boxes with the eye button
    private final PasswordInput confirmInput = new PasswordInput(22);
    private final JPasswordField passField = passInput.getField();
    private final JPasswordField confirmField = confirmInput.getField();

    private final FieldHint nameHint = new FieldHint(nameField);
    private final FieldHint userHint = new FieldHint(userField);
    private final FieldHint emailHint = new FieldHint(emailField);
    private final FieldHint passHint = new FieldHint(passInput);
    private final FieldHint confirmHint = new FieldHint(confirmInput);
    private final JLabel formError = new JLabel(" ");

    private final JButton createBtn = Theme.primaryButton("Create Account");

    public CreateAccountPanel(AccountManager accounts, Consumer<String> onCreated, Runnable onCancel) {
        super(new BorderLayout(0, 14));
        this.accounts = accounts;
        this.onCreated = onCreated;
        setBackground(Theme.BG_CANVAS);
        setBorder(new EmptyBorder(22, 26, 20, 26));

        // Heading
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 4));
        heading.setOpaque(false);
        JLabel title = new JLabel("Create your account");
        title.setFont(Theme.bold(18f));
        title.setForeground(Theme.TEXT_MAIN);
        heading.add(title);
        heading.add(Theme.muted("Fill in all fields. Each account keeps its own expenses and budget."));
        add(heading, BorderLayout.NORTH);

        // Characters that are not allowed are blocked while typing
        InputRules.limitInput(nameField, nameHint, t -> t.matches("[\\p{L} .'\\-]{0,100}"),
                "Full name: letters and spaces only (maximum 100).");
        InputRules.limitInput(userField, userHint, t -> t.matches("[A-Za-z0-9_]{0,50}"),
                "Username: letters, numbers and underscores only (maximum 50).");
        InputRules.limitInput(emailField, emailHint, t -> t.matches("\\S{0,150}"),
                "Email cannot contain spaces (maximum 150 characters).");
        InputRules.limitInput(passField, passHint, t -> t.length() <= 100, "Password can be at most 100 characters.");
        InputRules.limitInput(confirmField, confirmHint, t -> t.length() <= 100, "Password can be at most 100 characters.");

        // Blank or wrong when leaving a field -> red note
        InputRules.warnOnLeave(nameField, nameHint, this::nameProblem);
        InputRules.warnOnLeave(userField, userHint, this::userProblem);
        InputRules.warnOnLeave(emailField, emailHint, this::emailProblem);
        InputRules.warnOnLeave(passField, passHint, this::passProblem);
        InputRules.warnOnLeave(confirmField, confirmHint, this::confirmProblem);

        // Form rows: label + field, with the hint under each field
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        String[] labels = {"Full name *", "Username *", "Email *", "Password *", "Confirm password *"};
        JComponent[] fields = {nameField, userField, emailField, passInput, confirmInput};
        FieldHint[] hints = {nameHint, userHint, emailHint, passHint, confirmHint};
        for (int i = 0; i < labels.length; i++) {
            g.gridy = i * 2;
            g.gridx = 0; g.weightx = 0.3; g.insets = new Insets(6, 0, 0, 12);
            grid.add(Theme.label(labels[i]), g);
            g.gridx = 1; g.weightx = 0.7; g.insets = new Insets(6, 0, 0, 0);
            grid.add(fields[i], g);
            g.gridy = i * 2 + 1;
            g.gridx = 1; g.insets = new Insets(0, 0, 0, 0);
            grid.add(hints[i], g);
        }
        add(grid, BorderLayout.CENTER);

        // Bottom: general error line + buttons
        formError.setFont(Theme.regular(13f));
        formError.setForeground(Theme.DANGER);
        JButton cancelBtn = Theme.secondaryButton("Cancel");
        cancelBtn.addActionListener(e -> onCancel.run());
        createBtn.addActionListener(e -> submit());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(cancelBtn);
        buttons.add(createBtn);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.add(formError, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    public JButton getCreateButton() {
        return createBtn;
    }

    // ---------- what is wrong with each field (null = fine) ----------
    private String nameProblem() {
        return nameField.getText().trim().isEmpty() ? BLANK_NAME : null;
    }

    private String userProblem() {
        String u = userField.getText().trim();
        if (u.isEmpty()) return BLANK_USERNAME;
        return u.length() < 3 ? "Username needs at least 3 characters." : null;
    }

    private String emailProblem() {
        String e = emailField.getText().trim();
        if (e.isEmpty()) return BLANK_EMAIL;
        return AccountManager.isValidEmail(e) ? null : "Enter a valid email, for example name@mail.com.";
    }

    private String passProblem() {
        int length = passField.getPassword().length;
        if (length == 0) return BLANK_PASSWORD;
        return length < 6 ? "Password must be at least 6 characters." : null;
    }

    private String confirmProblem() {
        String c = new String(confirmField.getPassword());
        if (c.isEmpty()) return BLANK_CONFIRM;
        return c.equals(new String(passField.getPassword())) ? null : "Passwords do not match.";
    }

    // Marks every wrong field at once; returns true when everything is fine
    private boolean validateAll() {
        JComponent firstWrong = null;
        JComponent[] fields = {nameField, userField, emailField, passField, confirmField};
        FieldHint[] hints = {nameHint, userHint, emailHint, passHint, confirmHint};
        java.util.List<Supplier<String>> checks = java.util.List.of(
                this::nameProblem, this::userProblem, this::emailProblem, this::passProblem, this::confirmProblem);
        for (int i = 0; i < fields.length; i++) {
            String problem = checks.get(i).get();
            if (problem != null) {
                hints[i].show(problem);
                if (firstWrong == null) firstWrong = fields[i];
            } else {
                hints[i].clear();
            }
        }
        if (firstWrong != null) {
            firstWrong.requestFocus();
            return false;
        }
        return true;
    }

    private void submit() {
        formError.setText(" ");
        if (!validateAll()) return;

        String error = accounts.register(nameField.getText(), userField.getText(), emailField.getText(),
                new String(passField.getPassword()));
        if (error == null) {
            onCreated.accept(userField.getText().trim().toLowerCase());
        } else if (error.toLowerCase().contains("username")) {
            userHint.show(error);                 // for example: "That username is already taken."
            userField.requestFocus();
        } else {
            formError.setText(error);
        }
    }
}
