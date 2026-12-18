import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.DecimalFormat;

public class CustomCalculator extends JFrame {

    // --- لوحة ألوان لورد الغوامض (فيكتوري، ذهبي عتيق، ضباب رمادي) ---
    // --- لوحة ألوان أكثر شفافية لإظهار الصورة بوضوح ---
    private static final Color GOLD_BORDER = new Color(198, 162, 85);        // ذهبي عتيق
    private static final Color GOLD_SOFT   = new Color(224, 194, 122);       // ذهبي فاتح
    private static final Color BG_OVERLAY      = new Color(10, 12, 20, 65);     // كانت 155 -> خففناها لتظهر الصورة
    private static final Color DISPLAY_BG      = new Color(18, 20, 32, 130);    // كانت 200
    private static final Color HISTORY_BG      = new Color(14, 15, 24, 125);    // كانت 195
    private static final Color BTN_NUM         = new Color(28, 32, 48, 120);    // كانت 195 -> الأزرار أصبحت زجاجية أكثر
    private static final Color BTN_NUM_HOVER   = new Color(56, 62, 86, 180);
    private static final Color BTN_OP          = new Color(145, 43, 52, 145);   // كانت 210
    private static final Color BTN_OP_HOVER    = new Color(180, 58, 68, 200);
    private static final Color BTN_EQ          = new Color(184, 145, 62, 165);  // كانت 225
    private static final Color BTN_EQ_HOVER    = new Color(212, 172, 84, 215);
    private static final Color BTN_CLEAR       = new Color(75, 40, 62, 145);    // كانت 215
    private static final Color BTN_CLEAR_HOVER = new Color(102, 54, 84, 200);
    private static final Color TEXT_LIGHT = new Color(238, 232, 213);        // أبيض عاجي
    private static final Color TEXT_DARK = new Color(18, 18, 24);
    private static final Color TEXT_MUTED = new Color(188, 180, 165);

    // --- مكونات الواجهة ---
    private JTextField displayField;
    private JLabel expressionLabel;
    private DefaultListModel<String> historyModel;
    private JList<String> historyList;

    // --- حالة الآلة الحاسبة ---
    private double firstOperand = 0;
    private String currentOperator = "";
    private boolean startNewNumber = true;
    private final DecimalFormat df = new DecimalFormat("0.##########");

    public CustomCalculator() {
        setTitle("Lord of the Mysteries - Custom Calculator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        // حجم طولي متناسب مع أبعاد الصورة (736 × 1310)
        setSize(460, 740);
        setMinimumSize(new Dimension(400, 640));
        setLocationRelativeTo(null);

        // الحاوية الرئيسية مع الخلفية المخصصة
        BackgroundPanel root = new BackgroundPanel("lotm_bg.jpg");
        root.setLayout(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        setContentPane(root);

        // --- الأعلى: الشعار والشاشة ---
        JPanel topWrapper = new JPanel(new BorderLayout(0, 6));
        topWrapper.setOpaque(false);

        JLabel mottoLabel = new JLabel("THE FOOL  •  ABOVE THE GRAY FOG");
        mottoLabel.setFont(new Font("Georgia", Font.BOLD, 12));
        mottoLabel.setForeground(GOLD_SOFT);
        mottoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        mottoLabel.setBorder(new EmptyBorder(0, 0, 4, 0));

        JPanel displayPanel = new JPanel(new BorderLayout(4, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(DISPLAY_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(GOLD_BORDER);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 14, 14));
                g2.dispose();
            }
        };
        displayPanel.setOpaque(false);
        displayPanel.setBorder(new EmptyBorder(12, 16, 12, 16));

        expressionLabel = new JLabel(" ");
        expressionLabel.setFont(new Font("Georgia", Font.ITALIC, 14));
        expressionLabel.setForeground(TEXT_MUTED);
        expressionLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        displayField = new JTextField("0");
        displayField.setFont(new Font("Georgia", Font.BOLD, 34));
        displayField.setForeground(GOLD_SOFT);
        displayField.setOpaque(false);
        displayField.setBorder(null);
        displayField.setHorizontalAlignment(SwingConstants.RIGHT);
        displayField.setEditable(false);

        displayPanel.add(expressionLabel, BorderLayout.NORTH);
        displayPanel.add(displayField, BorderLayout.CENTER);

        topWrapper.add(mottoLabel, BorderLayout.NORTH);
        topWrapper.add(displayPanel, BorderLayout.CENTER);
        root.add(topWrapper, BorderLayout.NORTH);

        // --- الوسط: شبكة الأزرار ---
        JPanel buttonsPanel = new JPanel(new GridLayout(5, 4, 9, 9));
        buttonsPanel.setOpaque(false);

        String[] buttons = {
                "C", "⌫", "%", "/",
                "7", "8", "9", "*",
                "4", "5", "6", "-",
                "1", "2", "3", "+",
                "±", "0", ".", "="
        };

        for (String text : buttons) {
            AnimatedButton btn = createStyledButton(text);
            btn.addActionListener(e -> handleButtonClick(text));
            buttonsPanel.add(btn);
        }

        root.add(buttonsPanel, BorderLayout.CENTER);

        // --- الأسفل: لوحة السجل (Chronicle / History) ---
        JPanel historyPanel = new JPanel(new BorderLayout(0, 6)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(HISTORY_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(new Color(198, 162, 85, 140));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 14, 14));
                g2.dispose();
            }
        };
        historyPanel.setOpaque(false);
        historyPanel.setPreferredSize(new Dimension(0, 140));
        historyPanel.setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel historyHeader = new JPanel(new BorderLayout());
        historyHeader.setOpaque(false);

        JLabel historyTitle = new JLabel("Chronicle (History)");
        historyTitle.setFont(new Font("Georgia", Font.BOLD, 13));
        historyTitle.setForeground(GOLD_SOFT);

        JButton clearHistoryBtn = new JButton("Clear");
        clearHistoryBtn.setFont(new Font("Georgia", Font.PLAIN, 11));
        clearHistoryBtn.setForeground(new Color(220, 120, 130));
        clearHistoryBtn.setContentAreaFilled(false);
        clearHistoryBtn.setBorderPainted(false);
        clearHistoryBtn.setFocusPainted(false);
        clearHistoryBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        clearHistoryBtn.addActionListener(e -> historyModel.clear());

        historyHeader.add(historyTitle, BorderLayout.WEST);
        historyHeader.add(clearHistoryBtn, BorderLayout.EAST);

        historyModel = new DefaultListModel<>();
        historyList = new JList<>(historyModel);
        historyList.setOpaque(false);
        historyList.setBackground(new Color(0, 0, 0, 0));
        historyList.setForeground(TEXT_LIGHT);
        historyList.setFont(new Font("Consolas", Font.PLAIN, 13));
        historyList.setSelectionBackground(new Color(198, 162, 85, 80));
        historyList.setSelectionForeground(GOLD_SOFT);

        historyList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String selected = historyList.getSelectedValue();
                    if (selected != null && selected.contains("=")) {
                        String result = selected.substring(selected.indexOf("=") + 1).trim();
                        displayField.setText(result);
                        startNewNumber = true;
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(historyList);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);

        historyPanel.add(historyHeader, BorderLayout.NORTH);
        historyPanel.add(scrollPane, BorderLayout.CENTER);
        root.add(historyPanel, BorderLayout.SOUTH);
    }

    private AnimatedButton createStyledButton(String text) {
        if (text.equals("=")) {
            return new AnimatedButton(text, BTN_EQ, BTN_EQ_HOVER, TEXT_DARK, GOLD_SOFT);
        } else if (text.equals("C") || text.equals("⌫")) {
            return new AnimatedButton(text, BTN_CLEAR, BTN_CLEAR_HOVER, TEXT_LIGHT, new Color(160, 100, 130));
        } else if ("/*-+%".contains(text)) {
            return new AnimatedButton(text, BTN_OP, BTN_OP_HOVER, TEXT_LIGHT, GOLD_BORDER);
        } else {
            return new AnimatedButton(text, BTN_NUM, BTN_NUM_HOVER, TEXT_LIGHT, new Color(198, 162, 85, 90));
        }
    }

    private void handleButtonClick(String cmd) {
        switch (cmd) {
            case "C":
                displayField.setText("0");
                expressionLabel.setText(" ");
                firstOperand = 0;
                currentOperator = "";
                startNewNumber = true;
                break;

            case "⌫":
                String current = displayField.getText();
                if (!startNewNumber && current.length() > 1) {
                    displayField.setText(current.substring(0, current.length() - 1));
                } else {
                    displayField.setText("0");
                    startNewNumber = true;
                }
                break;

            case "±":
                double val = parseDisplay();
                if (val != 0) displayField.setText(df.format(-val));
                break;

            case "%":
                displayField.setText(df.format(parseDisplay() / 100.0));
                startNewNumber = true;
                break;

            case ".":
                if (startNewNumber) {
                    displayField.setText("0.");
                    startNewNumber = false;
                } else if (!displayField.getText().contains(".")) {
                    displayField.setText(displayField.getText() + ".");
                }
                break;

            case "+": case "-": case "*": case "/":
                if (!currentOperator.isEmpty() && !startNewNumber) calculate();
                firstOperand = parseDisplay();
                currentOperator = cmd;
                expressionLabel.setText(df.format(firstOperand) + " " + cmd);
                startNewNumber = true;
                break;

            case "=":
                if (!currentOperator.isEmpty()) {
                    calculate();
                    currentOperator = "";
                }
                break;

            default:
                if (startNewNumber || displayField.getText().equals("0")) {
                    displayField.setText(cmd);
                    startNewNumber = false;
                } else {
                    displayField.setText(displayField.getText() + cmd);
                }
                break;
        }
    }

    private void calculate() {
        double secondOperand = parseDisplay();
        double result = 0;

        switch (currentOperator) {
            case "+": result = firstOperand + secondOperand; break;
            case "-": result = firstOperand - secondOperand; break;
            case "*": result = firstOperand * secondOperand; break;
            case "/":
                if (secondOperand == 0) {
                    displayField.setText("Error");
                    expressionLabel.setText("Cannot divide by 0");
                    currentOperator = "";
                    startNewNumber = true;
                    return;
                }
                result = firstOperand / secondOperand;
                break;
        }

        String formattedResult = df.format(result);
        String entry = df.format(firstOperand) + " " + currentOperator + " " + df.format(secondOperand) + " = " + formattedResult;
        expressionLabel.setText(entry);
        displayField.setText(formattedResult);
        historyModel.add(0, entry);
        startNewNumber = true;
    }

    private double parseDisplay() {
        try {
            return Double.parseDouble(displayField.getText());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // --- لوحة الخلفية (تحمل الصورة lotm_bg.jpg أو ترسم ضباباً فيكتورياً كبديل) ---
    private static class BackgroundPanel extends JPanel {
        private BufferedImage bgImage;

        public BackgroundPanel(String imagePath) {
            try {
                File file = new File(imagePath);
                if (file.exists()) {
                    bgImage = ImageIO.read(file);
                }
            } catch (Exception ignored) {}
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            if (bgImage != null) {
                double scale = Math.max((double) w / bgImage.getWidth(), (double) h / bgImage.getHeight());
                int imgW = (int) (bgImage.getWidth() * scale);
                int imgH = (int) (bgImage.getHeight() * scale);
                g2.drawImage(bgImage, (w - imgW) / 2, (h - imgH) / 2, imgW, imgH, null);
                g2.setColor(BG_OVERLAY);
                g2.fillRect(0, 0, w, h);
            } else {
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(22, 24, 38),
                        w, h, new Color(46, 36, 48)
                );
                g2.setPaint(gp);
                g2.fillRect(0, 0, w, h);

                RadialGradientPaint fog = new RadialGradientPaint(
                        w / 2f, h / 2f, Math.max(w, h) * 0.55f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(198, 162, 85, 45), new Color(10, 10, 16, 0)}
                );
                g2.setPaint(fog);
                g2.fillRect(0, 0, w, h);
            }

            g2.dispose();
        }
    }

    // --- زر مخصص الرسم مع إطار ذهبي وتأثير تصغير متحرك ---
    private static class AnimatedButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private final Color borderColor;
        private boolean isHovered = false;
        private float scale = 1.0f;
        private Timer animTimer;

        public AnimatedButton(String text, Color baseColor, Color hoverColor, Color textColor, Color borderColor) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.borderColor = borderColor;
            setForeground(textColor);
            setFont(new Font("Georgia", Font.BOLD, 18));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { isHovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { isHovered = false; animateScale(1.0f); }
                @Override public void mousePressed(MouseEvent e) { animateScale(0.92f); }
                @Override public void mouseReleased(MouseEvent e) { animateScale(1.0f); }
            });
        }

        private void animateScale(float target) {
            if (animTimer != null && animTimer.isRunning()) animTimer.stop();
            animTimer = new Timer(10, e -> {
                float diff = target - scale;
                if (Math.abs(diff) < 0.01f) {
                    scale = target;
                    ((Timer) e.getSource()).stop();
                } else {
                    scale += diff * 0.35f;
                }
                repaint();
            });
            animTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.translate(w / 2, h / 2);
            g2.scale(scale, scale);
            g2.translate(-w / 2, -h / 2);

            g2.setColor(isHovered ? hoverColor : baseColor);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 14, 14));

            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1.0f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 14, 14));

            FontMetrics fm = g2.getFontMetrics();
            int textX = (w - fm.stringWidth(getText())) / 2;
            int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(getForeground());
            g2.drawString(getText(), textX, textY);

            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CustomCalculator calc = new CustomCalculator();
            calc.setVisible(true);
        });
    }
}