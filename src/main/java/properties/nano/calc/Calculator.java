package properties.nano.calc;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Arrays;

final class Calculator {
    private static final MathContext PRECISION = MathContext.DECIMAL64;
    private static final int MAX_INPUT_DIGITS = 16;

    record Display(String value, String expression) {}

    private enum Mode { ENTRY, OPERATOR, TRANSFORMED, RESULT, ERROR }

    private enum Operator {
        ADD("+"), SUBTRACT("−"), MULTIPLY("×"), DIVIDE("÷");

        private final String symbol;

        Operator(String symbol) {
            this.symbol = symbol;
        }

        BigDecimal apply(BigDecimal left, BigDecimal right) {
            return switch (this) {
                case ADD -> left.add(right, PRECISION);
                case SUBTRACT -> left.subtract(right, PRECISION);
                case MULTIPLY -> left.multiply(right, PRECISION);
                case DIVIDE -> left.divide(right, PRECISION);
            };
        }
    }

    private record Operation(Operator operator, BigDecimal operand) {}

    private String entry = "0";
    private String expression = "";
    private Mode mode = Mode.ENTRY;
    private BigDecimal left;
    private Operator pending;
    private Operation lastOperation;

    Display press(String key) {
        if (mode == Mode.ERROR && "0123456789.".contains(key) && key.length() == 1) {
            clear();
        }
        if (mode == Mode.ERROR && !key.equals("AC")) {
            return display();
        }

        try {
            switch (key) {
                case "AC" -> clear();
                case "⌫" -> erase();
                case "±" -> toggleSign();
                case "%" -> percent();
                case "=" -> evaluate();
                case "+", "−", "×", "÷" -> selectOperator(key);
                case "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "." -> enter(key);
                default -> throw new IllegalArgumentException("Unknown calculator key");
            }
        } catch (ArithmeticException e) {
            clear();
            entry = "Error";
            expression = "Arithmetic error";
            mode = Mode.ERROR;
        }
        return display();
    }

    private Display display() {
        return new Display(entry.replace('-', '−'), expression);
    }

    private void clear() {
        entry = "0";
        expression = "";
        mode = Mode.ENTRY;
        left = null;
        pending = null;
        lastOperation = null;
    }

    private void enter(String key) {
        if (mode != Mode.ENTRY) {
            if (pending == null) {
                clear();
            } else {
                entry = "0";
                mode = Mode.ENTRY;
            }
        }

        if (key.equals(".")) {
            if (!entry.contains(".")) {
                entry += ".";
            }
            return;
        }
        if (entry.codePoints().filter(Character::isDigit).count() >= MAX_INPUT_DIGITS) {
            return;
        }
        entry = switch (entry) {
            case "0" -> key;
            case "-0" -> "-" + key;
            default -> entry + key;
        };
    }

    private void erase() {
        if (mode == Mode.ENTRY) {
            entry = entry.substring(0, entry.length() - 1);
            if (entry.isEmpty() || entry.equals("-")) {
                entry = "0";
            }
        }
    }

    private void toggleSign() {
        if (mode == Mode.OPERATOR) {
            entry = "-0";
            mode = Mode.ENTRY;
        } else {
            entry = entry.startsWith("-") ? entry.substring(1) : "-" + entry;
            if (mode == Mode.RESULT) {
                expression = "";
                lastOperation = null;
            }
        }
    }

    private void percent() {
        var value = number().movePointLeft(2);
        if (pending == Operator.ADD || pending == Operator.SUBTRACT) {
            value = left.multiply(value, PRECISION);
        }
        entry = format(value);
        mode = Mode.TRANSFORMED;
        lastOperation = null;
        if (pending == null) {
            expression = "";
        }
    }

    private void selectOperator(String key) {
        if (pending != null && mode != Mode.OPERATOR) {
            entry = format(pending.apply(left, number()));
        }
        left = number();
        pending = Arrays.stream(Operator.values())
                .filter(operator -> operator.symbol.equals(key))
                .findFirst()
                .orElseThrow();
        expression = display().value() + " " + pending.symbol;
        mode = Mode.OPERATOR;
        lastOperation = null;
    }

    private void evaluate() {
        if (pending != null) {
            lastOperation = new Operation(pending, number());
            pending = null;
        } else {
            left = number();
        }
        if (lastOperation == null) {
            return;
        }

        var operator = lastOperation.operator();
        var right = lastOperation.operand();
        expression = (format(left) + " " + operator.symbol + " " + format(right) + " =").replace('-', '−');
        entry = format(operator.apply(left, right));
        mode = Mode.RESULT;
    }

    private BigDecimal number() {
        return new BigDecimal(entry, PRECISION);
    }

    private static String format(BigDecimal value) {
        var trimmed = value.stripTrailingZeros();
        var exponent = (long) trimmed.precision() - trimmed.scale() - 1;
        return exponent >= -6 && exponent < MAX_INPUT_DIGITS
                ? trimmed.toPlainString()
                : trimmed.toString();
    }
}
