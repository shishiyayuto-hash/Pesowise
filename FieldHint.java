package ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/**
 * Red message shown under a form field when its input is wrong or blank.
 * The field gets a red border while the message is visible and its normal border back when cleared.
 * Used by every form (Add Expense, Login, Create Account) so they all behave the same.
 */
public final class FieldHint extends JLabel {
    private final JComponent field;
    private final Border normalBorder;
    private final Border errorBorder;

    public FieldHint(JComponent field) {
        this.field = field;
        this.normalBorder = field.getBorder();
        // Red line outside, the field's own padding inside, so the box does not change size
        Border inside = new EmptyBorder(8, 12, 8, 12);
        if (!(field instanceof JComboBox) && normalBorder instanceof CompoundBorder) {
            inside = ((CompoundBorder) normalBorder).getInsideBorder();
        }
        this.errorBorder = new CompoundBorder(new LineBorder(Theme.DANGER, 1), inside);
        setFont(Theme.regular(13f));
        setForeground(Theme.DANGER);
        clear();
    }

    public void show(String message) {
        setText(message);
        field.setBorder(errorBorder);
    }

    public void clear() {
        setText(" ");              // a blank keeps the row height, so the form does not jump
        field.setBorder(normalBorder);
    }

    public boolean isShowing(String message) {
        return message.equals(getText());
    }
}
