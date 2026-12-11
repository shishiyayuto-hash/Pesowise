package ui;

import model.Account;
import model.AccountManager;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/** Login page. The demo account is  admin / admin123. */
public class LoginFrame extends JFrame {
    private static final String BLANK_USERNAME = "Username shouldn't be blank.";
    private static final String BLANK_PASSWORD = "Password shouldn't be blank.";
    private static final String WRONG_LOGIN = "Wrong username or password.";

    private final AccountManager accounts;
    private final JTextField usernameField = Theme.field(new JTextField(20));
    private final PasswordInput passwordInput = new PasswordInput(20);        // password box with the eye button
    private final JPasswordField passwordField = passwordInput.getField();
    private final FieldHint usernameHint = new FieldHint(usernameField);
    private final FieldHint passwordHint = new FieldHint(passwordInput);

    public LoginFrame(AccountManager accounts) {
        super(Theme.APP_NAME + " - Login");
        this.accounts = accounts;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(520, 660);
        setLocationRelativeTo(null);
        setResizable(false);

        // Wrong characters are blocked while typing; a blank field shows a red note when you leave it
        InputRules.limitInput(usernameField, usernameHint, t -> t.matches("[A-Za-z0-9_]{0,50}"),
                "Username: letters, numbers and underscores only.");
        InputRules.limitInput(passwordField, passwordHint, t -> t.length() <= 100,
                "Password can be at most 100 characters.");
        InputRules.warnIfBlank(usernameField, usernameHint, () -> usernameField.getText().trim().isEmpty(), BLANK_USERNAME);
        InputRules.warnIfBlank(passwordField, passwordHint, () -> passwordField.getPassword().length == 0, BLANK_PASSWORD);
        usernameField.getDocument().addDocumentListener(new DocumentListener() {
            private void forgetWrongLogin() {
                if (passwordHint.isShowing(WRONG_LOGIN)) passwordHint.clear();   // the user is correcting it
            }
            @Override public void insertUpdate(DocumentEvent e) { forgetWrongLogin(); }
            @Override public void removeUpdate(DocumentEvent e) { forgetWrongLogin(); }
            @Override public void changedUpdate(DocumentEvent e) { }
        });

        JPanel root = new JPanel(new GridBagLayout());          // centers the card on the canvas
        root.setBackground(Theme.BG_CANVAS);

        // Brand block above the card
        JLabel logo = new JLabel(AppIcons.logo(56));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel name = new JLabel(Theme.APP_NAME);
        name.setFont(Theme.bold(26f));
        name.setForeground(Theme.TEXT_MAIN);
        name.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel tag = Theme.muted(Theme.TAGLINE);
        tag.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Sign-in card
        JPanel card = Theme.card(new GridBagLayout(), 28);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; c.insets = new Insets(0, 0, 4, 0);
        JLabel heading = new JLabel("Sign in");
        heading.setFont(Theme.bold(17f));
        heading.setForeground(Theme.TEXT_MAIN);
        c.gridy = 0; card.add(heading, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 18, 0);
        card.add(Theme.muted("Log in to see your own expenses and budget."), c);
        c.gridy = 2; c.insets = new Insets(0, 0, 6, 0); card.add(Theme.label("Username"), c);
        c.gridy = 3; c.insets = new Insets(0, 0, 0, 0); card.add(usernameField, c);
        c.gridy = 4; c.insets = new Insets(2, 0, 8, 0); card.add(usernameHint, c);
        c.gridy = 5; c.insets = new Insets(0, 0, 6, 0); card.add(Theme.label("Password"), c);
        c.gridy = 6; c.insets = new Insets(0, 0, 0, 0); card.add(passwordInput, c);
        c.gridy = 7; c.insets = new Insets(2, 0, 14, 0); card.add(passwordHint, c);

        JButton loginBtn = Theme.primaryButton("Login");
        JButton createBtn = Theme.secondaryButton("Create Account");
        loginBtn.addActionListener(e -> doLogin());
        createBtn.addActionListener(e -> doRegister());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 12, 0));
        buttons.setOpaque(false);
        buttons.add(loginBtn);
        buttons.add(createBtn);
        c.gridy = 8; c.insets = new Insets(0, 0, 16, 0); card.add(buttons, c);

        JLabel hint = Theme.muted("Demo account:  admin / admin123");
        hint.setFont(Theme.regular(13f));
        c.gridy = 9; c.insets = new Insets(0, 0, 0, 0); card.add(hint, c);

        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        column.add(logo);
        column.add(Box.createRigidArea(new Dimension(0, 10)));
        column.add(name);
        column.add(Box.createRigidArea(new Dimension(0, 4)));
        column.add(tag);
        column.add(Box.createRigidArea(new Dimension(0, 24)));
        card.setPreferredSize(new Dimension(400, card.getPreferredSize().height));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);
        column.add(card);

        root.add(column);
        setContentPane(root);
        getRootPane().setDefaultButton(loginBtn);   // Enter key = Login
    }

    private void doLogin() {
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());

        // Mark every blank field at once
        boolean blankUser = user.isEmpty(), blankPass = pass.isEmpty();
        if (blankUser) usernameHint.show(BLANK_USERNAME); else usernameHint.clear();
        if (blankPass) passwordHint.show(BLANK_PASSWORD); else passwordHint.clear();
        if (blankUser || blankPass) {
            (blankUser ? usernameField : passwordField).requestFocus();
            return;
        }

        Account account = accounts.login(user, pass);
        if (account == null) {
            passwordField.setText("");                  // (clearing the field also clears its note, so show the note after)
            passwordHint.show(WRONG_LOGIN);
            passwordField.requestFocus();
            return;
        }
        new MainFrame(accounts, account).setVisible(true);
        dispose();
    }

    // Create-account window: stays open until the form is correct or the user cancels
    private void doRegister() {
        JDialog dialog = new JDialog(this, "Create Account", true);
        CreateAccountPanel panel = new CreateAccountPanel(accounts,
                username -> {
                    usernameField.setText(username);
                    passwordField.setText("");
                    usernameHint.clear();
                    passwordHint.clear();
                    dialog.dispose();
                    JOptionPane.showMessageDialog(this, "Account created! You can log in now.");
                    passwordField.requestFocus();
                },
                dialog::dispose);
        dialog.setContentPane(panel);
        dialog.getRootPane().setDefaultButton(panel.getCreateButton());   // Enter key = Create Account
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
