package prelovedbooks;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * UiComponents — pustaka komponen Swing bersih dan konsisten berbasis UiTheme.
 * Seluruh halaman Login, Register, HomeMahasiswa, dan HomeAdmin berbagi komponen ini.
 */
public final class UiComponents {

    private UiComponents() {}

    // ==================== KARTU & PANEL ====================

    /** Panel kartu putih bertepi halus dengan sudut membulat. */
    public static class CardPanel extends JPanel {
        private final int radius;
        private Color fillColor = UiTheme.BG_CARD;
        private Color borderColor = UiTheme.BORDER;

        public CardPanel() {
            this(UiTheme.RADIUS_LG, 16);
        }

        public CardPanel(int radius, int padding) {
            this.radius = radius;
            setOpaque(false);
            if (padding > 0) {
                setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
            }
        }

        public void setFillColor(Color c) { this.fillColor = c; repaint(); }
        public void setBorderColor(Color c) { this.borderColor = c; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                int w = getWidth();
                int h = getHeight();
                g2.setColor(fillColor);
                g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, radius, radius));
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, radius, radius));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Header bagian dalam kartu (judul + subjudul di kiri, aksi di kanan). */
    public static JPanel sectionHeader(String title, String subtitle, JComponent rightActions) {
        JPanel p = new JPanel(new BorderLayout(16, 4));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JPanel left = new JPanel(new BorderLayout(0, 3));
        left.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UiTheme.FONT_SECTION);
        lblTitle.setForeground(UiTheme.TEXT_PRIMARY);
        left.add(lblTitle, BorderLayout.NORTH);

        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel lblSub = new JLabel(subtitle);
            lblSub.setFont(UiTheme.FONT_CAPTION);
            lblSub.setForeground(UiTheme.TEXT_SECONDARY);
            lblSub.setToolTipText(subtitle);
            left.add(lblSub, BorderLayout.CENTER);
        }
        p.add(left, BorderLayout.CENTER);

        if (rightActions != null) {
            p.add(rightActions, BorderLayout.EAST);
        }
        return p;
    }

    /** Kartu metrik KPI ringkas untuk bagian atas dashboard. */
    public static class StatCard extends CardPanel {
        private final JLabel lblValue = new JLabel("0");
        private final JLabel lblHint = new JLabel(" ");

        public StatCard(String label, UiTheme.IconType iconType, Color iconBg, Color iconFg) {
            super(UiTheme.RADIUS_LG, 14);
            setLayout(new BorderLayout(12, 6));

            JPanel top = new JPanel(new BorderLayout(8, 0));
            top.setOpaque(false);

            JLabel lblName = new JLabel(label);
            lblName.setFont(UiTheme.FONT_CAPTION);
            lblName.setForeground(UiTheme.TEXT_SECONDARY);
            top.add(lblName, BorderLayout.WEST);

            JPanel badge = new JPanel(new GridBagLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = UiTheme.prepareGraphics(g);
                    try {
                        g2.setColor(iconBg);
                        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                    } finally {
                        g2.dispose();
                    }
                }
            };
            badge.setOpaque(false);
            badge.setPreferredSize(new Dimension(30, 30));
            badge.add(new JLabel(new UiTheme.VectorIcon(iconType, 16, iconFg)));
            top.add(badge, BorderLayout.EAST);

            lblValue.setFont(UiTheme.FONT_KPI);
            lblValue.setForeground(UiTheme.TEXT_PRIMARY);

            lblHint.setFont(UiTheme.FONT_CAPTION);
            lblHint.setForeground(UiTheme.TEXT_SECONDARY);

            add(top, BorderLayout.NORTH);
            add(lblValue, BorderLayout.CENTER);
            add(lblHint, BorderLayout.SOUTH);
        }

        public void setStat(int value, String hint) {
            lblValue.setText(String.valueOf(value));
            lblHint.setText(hint == null || hint.isEmpty() ? " " : hint);
        }
    }

    // ==================== TOMBOL AKSI & SIDEBAR ====================

    public enum ButtonVariant {
        PRIMARY,
        SECONDARY,
        GHOST,
        DANGER,
        DANGER_OUTLINE
    }

    /** Tombol modern bertepi halus dengan hover, press, disabled, dan focus ring yang jelas. */
    public static class ActionButton extends JButton {
        private ButtonVariant variant;
        private UiTheme.IconType iconType;
        private boolean hovered = false;
        private boolean pressed = false;
        private final int iconSize = 15;

        public ActionButton(String text, ButtonVariant variant) {
            this(text, variant, null);
        }

        public ActionButton(String text, ButtonVariant variant, UiTheme.IconType iconType) {
            super(text);
            this.variant = variant;
            this.iconType = iconType;

            setFont(UiTheme.FONT_BODY_BOLD);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            setIconTextGap(7);
            syncColors();

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        @Override
        public void setEnabled(boolean b) {
            super.setEnabled(b);
            setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            syncColors();
            repaint();
        }

        public void setVariant(ButtonVariant variant) {
            this.variant = variant;
            syncColors();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 4, Math.max(UiTheme.CONTROL_HEIGHT, d.height));
        }

        private void syncColors() {
            Color fg = resolveForeground();
            setForeground(fg);
            if (iconType != null) {
                setIcon(new UiTheme.VectorIcon(iconType, iconSize, fg));
            }
        }

        private Color resolveForeground() {
            if (!isEnabled()) {
                return UiTheme.TEXT_DISABLED;
            }
            switch (variant) {
                case PRIMARY:
                case DANGER:
                    return Color.WHITE;
                case DANGER_OUTLINE:
                    return UiTheme.DANGER_FG;
                case GHOST:
                case SECONDARY:
                default:
                    return UiTheme.TEXT_PRIMARY;
            }
        }

        private Color resolveBackground() {
            if (!isEnabled()) {
                return variant == ButtonVariant.GHOST ? new Color(0, 0, 0, 0) : UiTheme.BG_MUTED;
            }
            switch (variant) {
                case PRIMARY:
                    if (pressed) return UiTheme.PRIMARY_PRESSED;
                    return hovered ? UiTheme.PRIMARY_HOVER : UiTheme.PRIMARY;
                case DANGER:
                    if (pressed) return UiTheme.DANGER_PRESSED;
                    return hovered ? UiTheme.DANGER_HOVER : UiTheme.DANGER;
                case DANGER_OUTLINE:
                    if (pressed) return UiTheme.DANGER_BG;
                    return hovered ? UiTheme.DANGER_SOFT : UiTheme.BG_CARD;
                case GHOST:
                    if (pressed) return UiTheme.BORDER;
                    return hovered ? UiTheme.BG_MUTED : new Color(0, 0, 0, 0);
                case SECONDARY:
                default:
                    if (pressed) return UiTheme.BORDER;
                    return hovered ? UiTheme.BG_MUTED : UiTheme.BG_CARD;
            }
        }

        private Color resolveBorder() {
            if (!isEnabled()) {
                return variant == ButtonVariant.GHOST ? null : UiTheme.BORDER;
            }
            switch (variant) {
                case SECONDARY:
                    return UiTheme.BORDER_STRONG;
                case DANGER_OUTLINE:
                    return UiTheme.DANGER_BORDER;
                default:
                    return null;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                int w = getWidth();
                int h = getHeight();
                Color bg = resolveBackground();
                if (bg.getAlpha() > 0) {
                    g2.setColor(bg);
                    g2.fill(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                }
                Color border = resolveBorder();
                if (border != null) {
                    g2.setColor(border);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                }
                if (isFocusOwner()) {
                    g2.setColor(variant == ButtonVariant.DANGER ? UiTheme.DANGER : UiTheme.FOCUS_RING);
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Item navigasi sidebar dengan indikator aktif dan badge jumlah opsional. */
    public static class SidebarButton extends JButton {
        private final UiTheme.IconType iconType;
        private boolean active = false;
        private boolean hovered = false;
        private boolean dangerStyle = false;
        private int badgeCount = 0;

        public SidebarButton(String text, UiTheme.IconType iconType) {
            super(text);
            this.iconType = iconType;
            setFont(UiTheme.FONT_BODY);
            setHorizontalAlignment(SwingConstants.LEFT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setIconTextGap(10);
            setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(UiTheme.SIDEBAR_WIDTH - 24, 40));
            syncVisuals();

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        public void setActive(boolean active) {
            this.active = active;
            syncVisuals();
            repaint();
        }

        public void setDangerStyle(boolean dangerStyle) {
            this.dangerStyle = dangerStyle;
            syncVisuals();
            repaint();
        }

        public void setBadgeCount(int count) {
            this.badgeCount = Math.max(0, count);
            repaint();
        }

        private void syncVisuals() {
            Color fg;
            if (dangerStyle) {
                fg = UiTheme.DANGER_FG;
                setFont(UiTheme.FONT_BODY_BOLD);
            } else if (active) {
                fg = UiTheme.PRIMARY_SOFT_TEXT;
                setFont(UiTheme.FONT_BODY_BOLD);
            } else {
                fg = UiTheme.TEXT_SECONDARY;
                setFont(UiTheme.FONT_BODY);
            }
            setForeground(fg);
            setIcon(new UiTheme.VectorIcon(iconType, 17, active ? UiTheme.PRIMARY : fg));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                int w = getWidth();
                int h = getHeight();
                if (active) {
                    g2.setColor(UiTheme.PRIMARY_SOFT);
                    g2.fill(new RoundRectangle2D.Double(0, 0, w, h, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                    g2.setColor(UiTheme.PRIMARY);
                    g2.fill(new RoundRectangle2D.Double(0, 8, 3.5, h - 16, 3, 3));
                } else if (hovered) {
                    g2.setColor(dangerStyle ? UiTheme.DANGER_SOFT : UiTheme.BG_MUTED);
                    g2.fill(new RoundRectangle2D.Double(0, 0, w, h, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                }
                if (isFocusOwner()) {
                    g2.setColor(dangerStyle ? UiTheme.DANGER : UiTheme.FOCUS_RING);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                }
            } finally {
                g2.dispose();
            }

            super.paintComponent(g);

            if (badgeCount > 0) {
                Graphics2D g2b = UiTheme.prepareGraphics(g);
                try {
                    String txt = badgeCount > 99 ? "99+" : String.valueOf(badgeCount);
                    g2b.setFont(UiTheme.FONT_BADGE);
                    FontMetrics fm = g2b.getFontMetrics();
                    int bw = Math.max(22, fm.stringWidth(txt) + 12);
                    int bh = 20;
                    int bx = getWidth() - bw - 10;
                    int by = (getHeight() - bh) / 2;
                    g2b.setColor(active ? UiTheme.PRIMARY : UiTheme.BG_MUTED);
                    g2b.fill(new RoundRectangle2D.Double(bx, by, bw, bh, bh, bh));
                    g2b.setColor(active ? Color.WHITE : UiTheme.TEXT_SECONDARY);
                    g2b.drawString(txt, bx + (bw - fm.stringWidth(txt)) / 2,
                            by + ((bh - fm.getHeight()) / 2) + fm.getAscent());
                } finally {
                    g2b.dispose();
                }
            }
        }
    }

    // ==================== INPUT & FORM CONTROLS ====================

    /** Text field bersih dengan placeholder, padding lega, dan fokus border jelas. */
    public static class CleanTextField extends JTextField {
        private String placeholder = "";
        private boolean focused = false;

        public CleanTextField(int columns) {
            this(columns, "");
        }

        public CleanTextField(String placeholder) {
            this(0, placeholder);
        }

        public CleanTextField(int columns, String placeholder) {
            super(columns);
            this.placeholder = placeholder == null ? "" : placeholder;
            setFont(UiTheme.FONT_BODY);
            setForeground(UiTheme.TEXT_PRIMARY);
            setCaretColor(UiTheme.TEXT_PRIMARY);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(7, 11, 7, 11));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
        }

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder == null ? "" : placeholder;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 4, Math.max(UiTheme.CONTROL_HEIGHT, d.height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                int w = getWidth();
                int h = getHeight();
                g2.setColor(isEnabled() ? UiTheme.BG_CARD : UiTheme.BG_MUTED);
                g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);

            if ((getText() == null || getText().isEmpty()) && !placeholder.isEmpty() && !focused) {
                Graphics2D g2p = UiTheme.prepareGraphics(g);
                try {
                    g2p.setFont(getFont());
                    g2p.setColor(UiTheme.TEXT_DISABLED);
                    FontMetrics fm = g2p.getFontMetrics();
                    Insets ins = getInsets();
                    int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
                    g2p.drawString(placeholder, ins.left, y);
                } finally {
                    g2p.dispose();
                }
            }

            Graphics2D g2b = UiTheme.prepareGraphics(g);
            try {
                int w = getWidth();
                int h = getHeight();
                g2b.setColor(focused ? UiTheme.PRIMARY : UiTheme.BORDER_STRONG);
                g2b.setStroke(new BasicStroke(focused ? 1.8f : 1f));
                g2b.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
            } finally {
                g2b.dispose();
            }
        }
    }

    /** Field kata sandi dengan tombol tampilkan/sembunyikan dan focus ring bersama. */
    public static class CleanPasswordField extends JPanel {
        private final JPasswordField field;
        private final JButton toggleBtn;
        private final char defaultEcho;
        private boolean visible = false;
        private boolean focused = false;
        private String placeholder = "";

        public CleanPasswordField(int columns, String placeholder) {
            this.placeholder = placeholder == null ? "" : placeholder;
            setLayout(new BorderLayout(4, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 6));

            field = new JPasswordField(columns) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (getPassword().length == 0 && !CleanPasswordField.this.placeholder.isEmpty() && !focused) {
                        Graphics2D g2p = UiTheme.prepareGraphics(g);
                        try {
                            g2p.setFont(getFont());
                            g2p.setColor(UiTheme.TEXT_DISABLED);
                            FontMetrics fm = g2p.getFontMetrics();
                            int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
                            g2p.drawString(CleanPasswordField.this.placeholder, 2, y);
                        } finally {
                            g2p.dispose();
                        }
                    }
                }
            };
            defaultEcho = field.getEchoChar();
            field.setFont(UiTheme.FONT_BODY);
            field.setForeground(UiTheme.TEXT_PRIMARY);
            field.setCaretColor(UiTheme.TEXT_PRIMARY);
            field.setOpaque(false);
            field.setBorder(BorderFactory.createEmptyBorder(6, 1, 6, 1));
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });

            toggleBtn = new JButton();
            toggleBtn.setContentAreaFilled(false);
            toggleBtn.setBorderPainted(false);
            toggleBtn.setFocusPainted(false);
            toggleBtn.setOpaque(false);
            toggleBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            toggleBtn.setPreferredSize(new Dimension(28, 28));
            toggleBtn.setFocusable(false);
            syncEyeIcon();
            toggleBtn.addActionListener(e -> {
                visible = !visible;
                field.setEchoChar(visible ? (char) 0 : defaultEcho);
                syncEyeIcon();
            });

            add(field, BorderLayout.CENTER);
            add(toggleBtn, BorderLayout.EAST);
        }

        private void syncEyeIcon() {
            toggleBtn.setIcon(new UiTheme.VectorIcon(
                    visible ? UiTheme.IconType.EYE_OFF : UiTheme.IconType.EYE,
                    16, UiTheme.TEXT_SECONDARY));
            toggleBtn.setToolTipText(visible ? "Sembunyikan kata sandi" : "Tampilkan kata sandi");
        }

        public char[] getPassword() { return field.getPassword(); }
        public JPasswordField getPasswordField() { return field; }
        public void addActionListener(ActionListener l) { field.addActionListener(l); }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            field.setEnabled(enabled);
            toggleBtn.setEnabled(enabled);
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 4, Math.max(UiTheme.CONTROL_HEIGHT, d.height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                int w = getWidth();
                int h = getHeight();
                g2.setColor(isEnabled() ? UiTheme.BG_CARD : UiTheme.BG_MUTED);
                g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                g2.setColor(focused ? UiTheme.PRIMARY : UiTheme.BORDER_STRONG);
                g2.setStroke(new BasicStroke(focused ? 1.8f : 1f));
                g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Menyeragamkan gaya JComboBox agar sejajar tinggi dan padding-nya dengan CleanTextField. */
    public static <T> JComboBox<T> styleComboBox(JComboBox<T> combo) {
        combo.setFont(UiTheme.FONT_BODY);
        combo.setBackground(UiTheme.BG_CARD);
        combo.setForeground(UiTheme.TEXT_PRIMARY);
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                lbl.setFont(UiTheme.FONT_BODY);
                lbl.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                if (isSelected) {
                    lbl.setBackground(UiTheme.PRIMARY_SOFT);
                    lbl.setForeground(UiTheme.PRIMARY_SOFT_TEXT);
                } else {
                    lbl.setBackground(UiTheme.BG_CARD);
                    lbl.setForeground(UiTheme.TEXT_PRIMARY);
                }
                return lbl;
            }
        });
        Dimension pref = combo.getPreferredSize();
        combo.setPreferredSize(new Dimension(pref.width, UiTheme.CONTROL_HEIGHT));
        return combo;
    }

    /** Membuat label field formulir dengan penanda wajib opsional. */
    public static JLabel fieldLabel(String text, boolean required) {
        JLabel lbl = new JLabel(required ? text + " *" : text);
        lbl.setFont(UiTheme.FONT_LABEL);
        lbl.setForeground(UiTheme.TEXT_PRIMARY);
        return lbl;
    }

    /** Membuat blok label di atas komponen input (+ helper text opsional). */
    public static JPanel formField(String label, boolean required, JComponent input, String helper) {
        JPanel wrap = new JPanel(new BorderLayout(0, 5));
        wrap.setOpaque(false);
        wrap.add(fieldLabel(label, required), BorderLayout.NORTH);
        wrap.add(input, BorderLayout.CENTER);
        if (helper != null && !helper.isEmpty()) {
            JLabel h = new JLabel(helper);
            h.setFont(UiTheme.FONT_CAPTION);
            h.setForeground(UiTheme.TEXT_SECONDARY);
            wrap.add(h, BorderLayout.SOUTH);
        }
        return wrap;
    }

    // ==================== TABEL & BADGE STATUS ====================

    /** JTable bersih dengan baris lega, efek hover, header minimal, dan empty state. */
    public static class CleanTable extends JTable {
        private int hoveredRow = -1;
        private String emptyTitle = "Belum ada data";
        private String emptySubtitle = "Data yang tersedia akan muncul di sini.";

        public CleanTable(DefaultTableModel model) {
            super(model);
            setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setRowHeight(38);
            setFont(UiTheme.FONT_BODY);
            setForeground(UiTheme.TEXT_PRIMARY);
            setBackground(UiTheme.BG_CARD);
            setGridColor(UiTheme.BORDER);
            setShowVerticalLines(false);
            setShowHorizontalLines(true);
            setIntercellSpacing(new Dimension(0, 1));
            setSelectionBackground(UiTheme.SELECTION_BG);
            setSelectionForeground(UiTheme.SELECTION_FG);
            setFillsViewportHeight(true);
            setAutoCreateRowSorter(false);

            JTableHeader header = getTableHeader();
            header.setReorderingAllowed(false);
            header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
            header.setDefaultRenderer(new HeaderRenderer());

            setDefaultRenderer(Object.class, new CleanCellRenderer());

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int row = rowAtPoint(e.getPoint());
                    if (row != hoveredRow) {
                        hoveredRow = row;
                        repaint();
                    }
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) {
                    hoveredRow = -1;
                    repaint();
                }
            });
        }

        public void setEmptyState(String title, String subtitle) {
            this.emptyTitle = title;
            this.emptySubtitle = subtitle;
            repaint();
        }

        public int getHoveredRow() { return hoveredRow; }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0) {
                Graphics2D g2 = UiTheme.prepareGraphics(g);
                try {
                    int cx = getWidth() / 2;
                    int cy = Math.max(70, getHeight() / 2);

                    int circleSize = 44;
                    g2.setColor(UiTheme.BG_MUTED);
                    g2.fill(new Ellipse2D.Double(cx - circleSize / 2.0, cy - 46, circleSize, circleSize));
                    new UiTheme.VectorIcon(UiTheme.IconType.BOOK, 20, UiTheme.TEXT_SECONDARY)
                            .paintIcon(this, g2, cx - 10, cy - 34);

                    g2.setFont(UiTheme.FONT_BODY_BOLD);
                    g2.setColor(UiTheme.TEXT_PRIMARY);
                    FontMetrics fmTitle = g2.getFontMetrics();
                    g2.drawString(emptyTitle, cx - fmTitle.stringWidth(emptyTitle) / 2, cy + 16);

                    if (emptySubtitle != null && !emptySubtitle.isEmpty()) {
                        g2.setFont(UiTheme.FONT_CAPTION);
                        g2.setColor(UiTheme.TEXT_SECONDARY);
                        FontMetrics fmSub = g2.getFontMetrics();
                        g2.drawString(emptySubtitle, cx - fmSub.stringWidth(emptySubtitle) / 2, cy + 36);
                    }
                } finally {
                    g2.dispose();
                }
            }
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, false, false, row, column);
            lbl.setFont(UiTheme.FONT_LABEL);
            lbl.setForeground(UiTheme.TEXT_SECONDARY);
            lbl.setBackground(UiTheme.BG_MUTED);
            lbl.setOpaque(true);
            lbl.setHorizontalAlignment(SwingConstants.LEFT);
            lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER_STRONG),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            return lbl;
        }
    }

    /** Renderer sel tabel default dengan zebra/hover, padding lega, dan tooltip teks panjang. */
    public static class CleanCellRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        public CleanCellRenderer() {
            this(SwingConstants.LEFT);
        }

        public CleanCellRenderer(int alignment) {
            this.alignment = alignment;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            lbl.setFont(UiTheme.FONT_BODY);
            lbl.setHorizontalAlignment(alignment);
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

            applyRowSurface(table, lbl, isSelected, row);
            lbl.setForeground(UiTheme.TEXT_PRIMARY);
            String txt = value == null ? "" : value.toString();
            lbl.setToolTipText(txt.length() > 28 ? txt : null);
            return lbl;
        }
    }

    private static void applyRowSurface(JTable table, JComponent c, boolean isSelected, int row) {
        c.setOpaque(true);
        if (isSelected) {
            c.setBackground(UiTheme.SELECTION_BG);
        } else if (table instanceof CleanTable && ((CleanTable) table).getHoveredRow() == row) {
            c.setBackground(UiTheme.BG_HOVER);
        } else {
            c.setBackground(row % 2 == 1 ? UiTheme.BG_ALT_ROW : UiTheme.BG_CARD);
        }
    }

    /** Renderer pill badge semantik untuk kolom Status, Mode Penawaran, dan Kategori. */
    public static class StatusBadgeRenderer extends DefaultTableCellRenderer {
        private static final Map<String, BadgeStyle> STYLES = new HashMap<>();

        static {
            BadgeStyle success = new BadgeStyle(UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG);
            BadgeStyle info    = new BadgeStyle(UiTheme.INFO_BG, UiTheme.INFO_FG);
            BadgeStyle warn    = new BadgeStyle(UiTheme.WARN_BG, UiTheme.WARN_FG);
            BadgeStyle danger  = new BadgeStyle(UiTheme.DANGER_BG, UiTheme.DANGER_FG);
            BadgeStyle neutral = new BadgeStyle(UiTheme.NEUTRAL_BG, UiTheme.NEUTRAL_FG);

            STYLES.put("tersedia", new BadgeStyle(UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG, "Tersedia"));
            STYLES.put("aktif", new BadgeStyle(UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG, "Aktif"));
            STYLES.put("selesai", new BadgeStyle(UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG, "Selesai"));
            STYLES.put("disetujui", new BadgeStyle(UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG, "Disetujui"));
            STYLES.put("diterima", new BadgeStyle(UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG, "Diterima"));
            STYLES.put("terpenuhi", new BadgeStyle(UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG, "Terpenuhi"));

            STYLES.put("diproses", new BadgeStyle(UiTheme.INFO_BG, UiTheme.INFO_FG, "Diproses"));
            STYLES.put("jual", new BadgeStyle(UiTheme.INFO_BG, UiTheme.INFO_FG, "Jual"));
            STYLES.put("keduanya", new BadgeStyle(UiTheme.INFO_BG, UiTheme.INFO_FG, "Jual & Pinjam"));
            STYLES.put("terjual", new BadgeStyle(UiTheme.INFO_BG, UiTheme.INFO_FG, "Terjual"));

            STYLES.put("menunggu", new BadgeStyle(UiTheme.WARN_BG, UiTheme.WARN_FG, "Menunggu"));
            STYLES.put("menunggu_konfirmasi", new BadgeStyle(UiTheme.WARN_BG, UiTheme.WARN_FG, "Menunggu COD"));
            STYLES.put("dipesan", new BadgeStyle(UiTheme.WARN_BG, UiTheme.WARN_FG, "Dipesan"));
            STYLES.put("dipinjam", new BadgeStyle(UiTheme.WARN_BG, UiTheme.WARN_FG, "Dipinjam"));

            STYLES.put("ditolak", new BadgeStyle(UiTheme.DANGER_BG, UiTheme.DANGER_FG, "Ditolak"));
            STYLES.put("dibatalkan", new BadgeStyle(UiTheme.DANGER_BG, UiTheme.DANGER_FG, "Dibatalkan"));
            STYLES.put("nonaktif", new BadgeStyle(UiTheme.DANGER_BG, UiTheme.DANGER_FG, "Nonaktif"));
            STYLES.put("dihapus", new BadgeStyle(UiTheme.DANGER_BG, UiTheme.DANGER_FG, "Dihapus"));

            STYLES.put("pinjam", new BadgeStyle(UiTheme.NEUTRAL_BG, UiTheme.NEUTRAL_FG, "Pinjam"));
            STYLES.put("umum", new BadgeStyle(neutral.bg, neutral.fg, "UMUM"));
            STYLES.put("mkwk", new BadgeStyle(info.bg, info.fg, "MKWK"));
            STYLES.put("mkwu", new BadgeStyle(warn.bg, warn.fg, "MKWU"));
            STYLES.put("buku", new BadgeStyle(info.bg, info.fg, "Buku"));
            STYLES.put("user", new BadgeStyle(warn.bg, warn.fg, "Pengguna"));
            STYLES.put("pembeli", new BadgeStyle(info.bg, info.fg, "Pembeli"));
            STYLES.put("penjual (pemilik/penawar)", new BadgeStyle(success.bg, success.fg, "Penjual"));
        }

        private Color pillBg = UiTheme.NEUTRAL_BG;
        private Color pillFg = UiTheme.NEUTRAL_FG;
        private String pillText = "";

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String raw = value == null ? "-" : value.toString().trim();
            BadgeStyle style = STYLES.get(raw.toLowerCase());
            if (style != null) {
                pillBg = style.bg;
                pillFg = style.fg;
                pillText = style.label != null ? style.label : raw;
            } else {
                pillBg = UiTheme.NEUTRAL_BG;
                pillFg = UiTheme.NEUTRAL_FG;
                pillText = raw;
            }
            applyRowSurface(table, this, isSelected, row);
            setText("");
            setToolTipText(raw);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                g2.setFont(UiTheme.FONT_BADGE);
                FontMetrics fm = g2.getFontMetrics();
                int padX = 9;
                int pillH = 22;
                int maxW = Math.max(24, getWidth() - 18);
                String text = pillText;
                int pillW = Math.min(maxW, fm.stringWidth(text) + padX * 2);
                int x = 10;
                int y = (getHeight() - pillH) / 2;

                RoundRectangle2D.Double pillShape = new RoundRectangle2D.Double(x, y, pillW, pillH, pillH, pillH);
                g2.setColor(pillBg);
                g2.fill(pillShape);
                g2.setClip(pillShape);
                g2.setColor(pillFg);
                g2.drawString(text, x + padX, y + ((pillH - fm.getHeight()) / 2) + fm.getAscent());
            } finally {
                g2.dispose();
            }
        }
    }

    private static class BadgeStyle {
        final Color bg;
        final Color fg;
        final String label;

        BadgeStyle(Color bg, Color fg) {
            this(bg, fg, null);
        }

        BadgeStyle(Color bg, Color fg, String label) {
            this.bg = bg;
            this.fg = fg;
            this.label = label;
        }
    }

    /** Membungkus JTable dengan JScrollPane bertepi halus. */
    public static JScrollPane wrapTable(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1));
        sp.getViewport().setBackground(UiTheme.BG_CARD);
        sp.setBackground(UiTheme.BG_CARD);
        return sp;
    }

    /** Mengatur lebar kolom tabel secara proporsional / presisi. */
    public static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            if (widths[i] > 0) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
                if (widths[i] <= 64) {
                    table.getColumnModel().getColumn(i).setMaxWidth(widths[i] + 24);
                }
            }
        }
    }

    // ==================== BANNER FEEDBACK INLINE ====================

    /** Banner feedback non-blocking (Sukses, Info, Peringatan, Error) dengan tombol tutup. */
    public static class InlineBanner extends JPanel {
        public enum Kind { SUCCESS, INFO, WARNING, ERROR }

        private final JLabel lblIcon = new JLabel();
        private final javax.swing.JTextArea txtMessage = new javax.swing.JTextArea();
        private final JButton btnClose = new JButton("×");
        private final Timer autoHideTimer;
        private Color bgColor = UiTheme.INFO_SOFT_BG;
        private Color borderColor = UiTheme.BORDER;

        public InlineBanner() {
            setLayout(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 10));
            setVisible(false);

            lblIcon.setVerticalAlignment(SwingConstants.TOP);
            lblIcon.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));

            txtMessage.setFont(UiTheme.FONT_BODY);
            txtMessage.setLineWrap(true);
            txtMessage.setWrapStyleWord(true);
            txtMessage.setEditable(false);
            txtMessage.setFocusable(false);
            txtMessage.setOpaque(false);
            txtMessage.setBorder(null);

            btnClose.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 16));
            btnClose.setBorderPainted(false);
            btnClose.setContentAreaFilled(false);
            btnClose.setFocusPainted(false);
            btnClose.setOpaque(false);
            btnClose.setVerticalAlignment(SwingConstants.TOP);
            btnClose.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnClose.setToolTipText("Tutup pesan");
            btnClose.addActionListener(e -> hideBanner());

            add(lblIcon, BorderLayout.WEST);
            add(txtMessage, BorderLayout.CENTER);
            add(btnClose, BorderLayout.EAST);

            autoHideTimer = new Timer(5000, e -> hideBanner());
            autoHideTimer.setRepeats(false);
        }

        public void showMessage(Kind kind, String message, boolean autoDismiss) {
            autoHideTimer.stop();
            Color fg;
            UiTheme.IconType iconType;
            switch (kind) {
                case SUCCESS:
                    bgColor = UiTheme.PRIMARY_SOFT;
                    borderColor = UiTheme.PRIMARY_BORDER;
                    fg = UiTheme.PRIMARY_SOFT_TEXT;
                    iconType = UiTheme.IconType.CHECK;
                    break;
                case WARNING:
                    bgColor = UiTheme.WARN_BG;
                    borderColor = new Color(0xFDE68A);
                    fg = UiTheme.WARN_FG;
                    iconType = UiTheme.IconType.ALERT;
                    break;
                case ERROR:
                    bgColor = UiTheme.DANGER_SOFT;
                    borderColor = UiTheme.DANGER_BORDER;
                    fg = UiTheme.DANGER_FG;
                    iconType = UiTheme.IconType.ALERT;
                    break;
                case INFO:
                default:
                    bgColor = UiTheme.INFO_SOFT_BG;
                    borderColor = new Color(0xBFDBFE);
                    fg = UiTheme.INFO_FG;
                    iconType = UiTheme.IconType.INFO;
                    break;
            }
            lblIcon.setIcon(new UiTheme.VectorIcon(iconType, 16, fg));
            txtMessage.setForeground(fg);
            txtMessage.setText(message == null ? "" : message);
            btnClose.setForeground(fg);
            setVisible(true);
            revalidate();
            repaint();
            if (autoDismiss) {
                autoHideTimer.start();
            }
        }

        public void hideBanner() {
            autoHideTimer.stop();
            setVisible(false);
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                g2.setColor(bgColor);
                g2.fill(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1,
                        UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1,
                        UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    // ==================== SEGMENTED SUB-TABS ====================

    /** Kontrol pill segmented untuk berpindah sub-tampilan di dalam satu halaman. */
    public static class SegmentedTabs extends JPanel {
        private final java.util.List<SegmentButton> buttons = new java.util.ArrayList<>();

        public SegmentedTabs() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 4, 4));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        }

        public SegmentButton addTab(String label, ActionListener onSelect) {
            SegmentButton btn = new SegmentButton(label);
            btn.addActionListener(e -> {
                setActive(btn);
                if (onSelect != null) onSelect.actionPerformed(e);
            });
            buttons.add(btn);
            add(btn);
            if (buttons.size() == 1) {
                btn.setActive(true);
            }
            return btn;
        }

        public void setActive(SegmentButton target) {
            for (SegmentButton b : buttons) {
                b.setActive(b == target);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                g2.setColor(UiTheme.BG_MUTED);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(),
                        UiTheme.RADIUS_MD, UiTheme.RADIUS_MD));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    public static class SegmentButton extends JButton {
        private boolean active = false;

        public SegmentButton(String text) {
            super(text);
            setFont(UiTheme.FONT_BODY);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 8, d.height);
        }

        public void setActive(boolean active) {
            this.active = active;
            setFont(active ? UiTheme.FONT_BODY_BOLD : UiTheme.FONT_BODY);
            setForeground(active ? UiTheme.TEXT_PRIMARY : UiTheme.TEXT_SECONDARY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UiTheme.prepareGraphics(g);
            try {
                if (active) {
                    g2.setColor(UiTheme.BG_CARD);
                    g2.fill(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1,
                            UiTheme.RADIUS_SM, UiTheme.RADIUS_SM));
                    g2.setColor(UiTheme.BORDER);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1,
                            UiTheme.RADIUS_SM, UiTheme.RADIUS_SM));
                }
                if (isFocusOwner()) {
                    g2.setColor(UiTheme.FOCUS_RING);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2,
                            UiTheme.RADIUS_SM, UiTheme.RADIUS_SM));
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    // ==================== DIALOG MODAL BERSIH ====================

    /** Membuat JDialog modal dengan header judul, tombol ESC tutup, dan footer aksi. */
    public static JDialog createModal(Window owner, String title, String subtitle,
                                      JComponent content, JComponent footerActions, int width) {
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiTheme.BG_CARD);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UiTheme.FONT_TITLE);
        lblTitle.setForeground(UiTheme.TEXT_PRIMARY);
        header.add(lblTitle, BorderLayout.NORTH);

        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel lblSub = new JLabel("<html><body style='width:" + (width - 56) + "px'>"
                    + escapeHtml(subtitle) + "</body></html>");
            lblSub.setFont(UiTheme.FONT_CAPTION);
            lblSub.setForeground(UiTheme.TEXT_SECONDARY);
            header.add(lblSub, BorderLayout.CENTER);
        }

        root.add(header, BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);

        if (footerActions != null) {
            JPanel footerWrap = new JPanel(new BorderLayout());
            footerWrap.setOpaque(false);
            footerWrap.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
            footerWrap.add(footerActions, BorderLayout.EAST);
            root.add(footerWrap, BorderLayout.SOUTH);
        }

        dialog.setContentPane(root);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.pack();
        int targetW = Math.max(width, dialog.getWidth());
        dialog.setSize(targetW, dialog.getHeight());
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(owner);
        return dialog;
    }

    /** Dialog konfirmasi bersih sebelum aksi penting/destruktif. */
    public static boolean confirmAction(Window owner, String title, String message,
                                        String confirmLabel, boolean destructive) {
        final boolean[] confirmed = {false};

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        JLabel lbl = new JLabel("<html><body style='width:340px'>" + escapeHtml(message) + "</body></html>");
        lbl.setFont(UiTheme.FONT_BODY);
        lbl.setForeground(UiTheme.TEXT_SECONDARY);
        body.add(lbl, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        ActionButton btnCancel = new ActionButton("Batal", ButtonVariant.SECONDARY);
        ActionButton btnConfirm = new ActionButton(confirmLabel,
                destructive ? ButtonVariant.DANGER : ButtonVariant.PRIMARY);
        footer.add(btnCancel);
        footer.add(btnConfirm);

        JDialog dialog = createModal(owner, title, null, body, footer, 410);
        dialog.getRootPane().setDefaultButton(btnConfirm);
        btnCancel.addActionListener(e -> dialog.dispose());
        btnConfirm.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        dialog.setVisible(true);
        return confirmed[0];
    }

    /** Membuat komponen avatar lingkaran inisial untuk header sidebar & kartu profil. */
    public static JComponent avatarBadge(String name, int size, Color bg, Color fg) {
        String init = initials(name);
        JPanel badge = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = UiTheme.prepareGraphics(g);
                try {
                    g2.setColor(bg);
                    g2.fill(new Ellipse2D.Double(0, 0, size, size));
                    g2.setColor(fg);
                    g2.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, Math.max(12, size / 3 + 1)));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(init, (size - fm.stringWidth(init)) / 2,
                            ((size - fm.getHeight()) / 2) + fm.getAscent());
                } finally {
                    g2.dispose();
                }
            }
        };
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(size, size));
        badge.setMinimumSize(new Dimension(size, size));
        badge.setMaximumSize(new Dimension(size, size));
        return badge;
    }

    /** Membuat satu baris pasangan key-value untuk kartu detail/profil. */
    public static JPanel detailRow(String key, String value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(9, 0, 9, 0)));

        JLabel k = new JLabel(key);
        k.setFont(UiTheme.FONT_CAPTION);
        k.setForeground(UiTheme.TEXT_SECONDARY);
        k.setPreferredSize(new Dimension(130, 18));

        JLabel v = new JLabel(value == null || value.isEmpty() ? "-" : value);
        v.setFont(UiTheme.FONT_BODY_BOLD);
        v.setForeground(UiTheme.TEXT_PRIMARY);

        row.add(k, BorderLayout.WEST);
        row.add(v, BorderLayout.CENTER);
        return row;
    }

    // ==================== HELPER ====================

    public static String formatTimestamp(String ts) {
        if (ts == null || ts.trim().isEmpty() || "-".equals(ts.trim())) return "-";
        String s = ts.trim();
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return s.length() > 16 ? s.substring(0, 16) : s;
    }

    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "U";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    public static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    /** Wrapper GridBagConstraints sederhana agar layout form rapi tanpa boilerplate. */
    public static GridBagConstraints gbc(int x, int y, int w, double wx, Insets insets) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.gridy = y;
        g.gridwidth = w;
        g.weightx = wx;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;
        g.insets = insets;
        return g;
    }

    /** Menambahkan jarak vertikal tetap di BoxLayout. */
    public static Component vGap(int height) {
        return Box.createRigidArea(new Dimension(0, height));
    }

    /** Menghapus Border standar untuk panel transparan dengan padding tertentu. */
    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    /** Mengatur aksi default button secara aman di root pane. */
    public static void setDefaultButton(JDialog d, AbstractButton b) {
        if (b instanceof JButton) d.getRootPane().setDefaultButton((JButton) b);
    }
}
