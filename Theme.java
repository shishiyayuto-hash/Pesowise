package ui;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.io.File;
import java.util.Enumeration;

/**
 * Design system shared by every screen (same principle as the Expense Tracker):
 * a light slate canvas, flat white cards with 1px borders, dark navy primary buttons,
 * muted secondary text, and one clean sans-serif font. No gradients, bevels or shadows.
 */
public final class Theme {
    public static final String APP_NAME = "PesoWise";            // change the app name here
    public static final String TAGLINE = "Record it. Sort it. Stay on budget!";

    // ---------- Color tokens ----------
    public static final Color BG_CANVAS = new Color(248, 250, 252);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER = new Color(203, 213, 225);
    public static final Color TEXT_MAIN = new Color(15, 23, 42);
    public static final Color TEXT_MUTED = new Color(71, 85, 105);
    public static final Color PRIMARY = new Color(15, 23, 42);
    public static final Color SECONDARY_BG = new Color(226, 232, 240);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color SUCCESS = new Color(22, 101, 52);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color ROW_SELECTED = new Color(226, 232, 240);
    public static final Color ROW_ALT = new Color(248, 250, 252);
    public static final Color TABLE_HEADER = new Color(241, 245, 249);
    public static final Color NAV_ACTIVE = new Color(241, 245, 249);

    // ---------- Fonts ----------
    private static Font regularFont;
    private static Font boldFont;

    static {
        // Prefer Inter when it is installed (same as the Expense Tracker); otherwise use the best
        // clean system font: Segoe UI on Windows (XAMPP machines), then Java's default sans-serif.
        try {
            File reg = new File("/usr/share/fonts/truetype/inter-zorin-os/Inter-Regular.ttf");
            File semi = new File("/usr/share/fonts/truetype/inter-zorin-os/Inter-SemiBold.ttf");
            if (reg.exists() && semi.exists()) {
                regularFont = Font.createFont(Font.TRUETYPE_FONT, reg);
                boldFont = Font.createFont(Font.TRUETYPE_FONT, semi);
                GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
                ge.registerFont(regularFont);
                ge.registerFont(boldFont);
            }
        } catch (Exception ignored) {
            regularFont = null;
            boldFont = null;
        }
    }

    private static String family() {
        for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if (name.equals("Segoe UI")) return "Segoe UI";
        }
        return Font.SANS_SERIF;
    }

    public static Font regular(float size) {
        if (regularFont != null) return regularFont.deriveFont(Font.PLAIN, size);
        return new Font(family(), Font.PLAIN, Math.round(size));
    }

    public static Font bold(float size) {
        if (boldFont != null) return boldFont.deriveFont(Font.PLAIN, size);
        return new Font(family(), Font.BOLD, Math.round(size));
    }

    private Theme() {}

    /** Called once at start-up: one font and one color palette for every Swing control. */
    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        FontUIResource f = new FontUIResource(regular(14f));
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource || (key != null && key.toString().endsWith(".font"))) {
                UIManager.put(key, f);
            }
        }
        UIManager.put("Panel.background", BG_CANVAS);
        UIManager.put("OptionPane.background", BG_CANVAS);
        UIManager.put("OptionPane.messageForeground", TEXT_MAIN);
        UIManager.put("Label.foreground", TEXT_MAIN);
        UIManager.put("TextField.background", Color.WHITE);
        UIManager.put("TextField.foreground", TEXT_MAIN);
        UIManager.put("TextField.caretForeground", TEXT_MAIN);
        UIManager.put("PasswordField.background", Color.WHITE);
        UIManager.put("PasswordField.foreground", TEXT_MAIN);
        UIManager.put("TextArea.background", Color.WHITE);
        UIManager.put("TextArea.foreground", TEXT_MAIN);
        UIManager.put("Button.select", SECONDARY_BG);
    }

    // ---------- Reusable pieces ----------

    /** Flat white top bar with the logo, app name and a subtitle (like the Expense Tracker header). */
    public static JPanel topBar(String subtitle, JComponent rightSide) {
        JPanel bar = new JPanel(new BorderLayout(14, 0));
        bar.setBackground(CARD_BG);
        bar.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(14, 28, 14, 28)));

        JLabel title = new JLabel(APP_NAME);
        title.setFont(bold(22f));
        title.setForeground(TEXT_MAIN);
        JLabel sub = new JLabel(subtitle);
        sub.setFont(regular(14f));
        sub.setForeground(TEXT_MUTED);
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(title);
        text.add(sub);

        bar.add(new JLabel(AppIcons.logo(44)), BorderLayout.WEST);
        bar.add(text, BorderLayout.CENTER);
        if (rightSide != null) bar.add(rightSide, BorderLayout.EAST);
        // BorderLayout puts the logo west and text center; keep the text next to the logo
        return bar;
    }

    /** White bordered card. */
    public static JPanel card(LayoutManager layout, int padding) {
        JPanel p = new JPanel(layout);
        p.setBackground(CARD_BG);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER, 1),
                new EmptyBorder(padding, padding, padding, padding)));
        return p;
    }

    /** Filled button. Use PRIMARY / white for the main action, SECONDARY_BG / TEXT_MAIN for the rest. */
    public static JButton button(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(bold(14f));
        b.setForeground(fg);
        b.setBackground(bg);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorderPainted(true);
        b.setContentAreaFilled(true);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(bg.equals(SECONDARY_BG)
                ? new CompoundBorder(new LineBorder(BORDER, 1), new EmptyBorder(9, 17, 9, 17))
                : new EmptyBorder(10, 18, 10, 18));
        return b;
    }

    public static JButton primaryButton(String text) { return button(text, PRIMARY, Color.WHITE); }
    public static JButton secondaryButton(String text) { return button(text, SECONDARY_BG, TEXT_MAIN); }

    public static <T extends JTextField> T field(T f) {
        f.setFont(regular(14f));
        f.setForeground(TEXT_MAIN);
        f.setCaretColor(TEXT_MAIN);
        f.setBackground(CARD_BG);
        f.setBorder(new CompoundBorder(new LineBorder(BORDER, 1), new EmptyBorder(8, 12, 8, 12)));
        f.setPreferredSize(new Dimension(f.getPreferredSize().width, 38));
        return f;
    }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(bold(14f));
        l.setForeground(TEXT_MAIN);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(regular(14f));
        l.setForeground(TEXT_MUTED);
        return l;
    }
}
