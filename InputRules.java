package ui;

import javax.swing.*;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Reusable input checks for the forms: block wrong characters and warn when a field is left wrong. */
public final class InputRules {
    private InputRules() {}

    /** Blocks input that is not allowed (typing or pasting) and explains why in the field's hint. */
    public static void limitInput(JTextComponent field, FieldHint hint, Predicate<String> allowed, String message) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr) throws BadLocationException {
                replace(fb, offset, 0, text, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = current.substring(0, offset) + (text == null ? "" : text) + current.substring(offset + length);
                if (allowed.test(next)) {
                    hint.clear();
                    super.replace(fb, offset, length, text, attrs);
                } else {
                    hint.show(message);          // the character is not accepted
                }
            }

            @Override
            public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
                hint.clear();
                super.remove(fb, offset, length);
            }
        });
    }

    /** When the user leaves the field (Tab or click elsewhere) and it is wrong, show the problem in red. */
    public static void warnOnLeave(JComponent field, FieldHint hint, Supplier<String> problem) {
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (e.isTemporary()) return;
                String text = problem.get();
                if (text != null) hint.show(text);
            }
        });
    }

    /** Same, but only for a blank field. */
    public static void warnIfBlank(JComponent field, FieldHint hint, BooleanSupplier isBlank, String message) {
        warnOnLeave(field, hint, () -> isBlank.getAsBoolean() ? message : null);
    }
}
