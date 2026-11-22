package prelovedbooks;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.swing.Icon;
import javax.swing.UIManager;

/**
 * UiTheme — token desain (palet warna Minimalist Swiss + identitas USU,
 * tipografi, spacing, radius) serta ikon vektor Java2D tanpa emoji.
 */
public final class UiTheme {

    private static boolean initialized = false;

    private UiTheme() {}

    // ==================== PALET WARNA (WCAG AA >= 4.5:1) ====================

    public static final Color BG_CANVAS          = new Color(0xF8FAFC);
    public static final Color BG_SIDEBAR         = new Color(0xFFFFFF);
    public static final Color BG_CARD            = new Color(0xFFFFFF);
    public static final Color BG_MUTED           = new Color(0xF1F5F9);
    public static final Color BG_HOVER           = new Color(0xF1F5F9);
    public static final Color BG_ALT_ROW         = new Color(0xFAFBFC);

    public static final Color BORDER             = new Color(0xE2E8F0);
    public static final Color BORDER_STRONG      = new Color(0xCBD5E1);

    public static final Color TEXT_PRIMARY       = new Color(0x0F172A);
    public static final Color TEXT_SECONDARY     = new Color(0x475569);
    public static final Color TEXT_DISABLED      = new Color(0x94A3B8);

    // Primary: USU Academic Emerald (kontras 5.02:1 dengan putih; hover 7.08:1)
    public static final Color PRIMARY            = new Color(0x15803D);
    public static final Color PRIMARY_HOVER      = new Color(0x166534);
    public static final Color PRIMARY_PRESSED    = new Color(0x14532D);
    public static final Color PRIMARY_SOFT       = new Color(0xECFDF5);
    public static final Color PRIMARY_SOFT_TEXT  = new Color(0x065F46);
    public static final Color PRIMARY_BORDER     = new Color(0xA7F3D0);

    // Semantic Status & Feedback
    public static final Color SUCCESS_BG         = new Color(0xDCFCE7);
    public static final Color SUCCESS_FG         = new Color(0x166534);
    public static final Color INFO_BG            = new Color(0xDBEAFE);
    public static final Color INFO_FG            = new Color(0x1E40AF);
    public static final Color INFO_SOFT_BG       = new Color(0xEFF6FF);
    public static final Color WARN_BG            = new Color(0xFEF3C7);
    public static final Color WARN_FG            = new Color(0x92400E);
    public static final Color DANGER             = new Color(0xDC2626);
    public static final Color DANGER_HOVER       = new Color(0xB91C1C);
    public static final Color DANGER_PRESSED     = new Color(0x991B1B);
    public static final Color DANGER_BG          = new Color(0xFEE2E2);
    public static final Color DANGER_SOFT        = new Color(0xFEF2F2);
    public static final Color DANGER_FG          = new Color(0x991B1B);
    public static final Color DANGER_BORDER      = new Color(0xFECACA);
    public static final Color NEUTRAL_BG         = new Color(0xF1F5F9);
    public static final Color NEUTRAL_FG         = new Color(0x334155);

    public static final Color FOCUS_RING         = new Color(0x15803D);
    public static final Color SELECTION_BG       = new Color(0xECFDF5);
    public static final Color SELECTION_FG       = new Color(0x0F172A);

    // ==================== SPACING & RADIUS (4/8px RHYTHM) ====================

    public static final int GAP_XS = 4;
    public static final int GAP_SM = 8;
    public static final int GAP_MD = 12;
    public static final int GAP_LG = 16;
    public static final int GAP_XL = 24;
    public static final int GAP_2XL = 32;

    public static final int RADIUS_SM = 6;
    public static final int RADIUS_MD = 8;
    public static final int RADIUS_LG = 12;

    public static final int CONTROL_HEIGHT = 36;
    public static final int SIDEBAR_WIDTH = 238;

    // ==================== TIPOGRAFI ====================

    public static final String FONT_FAMILY = resolveSansFont();
    public static final String MONO_FAMILY = resolveMonoFont();

    public static final Font FONT_DISPLAY   = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font FONT_TITLE     = new Font(FONT_FAMILY, Font.BOLD, 18);
    public static final Font FONT_SECTION   = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_BODY      = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_LABEL     = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_CAPTION   = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BADGE     = new Font(FONT_FAMILY, Font.BOLD, 11);
    public static final Font FONT_KPI       = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_MONO      = new Font(MONO_FAMILY, Font.PLAIN, 12);

    private static String resolveSansFont() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String[] candidates = {"Segoe UI", "Inter", "SF Pro Text", "Roboto", "SansSerif"};
        for (String name : candidates) {
            if (available.contains(name)) return name;
        }
        return Font.SANS_SERIF;
    }

    private static String resolveMonoFont() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String[] candidates = {"Consolas", "JetBrains Mono", "Cascadia Mono", "Monospaced"};
        for (String name : candidates) {
            if (available.contains(name)) return name;
        }
        return Font.MONOSPACED;
    }

    /** Inisialisasi global Swing Look & Feel serta default font & warna. */
    public static synchronized void init() {
        if (initialized) return;
        initialized = true;

        System.setProperty("swing.aatext", "true");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fallback ke L&F default bila sistem L&F tidak tersedia
        }

        UIManager.put("Panel.background", BG_CANVAS);
        UIManager.put("OptionPane.background", BG_CARD);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BODY_BOLD);
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("Label.foreground", TEXT_PRIMARY);
        UIManager.put("Button.font", FONT_BODY_BOLD);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("PasswordField.font", FONT_BODY);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("TableHeader.font", FONT_LABEL);
        UIManager.put("TextArea.font", FONT_BODY);
        UIManager.put("CheckBox.font", FONT_BODY);
        UIManager.put("CheckBox.background", BG_CARD);
        UIManager.put("ToolTip.background", TEXT_PRIMARY);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", FONT_CAPTION);
        UIManager.put("SplitPane.dividerSize", 8);
        UIManager.put("SplitPane.background", BG_CANVAS);
    }

    /** Mengaktifkan rendering anti-alias yang tajam pada Graphics2D. */
    public static Graphics2D prepareGraphics(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    // ==================== IKON VEKTOR JAVA2D ====================

    public enum IconType {
        BOOK,
        SEARCH,
        PLUS,
        EDIT,
        TRASH,
        HEART,
        SWAP,
        USER,
        USERS,
        SHIELD,
        REFRESH,
        LOGOUT,
        EYE,
        EYE_OFF,
        CHECK,
        ALERT,
        INFO,
        CLOCK,
        FILTER,
        LAYERS
    }

    /** Ikon vektor berbasis Java2D agar tajam di semua skala DPI tanpa emoji. */
    public static class VectorIcon implements Icon {

        private final IconType type;
        private final int size;
        private final Color color;
        private final float strokeWidth;

        public VectorIcon(IconType type, int size, Color color) {
            this(type, size, color, 1.65f);
        }

        public VectorIcon(IconType type, int size, Color color, float strokeWidth) {
            this.type = type;
            this.size = size;
            this.color = color;
            this.strokeWidth = strokeWidth;
        }

        @Override
        public int getIconWidth() { return size; }

        @Override
        public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = prepareGraphics(g);
            try {
                g2.translate(x, y);
                double s = size / 24.0;
                g2.scale(s, s);
                Color drawColor = color != null ? color : (c != null ? c.getForeground() : TEXT_PRIMARY);
                g2.setColor(drawColor);
                g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                paintShape(g2);
            } finally {
                g2.dispose();
            }
        }

        private void paintShape(Graphics2D g2) {
            switch (type) {
                case BOOK: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(4, 19.5);
                    p.curveTo(4, 18.1, 5.1, 17, 6.5, 17);
                    p.lineTo(20, 17);
                    g2.draw(p);
                    Path2D cover = new Path2D.Double();
                    cover.moveTo(6.5, 2);
                    cover.lineTo(20, 2);
                    cover.lineTo(20, 22);
                    cover.lineTo(6.5, 22);
                    cover.curveTo(5.1, 22, 4, 20.9, 4, 19.5);
                    cover.lineTo(4, 4.5);
                    cover.curveTo(4, 3.1, 5.1, 2, 6.5, 2);
                    g2.draw(cover);
                    break;
                }
                case SEARCH: {
                    g2.draw(new Ellipse2D.Double(3.5, 3.5, 14, 14));
                    g2.draw(new Line2D.Double(15.6, 15.6, 20.5, 20.5));
                    break;
                }
                case PLUS: {
                    g2.draw(new Line2D.Double(12, 5, 12, 19));
                    g2.draw(new Line2D.Double(5, 12, 19, 12));
                    break;
                }
                case EDIT: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(12, 20);
                    p.lineTo(21, 20);
                    g2.draw(p);
                    Path2D pen = new Path2D.Double();
                    pen.moveTo(16.5, 3.5);
                    pen.lineTo(20.5, 7.5);
                    pen.lineTo(8, 20);
                    pen.lineTo(3, 21);
                    pen.lineTo(4, 16);
                    pen.closePath();
                    g2.draw(pen);
                    break;
                }
                case TRASH: {
                    g2.draw(new Line2D.Double(3, 6, 21, 6));
                    Path2D p = new Path2D.Double();
                    p.moveTo(19, 6);
                    p.lineTo(18, 20);
                    p.lineTo(6, 20);
                    p.lineTo(5, 6);
                    g2.draw(p);
                    Path2D top = new Path2D.Double();
                    top.moveTo(8, 6);
                    top.lineTo(9, 3);
                    top.lineTo(15, 3);
                    top.lineTo(16, 6);
                    g2.draw(top);
                    g2.draw(new Line2D.Double(10, 11, 10, 16));
                    g2.draw(new Line2D.Double(14, 11, 14, 16));
                    break;
                }
                case HEART: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(12, 20.5);
                    p.curveTo(5, 15.5, 3, 11.5, 3, 8);
                    p.curveTo(3, 5.2, 5.2, 3.5, 7.6, 3.5);
                    p.curveTo(9.4, 3.5, 11, 4.5, 12, 6);
                    p.curveTo(13, 4.5, 14.6, 3.5, 16.4, 3.5);
                    p.curveTo(18.8, 3.5, 21, 5.2, 21, 8);
                    p.curveTo(21, 11.5, 19, 15.5, 12, 20.5);
                    g2.draw(p);
                    break;
                }
                case SWAP: {
                    g2.draw(new Line2D.Double(4, 8, 20, 8));
                    Path2D r = new Path2D.Double();
                    r.moveTo(16, 4);
                    r.lineTo(20, 8);
                    r.lineTo(16, 12);
                    g2.draw(r);
                    g2.draw(new Line2D.Double(20, 16, 4, 16));
                    Path2D l = new Path2D.Double();
                    l.moveTo(8, 12);
                    l.lineTo(4, 16);
                    l.lineTo(8, 20);
                    g2.draw(l);
                    break;
                }
                case USER: {
                    g2.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
                    Path2D b = new Path2D.Double();
                    b.moveTo(4.5, 20.5);
                    b.curveTo(4.5, 16.5, 7.8, 14.5, 12, 14.5);
                    b.curveTo(16.2, 14.5, 19.5, 16.5, 19.5, 20.5);
                    g2.draw(b);
                    break;
                }
                case USERS: {
                    g2.draw(new Ellipse2D.Double(5.5, 4.5, 6.5, 6.5));
                    Path2D b1 = new Path2D.Double();
                    b1.moveTo(2.5, 20);
                    b1.curveTo(2.5, 16.5, 5.2, 14.5, 8.75, 14.5);
                    b1.curveTo(12.3, 14.5, 15, 16.5, 15, 20);
                    g2.draw(b1);
                    g2.draw(new Arc2D.Double(13, 5, 5.5, 5.5, -70, 160, Arc2D.OPEN));
                    Path2D b2 = new Path2D.Double();
                    b2.moveTo(17.5, 15);
                    b2.curveTo(19.8, 15.8, 21.5, 17.5, 21.5, 20);
                    g2.draw(b2);
                    break;
                }
                case SHIELD: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(12, 2.5);
                    p.lineTo(19.5, 5.5);
                    p.lineTo(19.5, 11.5);
                    p.curveTo(19.5, 16.5, 16.2, 19.8, 12, 21.5);
                    p.curveTo(7.8, 19.8, 4.5, 16.5, 4.5, 11.5);
                    p.lineTo(4.5, 5.5);
                    p.closePath();
                    g2.draw(p);
                    g2.draw(new Line2D.Double(12, 8.5, 12, 13));
                    g2.draw(new Line2D.Double(12, 16, 12, 16.2));
                    break;
                }
                case REFRESH: {
                    g2.draw(new Arc2D.Double(3.5, 3.5, 17, 17, 35, 290, Arc2D.OPEN));
                    Path2D a = new Path2D.Double();
                    a.moveTo(19.5, 4);
                    a.lineTo(20, 8.5);
                    a.lineTo(15.5, 8);
                    g2.draw(a);
                    break;
                }
                case LOGOUT: {
                    Path2D door = new Path2D.Double();
                    door.moveTo(9, 21);
                    door.lineTo(5, 21);
                    door.curveTo(3.9, 21, 3, 20.1, 3, 19);
                    door.lineTo(3, 5);
                    door.curveTo(3, 3.9, 3.9, 3, 5, 3);
                    door.lineTo(9, 3);
                    g2.draw(door);
                    g2.draw(new Line2D.Double(9, 12, 21, 12));
                    Path2D arr = new Path2D.Double();
                    arr.moveTo(16.5, 7.5);
                    arr.lineTo(21, 12);
                    arr.lineTo(16.5, 16.5);
                    g2.draw(arr);
                    break;
                }
                case EYE: {
                    Path2D eye = new Path2D.Double();
                    eye.moveTo(2.5, 12);
                    eye.curveTo(5.5, 6.5, 9, 5, 12, 5);
                    eye.curveTo(15, 5, 18.5, 6.5, 21.5, 12);
                    eye.curveTo(18.5, 17.5, 15, 19, 12, 19);
                    eye.curveTo(9, 19, 5.5, 17.5, 2.5, 12);
                    g2.draw(eye);
                    g2.draw(new Ellipse2D.Double(9, 9, 6, 6));
                    break;
                }
                case EYE_OFF: {
                    Path2D eye = new Path2D.Double();
                    eye.moveTo(2.5, 12);
                    eye.curveTo(5.5, 6.5, 9, 5, 12, 5);
                    eye.curveTo(15, 5, 18.5, 6.5, 21.5, 12);
                    g2.draw(eye);
                    Path2D eye2 = new Path2D.Double();
                    eye2.moveTo(2.5, 12);
                    eye2.curveTo(5.5, 17.5, 9, 19, 12, 19);
                    eye2.curveTo(15, 19, 18.5, 17.5, 21.5, 12);
                    g2.draw(eye2);
                    g2.draw(new Line2D.Double(3.5, 3.5, 20.5, 20.5));
                    break;
                }
                case CHECK: {
                    g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                    Path2D tick = new Path2D.Double();
                    tick.moveTo(8, 12.2);
                    tick.lineTo(10.8, 15);
                    tick.lineTo(16.5, 9);
                    g2.draw(tick);
                    break;
                }
                case ALERT: {
                    Path2D tri = new Path2D.Double();
                    tri.moveTo(12, 3);
                    tri.lineTo(21, 19.5);
                    tri.lineTo(3, 19.5);
                    tri.closePath();
                    g2.draw(tri);
                    g2.draw(new Line2D.Double(12, 9.5, 12, 13.5));
                    g2.draw(new Line2D.Double(12, 16.3, 12, 16.5));
                    break;
                }
                case INFO: {
                    g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                    g2.draw(new Line2D.Double(12, 11, 12, 16.5));
                    g2.draw(new Line2D.Double(12, 7.5, 12, 7.7));
                    break;
                }
                case CLOCK: {
                    g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                    g2.draw(new Line2D.Double(12, 7, 12, 12));
                    g2.draw(new Line2D.Double(12, 12, 15.5, 14));
                    break;
                }
                case FILTER: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(3, 5);
                    p.lineTo(21, 5);
                    p.lineTo(14, 13);
                    p.lineTo(14, 19.5);
                    p.lineTo(10, 17.5);
                    p.lineTo(10, 13);
                    p.closePath();
                    g2.draw(p);
                    break;
                }
                case LAYERS: {
                    Path2D p1 = new Path2D.Double();
                    p1.moveTo(12, 3);
                    p1.lineTo(21, 7.5);
                    p1.lineTo(12, 12);
                    p1.lineTo(3, 7.5);
                    p1.closePath();
                    g2.draw(p1);
                    Path2D p2 = new Path2D.Double();
                    p2.moveTo(3, 12.2);
                    p2.lineTo(12, 16.7);
                    p2.lineTo(21, 12.2);
                    g2.draw(p2);
                    Path2D p3 = new Path2D.Double();
                    p3.moveTo(3, 16.8);
                    p3.lineTo(12, 21.3);
                    p3.lineTo(21, 16.8);
                    g2.draw(p3);
                    break;
                }
            }
        }
    }

    /** Membuat emblem kotak sudut membulat untuk header aplikasi. */
    public static Icon brandEmblem(int boxSize, int iconSize) {
        return new Icon() {
            @Override public int getIconWidth() { return boxSize; }
            @Override public int getIconHeight() { return boxSize; }
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = prepareGraphics(g);
                try {
                    g2.setColor(PRIMARY);
                    g2.fill(new RoundRectangle2D.Double(x, y, boxSize, boxSize, 10, 10));
                    int offset = (boxSize - iconSize) / 2;
                    new VectorIcon(IconType.BOOK, iconSize, Color.WHITE, 1.8f)
                            .paintIcon(c, g2, x + offset, y + offset);
                } finally {
                    g2.dispose();
                }
            }
        };
    }
}
