package ui;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Logo and small icons, all drawn in code so no image files are needed. */
public final class AppIcons {
    public enum Kind { DASHBOARD, ADD, BUDGET, LIST, REPORT, ACCOUNT, LOGOUT, EXIT, EDIT, TRASH, SEARCH, EYE, EYE_OFF }

    private AppIcons() {}

    public static Icon glyph(Kind kind, int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(2f));
                int s = size;
                switch (kind) {
                    case DASHBOARD -> {
                        g2.fillRect(1, 1, s / 2 - 2, s / 2 - 2);
                        g2.fillRect(s / 2 + 1, 1, s / 2 - 2, s / 2 - 2);
                        g2.fillRect(1, s / 2 + 1, s / 2 - 2, s / 2 - 2);
                        g2.fillRect(s / 2 + 1, s / 2 + 1, s / 2 - 2, s / 2 - 2);
                    }
                    case ADD -> {
                        g2.fillRect(s / 2 - 1, 2, 3, s - 4);
                        g2.fillRect(2, s / 2 - 1, s - 4, 3);
                    }
                    case BUDGET -> {
                        g2.fillRoundRect(1, s / 4, s - 2, s * 3 / 4 - 2, 5, 5);
                        g2.setColor(Color.WHITE);
                        g2.fillOval(s - 9, s / 2 - 1, 7, 7);
                    }
                    case LIST -> {
                        for (int i = 0; i < 3; i++) {
                            g2.fillRect(1, 3 + i * 5, 3, 3);
                            g2.fillRect(6, 3 + i * 5, s - 7, 3);
                        }
                    }
                    case REPORT -> {
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawRect(2, 1, s - 5, s - 3);
                        for (int i = 0; i < 3; i++) g2.fillRect(5, 5 + i * 4, s - 11, 2);
                    }
                    case ACCOUNT -> {
                        g2.fillOval(s / 2 - 4, 1, 8, 8);
                        g2.fillArc(2, s / 2 + 1, s - 4, s - 2, 0, 180);
                    }
                    case LOGOUT -> {
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawRect(1, 1, s / 2 - 1, s - 3);
                        g2.drawLine(s / 3, s / 2, s - 2, s / 2);
                        g2.fillPolygon(new int[]{s - 2, s - 7, s - 7}, new int[]{s / 2, s / 2 - 4, s / 2 + 4}, 3);
                    }
                    case EDIT -> {
                        g2.setStroke(new BasicStroke(3f));
                        g2.drawLine(3, s - 4, s - 4, 3);
                        g2.fillPolygon(new int[]{1, 6, 3}, new int[]{s - 1, s - 3, s - 6}, 3);
                    }
                    case TRASH -> {
                        g2.fillRect(2, 2, s - 4, 2);
                        g2.fillRect(s / 2 - 2, 0, 4, 2);
                        g2.fillRect(3, 5, s - 6, s - 6);
                        g2.setColor(Color.WHITE);
                        g2.fillRect(5, 7, 1, s - 10);
                        g2.fillRect(s / 2, 7, 1, s - 10);
                        g2.fillRect(s - 6, 7, 1, s - 10);
                    }
                    case SEARCH -> {
                        g2.drawOval(1, 1, s - 7, s - 7);
                        g2.setStroke(new BasicStroke(3f));
                        g2.drawLine(s - 6, s - 6, s - 2, s - 2);
                    }
                    case EYE, EYE_OFF -> {
                        g2.setStroke(new BasicStroke(1.6f));
                        java.awt.geom.Path2D.Float eye = new java.awt.geom.Path2D.Float();
                        eye.moveTo(1, s / 2f);
                        eye.quadTo(s / 2f, -s / 8f, s - 1, s / 2f);
                        eye.quadTo(s / 2f, s + s / 8f, 1, s / 2f);
                        g2.draw(eye);
                        g2.fillOval(s / 2 - 3, s / 2 - 3, 6, 6);
                        if (kind == Kind.EYE_OFF) {
                            g2.setStroke(new BasicStroke(2f));
                            g2.drawLine(2, s - 2, s - 2, 2);
                        }
                    }
                    case EXIT -> {
                        g2.drawLine(3, 3, s - 3, s - 3);
                        g2.drawLine(s - 3, 3, 3, s - 3);
                    }
                }
                g2.dispose();
            }
        };
    }

    /** The app logo: a flat dark tile with a white peso coin. */
    public static Icon logo(int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(Theme.PRIMARY);
                g2.fill(new RoundRectangle2D.Float(0, 0, size, size, size / 3f, size / 3f));
                int d = size * 3 / 4, off = (size - d) / 2;
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(Math.max(1.5f, size / 22f)));
                g2.drawOval(off, off, d, d);
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, d * 3 / 4));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (size - fm.stringWidth("P")) / 2;
                int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString("P", tx, ty);
                int lx1 = tx - 1, lx2 = tx + fm.stringWidth("P") * 3 / 5;
                g2.drawLine(lx1, size * 9 / 20, lx2, size * 9 / 20);
                g2.drawLine(lx1, size * 11 / 20, lx2, size * 11 / 20);
                g2.dispose();
            }
        };
    }
}
