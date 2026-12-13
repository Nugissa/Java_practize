import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SimpleCalc {

    public static class CalcException extends Exception {
        private final int position;

        public CalcException(String message, int position) {
            super(message + " в позиции " + position);
            this.position = position;
        }

        public int getPosition() {
            return position;
        }
    }

    public enum TokenType {
        NUMBER, IDENTIFIER, PLUS, MINUS, MUL, DIV, POW, LPAREN, RPAREN, EQUALS, EOF
    }

    public static class Token {
        public final TokenType type;
        public final String text;
        public final int position;

        public Token(TokenType type, String text, int position) {
            this.type = type;
            this.text = text;
            this.position = position;
        }
    }

    public static List<Token> tokenize(String input) throws CalcException {
        List<Token> tokens = new ArrayList<>();
        int pos = 0;
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (Character.isWhitespace(c)) {
                pos++;
                continue;
            }
            if (Character.isDigit(c) || c == '.') {
                int start = pos;
                boolean hasDot = false;
                while (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
                    if (input.charAt(pos) == '.') {
                        if (hasDot)
                            throw new CalcException("Лишняя точка в числе", pos);
                        hasDot = true;
                    }
                    pos++;
                }
                if (input.substring(start, pos).equals(".")) {
                    throw new CalcException("Ожидалась цифра", start);
                }
                tokens.add(new Token(TokenType.NUMBER, input.substring(start, pos), start));
                continue;
            }
            if (Character.isLetter(c)) {
                int start = pos;
                while (pos < input.length()
                        && (Character.isLetterOrDigit(input.charAt(pos)) || input.charAt(pos) == '_')) {
                    pos++;
                }
                tokens.add(new Token(TokenType.IDENTIFIER, input.substring(start, pos), start));
                continue;
            }
            switch (c) {
                case '+':
                    tokens.add(new Token(TokenType.PLUS, "+", pos++));
                    break;
                case '-':
                    tokens.add(new Token(TokenType.MINUS, "-", pos++));
                    break;
                case '*':
                    tokens.add(new Token(TokenType.MUL, "*", pos++));
                    break;
                case '/':
                    tokens.add(new Token(TokenType.DIV, "/", pos++));
                    break;
                case '^':
                    tokens.add(new Token(TokenType.POW, "^", pos++));
                    break;
                case '(':
                    tokens.add(new Token(TokenType.LPAREN, "(", pos++));
                    break;
                case ')':
                    tokens.add(new Token(TokenType.RPAREN, ")", pos++));
                    break;
                case '=':
                    tokens.add(new Token(TokenType.EQUALS, "=", pos++));
                    break;
                default:
                    throw new CalcException("Неизвестный символ '" + c + "'", pos);
            }
        }
        tokens.add(new Token(TokenType.EOF, "", pos));
        return tokens;
    }

    public static class Parser {
        private final List<Token> tokens;
        private final Map<String, Double> variables;
        private final boolean isDegrees;
        private int current = 0;

        public Parser(List<Token> tokens, Map<String, Double> variables, boolean isDegrees) {
            this.tokens = tokens;
            this.variables = variables;
            this.isDegrees = isDegrees;
        }

        public double parse() throws CalcException {
            double result = parseExpression();
            if (peek().type != TokenType.EOF) {
                throw new CalcException("Неожиданный символ '" + peek().text + "'", peek().position);
            }
            return result;
        }

        private double parseExpression() throws CalcException {
            double left = parseTerm();
            while (match(TokenType.PLUS, TokenType.MINUS)) {
                Token op = previous();
                double right = parseTerm();
                left = (op.type == TokenType.PLUS) ? left + right : left - right;
                checkOverflow(left, op.position);
            }
            return left;
        }

        private double parseTerm() throws CalcException {
            double left = parseUnary();
            while (match(TokenType.MUL, TokenType.DIV)) {
                Token op = previous();
                double right = parseUnary();
                if (op.type == TokenType.MUL) {
                    left *= right;
                } else {
                    if (right == 0)
                        throw new CalcException("Деление на ноль", op.position);
                    left /= right;
                }
                checkOverflow(left, op.position);
            }
            return left;
        }

        // Степень (^) теперь стоит ВЫШЕ унарного минуса по приоритету и остаётся
        // правоассоциативной
        private double parsePower() throws CalcException {
            double base = parsePrimary();
            if (match(TokenType.POW)) {
                Token op = previous();
                double exponent = parseUnary();
                double res = Math.pow(base, exponent);
                if (Double.isNaN(res))
                    throw new CalcException("Недопустимая степень", op.position);
                checkOverflow(res, op.position);
                return res;
            }
            return base;
        }

        // Унарный минус (-5, -(2+3), -2^2 -> -(2^2))
        private double parseUnary() throws CalcException {
            if (match(TokenType.MINUS))
                return -parseUnary();
            if (match(TokenType.PLUS))
                return parseUnary();
            return parsePower();
        }

        private double parsePrimary() throws CalcException {
            if (match(TokenType.NUMBER)) {
                return Double.parseDouble(previous().text);
            }
            if (match(TokenType.LPAREN)) {
                double expr = parseExpression();
                if (!match(TokenType.RPAREN)) {
                    throw new CalcException("Ожидалась закрывающая скобка", peek().position);
                }
                return expr;
            }
            if (match(TokenType.IDENTIFIER)) {
                Token id = previous();
                String name = id.text;
                if (match(TokenType.LPAREN)) {
                    double arg = parseExpression();
                    if (!match(TokenType.RPAREN)) {
                        throw new CalcException("Ожидалась закрывающая скобка для " + name, peek().position);
                    }
                    return applyFunction(name, arg, id.position);
                }
                if (name.equals("pi"))
                    return Math.PI;
                if (name.equals("e"))
                    return Math.E;
                if (variables.containsKey(name)) {
                    return variables.get(name);
                }
                throw new CalcException("Неизвестная переменная или функция '" + name + "'", id.position);
            }
            throw new CalcException("Ожидалось число, переменная или '('", peek().position);
        }

        private double applyFunction(String name, double arg, int pos) throws CalcException {
            double rad = isDegrees ? Math.toRadians(arg) : arg;
            double res;
            switch (name) {
                case "sqrt":
                    if (arg < 0)
                        throw new CalcException("Корень из отрицательного числа", pos);
                    res = Math.sqrt(arg);
                    break;
                case "abs":
                    res = Math.abs(arg);
                    break;
                case "sin":
                    res = Math.sin(rad);
                    break;
                case "cos":
                    res = Math.cos(rad);
                    break;
                case "tan":
                    if (isDegrees && Math.abs(arg % 180) == 90) {
                        throw new CalcException("Тангенс не определён для " + arg + "°", pos);
                    }
                    res = Math.tan(rad);
                    break;
                case "ln":
                    if (arg <= 0)
                        throw new CalcException("Логарифм только для чисел > 0", pos);
                    res = Math.log(arg);
                    break;
                case "log":
                    if (arg <= 0)
                        throw new CalcException("Логарифм только для чисел > 0", pos);
                    res = Math.log10(arg);
                    break;
                case "exp":
                    res = Math.exp(arg);
                    break;
                case "round":
                    res = Math.round(arg);
                    break;
                case "floor":
                    res = Math.floor(arg);
                    break;
                case "ceil":
                    res = Math.ceil(arg);
                    break;
                default:
                    throw new CalcException("Неизвестная функция '" + name + "'", pos);
            }
            checkOverflow(res, pos);
            return res;
        }

        private void checkOverflow(double val, int pos) throws CalcException {
            if (Double.isInfinite(val) || Double.isNaN(val)) {
                throw new CalcException("Переполнение числа", pos);
            }
        }

        private boolean match(TokenType... types) {
            for (TokenType type : types) {
                if (peek().type == type) {
                    current++;
                    return true;
                }
            }
            return false;
        }

        private Token peek() {
            return tokens.get(current);
        }

        private Token previous() {
            return tokens.get(current - 1);
        }
    }

    private final Map<String, Double> variables = new HashMap<>();
    private boolean isDegrees = false;
    private double memory = 0.0;
    private final List<String> history = new ArrayList<>();
    private final Path historyFile = Path.of("history.txt");

    public SimpleCalc() {
        loadHistory();
    }

    public void setDegrees(boolean degrees) {
        this.isDegrees = degrees;
    }

    public Map<String, Double> getVariables() {
        return variables;
    }

    public void removeVariable(String name) {
        variables.remove(name);
    }

    public void memoryAdd(double val) {
        this.memory += val;
    }

    public double memoryRecall() {
        return this.memory;
    }

    public void memoryClear() {
        this.memory = 0.0;
    }

    public List<String> getHistory() {
        return history;
    }

    public String evaluateFormatted(String input) throws CalcException {
        double res = calculate(input);
        String formatted = formatNumber(res);
        addToHistory(input.trim() + " = " + formatted);
        return formatted;
    }

    public double calculate(String input) throws CalcException {
        if (input == null || input.trim().isEmpty()) {
            throw new CalcException("Пустое выражение", 0);
        }
        List<Token> tokens = tokenize(input);
        String varToSave = null;
        if (tokens.size() >= 3 && tokens.get(0).type == TokenType.IDENTIFIER
                && tokens.get(1).type == TokenType.EQUALS) {
            varToSave = tokens.get(0).text;
            if (varToSave.equals("pi") || varToSave.equals("e")) {
                throw new CalcException("Нельзя перезаписать константу '" + varToSave + "'", 0);
            }
            tokens = tokens.subList(2, tokens.size());
        }
        double result = new Parser(tokens, variables, isDegrees).parse();
        if (varToSave != null) {
            variables.put(varToSave, result);
        }
        return result;
    }

    public static String formatNumber(double value) {
        if (value == 0.0)
            return "0";
        double abs = Math.abs(value);
        if (abs >= 1e12 || (abs > 0 && abs < 1e-7)) {
            DecimalFormat exp = new DecimalFormat("0.######E0", DecimalFormatSymbols.getInstance(Locale.US));
            return exp.format(value);
        }
        BigDecimal bd = BigDecimal.valueOf(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros();
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0.##########", symbols).format(bd);
    }

    private void addToHistory(String entry) {
        if (history.size() >= 50)
            history.remove(0);
        history.add(entry);
        saveHistory();
    }

    private void saveHistory() {
        try {
            Files.write(historyFile, history);
        } catch (IOException ignored) {
        }
    }

    private void loadHistory() {
        try {
            if (Files.exists(historyFile))
                history.addAll(Files.readAllLines(historyFile));
        } catch (IOException ignored) {
        }
    }
}
