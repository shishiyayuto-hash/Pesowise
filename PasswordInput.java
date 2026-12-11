package ui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

/**
 * A password box with an eye button on the right: click it to show the password, click again to hide it.
 * Use getField() to read the password. Pass the PasswordInput itself to FieldHint so the red border
 * goes around the whole box.
 */
public class PasswordInput extends JPanel {
    private final JPasswordField field;
    private final JToggleButton eye = new JToggleButton();
    private final char hiddenChar;

    public PasswordInput(int columns, Font font) {
        super(new BorderLayout());
        field = new JPasswordField(columns);
        hiddenChar = field.getEchoChar();

        field.setFont(font);
        field.setForeground(Theme.TEXT_MAIN);
        field.setCaretColor(Theme.TEXT_MAIN);
        field.setOpaque(false);
        field.setBorder(new EmptyBorder(8, 0, 8, 0));

        eye.setIcon(AppIcons.glyph(AppIcons.Kind.EYE, 18, Theme.TEXT_MUTED));
        eye.setToolTipText("Show password");
        eye.setFocusable(false);                 // Tab skips the eye, so it never gets in the way of typing
        eye.setBorderPainted(false);
        eye.setContentAreaFilled(false);
        eye.setOpaque(false);
        eye.setCursor(new Cursor(Cursor.HAND_CURSOR));
        eye.setPreferredSize(new Dimension(32, 30));
        eye.addActionListener(e -> setPasswordShown(eye.isSelected()));

        setBackground(Theme.CARD_BG);
        setBorder(new CompoundBorder(new LineBorder(Theme.BORDER, 1), new EmptyBorder(0, 12, 0, 6)));
        add(field, BorderLayout.CENTER);
        add(eye, BorderLayout.EAST);
        setPreferredSize(new Dimension(field.getPreferredSize().width + 52, 38));
    }

    public PasswordInput(int columns) {
        this(columns, Theme.regular(14f));
    }

    public JPasswordField getField() {
        return field;
    }

    public boolean isPasswordShown() {
        return eye.isSelected();
    }

    public void setPasswordShown(boolean shown) {
        eye.setSelected(shown);
        field.setEchoChar(shown ? (char) 0 : hiddenChar);      // (char) 0 = show the real characters
        eye.setIcon(AppIcons.glyph(shown ? AppIcons.Kind.EYE_OFF : AppIcons.Kind.EYE, 18, Theme.TEXT_MUTED));
        eye.setToolTipText(shown ? "Hide password" : "Show password");
    }
}
