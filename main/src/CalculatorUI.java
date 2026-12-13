import java.awt.*;
import java.awt.event.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.text.*;

public class CalculatorUI extends JFrame {
    private final SimpleCalc calc = new SimpleCalc();
    private final JTextField inputField = new JTextField();
    private final JLabel statusLabel = new JLabel("Введите выражение и нажмите Enter");
    private final DefaultListModel<String> historyModel = new DefaultListModel<>();
    private final JList<String> historyList = new JList<>(historyModel);
    private final DefaultListModel<String> varsModel = new DefaultListModel<>();
    private final JList<String> varsList = new JList<>(varsModel);
    private final Highlighter.HighlightPainter errorPainter = new DefaultHighlighter.DefaultHighlightPainter(
            new Color(255, 160, 160));

    public CalculatorUI() {
        setTitle("Умный калькулятор");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(850, 500);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        inputField.setFont(new Font("Consolas", Font.PLAIN, 20));
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        statusLabel.setForeground(new Color(0, 120, 0));

        JButton calcBtn = new JButton("=");
        calcBtn.setFont(new Font("SansSerif", Font.BOLD, 20));
        calcBtn.addActionListener(e -> evaluateInput());
        inputField.addActionListener(e -> evaluateInput());

        topPanel.add(inputField, BorderLayout.CENTER);
        topPanel.add(calcBtn, BorderLayout.EAST);
        topPanel.add(statusLabel, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 0));

        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JRadioButton radBtn = new JRadioButton("RAD", true);
        JRadioButton degBtn = new JRadioButton("DEG");
        ButtonGroup bg = new ButtonGroup();
        bg.add(radBtn);
        bg.add(degBtn);
        radBtn.addActionListener(e -> calc.setDegrees(false));
        degBtn.addActionListener(e -> calc.setDegrees(true));
        modePanel.add(radBtn);
        modePanel.add(degBtn);
        centerPanel.add(modePanel, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(7, 5, 5, 5));
        String[] buttons = {
                "MC", "MR", "M+", "(", ")",
                "sin", "cos", "tan", "sqrt", "^",
                "ln", "log", "exp", "abs", "/",
                "round", "floor", "ceil", "pi", "e",
                "7", "8", "9", "x", "*",
                "4", "5", "6", "y", "-",
                "1", "2", "3", "0", "="
        };

        for (String text : buttons) {
            JButton btn = new JButton(text);
            btn.setFont(new Font("SansSerif", Font.PLAIN, 15));
            btn.addActionListener(e -> handleButtonClick(text));
            grid.add(btn);
        }
        JButton clearBtn = new JButton("C (Очистить)");
        clearBtn.addActionListener(e -> {
            inputField.setText("");
            inputField.getHighlighter().removeAllHighlights();
            statusLabel.setText("Очищено");
        });
        centerPanel.add(grid, BorderLayout.CENTER);
        centerPanel.add(clearBtn, BorderLayout.SOUTH);
        add(centerPanel, BorderLayout.CENTER);
        JPanel rightPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        rightPanel.setPreferredSize(new Dimension(260, 0));
        rightPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 10));

        JPanel histPanel = new JPanel(new BorderLayout());
        histPanel.setBorder(BorderFactory.createTitledBorder("История (клик — подставить)"));
        historyList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                String selected = historyList.getSelectedValue();
                if (selected != null && selected.contains("=")) {
                    inputField.setText(selected.substring(0, selected.lastIndexOf("=")).trim());
                    inputField.requestFocus();
                }
            }
        });
        histPanel.add(new JScrollPane(historyList), BorderLayout.CENTER);

        JPanel varPanel = new JPanel(new BorderLayout());
        varPanel.setBorder(BorderFactory.createTitledBorder("Переменные"));
        varsList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                String selected = varsList.getSelectedValue();
                if (selected != null && selected.contains("=")) {
                    insertText(selected.split("=")[0].trim());
                }
            }
        });
        JButton delVarBtn = new JButton("Удалить переменную");
        delVarBtn.addActionListener(e -> {
            String selected = varsList.getSelectedValue();
            if (selected != null && selected.contains("=")) {
                String varName = selected.split("=")[0].trim();
                calc.removeVariable(varName);
                refreshLists();
            }
        });
        varPanel.add(new JScrollPane(varsList), BorderLayout.CENTER);
        varPanel.add(delVarBtn, BorderLayout.SOUTH);

        rightPanel.add(histPanel);
        rightPanel.add(varPanel);
        add(rightPanel, BorderLayout.EAST);

        refreshLists();
    }

    private void handleButtonClick(String text) {
        switch (text) {
            case "MC":
                calc.memoryClear();
                statusLabel.setText("Память очищена");
                break;
            case "MR":
                insertText(SimpleCalc.formatNumber(calc.memoryRecall()).replace(" ", ""));
                break;
            case "M+":
                try {
                    calc.memoryAdd(calc.calculate(inputField.getText()));
                    statusLabel
                            .setText("Добавлено в память (M = " + SimpleCalc.formatNumber(calc.memoryRecall()) + ")");
                } catch (SimpleCalc.CalcException ex) {
                    showError(ex);
                }
                break;
            case "sin":
            case "cos":
            case "tan":
            case "sqrt":
            case "ln":
            case "log":
            case "exp":
            case "abs":
            case "round":
            case "floor":
            case "ceil":

                insertText(text + "(");
                break;
            default:
                insertText(text);
        }
    }

    private void insertText(String str) {
        int pos = inputField.getCaretPosition();
        String current = inputField.getText();
        inputField.setText(current.substring(0, pos) + str + current.substring(pos));
        inputField.setCaretPosition(pos + str.length());
        inputField.requestFocus();
    }

    private void evaluateInput() {
        inputField.getHighlighter().removeAllHighlights();
        try {
            String result = calc.evaluateFormatted(inputField.getText());
            statusLabel.setForeground(new Color(0, 120, 0));
            statusLabel.setText("Ответ: " + result);
            refreshLists();
        } catch (SimpleCalc.CalcException ex) {
            showError(ex);
        }
    }

    private void showError(SimpleCalc.CalcException ex) {
        statusLabel.setForeground(Color.RED);
        statusLabel.setText("Ошибка: " + ex.getMessage());
        int pos = ex.getPosition();
        String text = inputField.getText();
        if (pos >= 0 && pos < text.length()) {
            try {
                inputField.getHighlighter().addHighlight(pos, pos + 1, errorPainter);
            } catch (BadLocationException ignored) {
            }
        }
        inputField.requestFocus();
    }

    private void refreshLists() {
        historyModel.clear();
        for (String h : calc.getHistory())
            historyModel.addElement(h);
        varsModel.clear();
        for (Map.Entry<String, Double> entry : calc.getVariables().entrySet()) {
            varsModel.addElement(entry.getKey() + " = " + SimpleCalc.formatNumber(entry.getValue()));
        }
    }
}
