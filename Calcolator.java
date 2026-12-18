import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

public class Calculator extends JFrame {

    private static final Color BG        = new Color(0x1E1F26);
    private static final Color DISPLAY   = new Color(0x2B2D38);
    private static final Color NUM_BTN   = new Color(0x3A3D4D);
    private static final Color OP_BTN    = new Color(0xFF9F43);
    private static final Color FUNC_BTN  = new Color(0x6C7293);
    private static final Color EQ_BTN    = new Color(0x1DD1A1);
    private static final Font  BIG_FONT  = new Font("SansSerif", Font.BOLD, 38);
    private static final Font  BTN_FONT  = new Font("SansSerif", Font.BOLD, 22);

    private final JTextField display = new JTextField("0");
    private final JLabel expression = new JLabel(" ");
    private final JTextArea history = new JTextArea();

    private double accumulator = 0;
    private String pendingOp = null;
    private boolean newNumber = true;

    public Calculator() {
        super("Calculator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(10, 10));
        add(buildLeftPanel(), BorderLayout.CENTER);
        add(buildHistoryPanel(), BorderLayout.EAST);
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setSize(560, 560);
        setMinimumSize(new Dimension(520, 520));
        setLocationRelativeTo(null);
    }

    private JPanel buildLeftPanel() {
        JPanel left = new JPanel(new BorderLayout(8, 8));
        left.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(DISPLAY);
        top.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        expression.setForeground(new Color(0x9AA0B8));
        expression.setFont(new Font("SansSerif", Font.PLAIN, 16));
        expression.setHorizontalAlignment(SwingConstants.RIGHT);

        display.setEditable(false);
        display.setFont(BIG_FONT);
        display.setForeground(Color.WHITE);
        display.setBackground(DISPLAY);
        display.setBorder(null);
        display.setHorizontalAlignment(SwingConstants.RIGHT);

        top.add(expression, BorderLayout.NORTH);
        top.add(display, BorderLayout.CENTER);
        left.add(top, BorderLayout.NORTH);

        String[][] labels = {
            {"C", "\u232B", "%", "\u00F7"},
            {"7", "8", "9", "\u00D7"},
            {"4", "5", "6", "-"},
            {"1", "2", "3", "+"},
            {"\u00B1", "0", ".", "="}
        };
        JPanel grid = new JPanel(new GridLayout(5, 4, 8, 8));
        grid.setOpaque(false);
        for (String[] row : labels) {
            for (String text : row) {
                AnimatedButton b = new AnimatedButton(text, colorFor(text));
                b.addActionListener(e -> handle(text));
                grid.add(b);
            }
        }
        left.add(grid, BorderLayout.CENTER);
        return left;
    }

    private JPanel buildHistoryPanel() {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(170, 0));

        JLabel title = new JLabel("History");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));

        history.setEditable(false);
        history.setBackground(DISPLAY);
        history.setForeground(new Color(0xD0D3E0));
        history.setFont(new Font("Monospaced", Font.PLAIN, 13));
        history.setMargin(new Insets(6, 6, 6, 6));
        JScrollPane scroll = new JScrollPane(history);
        scroll.setBorder(null);

        AnimatedButton clear = new AnimatedButton("Clear history", FUNC_BTN);
        clear.setFont(new Font("SansSerif", Font.BOLD, 13));
        clear.setPreferredSize(new Dimension(0, 34));
        clear.addActionListener(e -> history.setText(""));

        p.add(title, BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);
        p.add(clear, BorderLayout.SOUTH);
        return p;
    }

    private Color colorFor(String t) {
        switch (t) {
            case "\u00F7": case "\u00D7": case "-": case "+": return OP_BTN;
            case "=": return EQ_BTN;
            case "C": case "\u232B": case "%": case "\u00B1": return FUNC_BTN;
            default: return NUM_BTN;
        }
    }

    private void handle(String t) {
        switch (t) {
            case "C":
                accumulator = 0; pendingOp = null; newNumber = true;
                display.setText("0"); expression.setText(" ");
                break;
            case "\u232B":
                if (!newNumber) {
                    String s = display.getText();
                    s = s.length() > 1 ? s.substring(0, s.length() - 1) : "0";
                    if (s.equals("-")) s = "0";
                    display.setText(s);
                    if (s.equals("0")) newNumber = true;
                }
                break;
            case "\u00B1":
                if (!display.getText().equals("0") && !display.getText().equals("Error")) {
                    display.setText(display.getText().startsWith("-")
                            ? display.getText().substring(1) : "-" + display.getText());
                }
                break;
            case "%":
                if (isNumeric()) display.setText(format(current() / 100));
                newNumber = true;
                break;
            case ".":
                if (newNumber) { display.setText("0."); newNumber = false; }
                else if (!display.getText().contains(".")) display.setText(display.getText() + ".");
                break;
            case "=":
                if (pendingOp != null && isNumeric()) {
                    double b = current();
                    double r = compute(accumulator, b, pendingOp);
                    String line = format(accumulator) + " " + pendingOp + " " + format(b) + " = " + resultText(r);
                    history.append(line + "\n");
                    expression.setText(format(accumulator) + " " + pendingOp + " " + format(b) + " =");
                    display.setText(resultText(r));
                    pendingOp = null; newNumber = true;
                }
                break;
            case "+": case "-": case "\u00D7": case "\u00F7":
                if (!isNumeric()) break;
                if (pendingOp != null && !newNumber) {
                    accumulator = compute(accumulator, current(), pendingOp);
                    display.setText(resultText(accumulator));
                    if (!isNumeric()) { pendingOp = null; newNumber = true; break; }
                } else {
                    accumulator = current();
                }
                pendingOp = t;
                expression.setText(format(accumulator) + " " + t);
                newNumber = true;
                break;
            default:
                if (newNumber || display.getText().equals("0") || display.getText().equals("Error")) {
                    display.setText(t);
                } else {
                    display.setText(display.getText() + t);
                }
                newNumber = false;
        }
    }

    private boolean isNumeric() { return !display.getText().equals("Error"); }
    private double current() { return Double.parseDouble(display.getText()); }

    private double compute(double a, double b, String op) {
        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "\u00D7": return a * b;
            case "\u00F7": return b == 0 ? Double.NaN : a / b;
            default: return b;
        }
    }

    private String resultText(double r) {
        return (Double.isNaN(r) || Double.isInfinite(r)) ? "Error" : format(r);
    }

    private String format(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
        String s = String.format("%.10f", d);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    // Custom animated button
    static class AnimatedButton extends JButton {
        private final Color base;
        private float flash = 0f;
        private final Timer timer;
        private boolean hover = false;

        AnimatedButton(String text, Color base) {
            super(text);
            this.base = base;
            setFont(BTN_FONT);
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            timer = new Timer(15, e -> {
                flash -= 0.08f;
                if (flash <= 0) { flash = 0; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            addActionListener(e -> { flash = 1f; timer.restart(); });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = blend(base, Color.WHITE, flash * 0.45f + (hover ? 0.12f : 0f));
            float shrink = flash * 4f;
            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Float(shrink, shrink,
                    getWidth() - 2 * shrink, getHeight() - 2 * shrink, 18, 18));
            g2.dispose();
            super.paintComponent(g);
        }

        private static Color blend(Color a, Color b, float t) {
            t = Math.max(0f, Math.min(1f, t));
            return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Calculator().setVisible(true));
    }
}
