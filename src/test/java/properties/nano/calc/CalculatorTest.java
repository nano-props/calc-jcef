package properties.nano.calc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculatorTest {
    private final Calculator calculator = new Calculator();

    @Test
    void addsDecimalNumbersExactly() {
        assertEquals(new Calculator.Display("0.3", "0.1 + 0.2 ="), press("0.1+0.2="));
    }

    @Test
    void usesTheLeftOperandAsTheBaseOfAnAdditivePercentage() {
        assertEquals("220", press("200+10%=").value());
    }

    @Test
    void usesAFractionWhenMultiplyingByAPercentage() {
        assertEquals("20", press("200×10%=").value());
    }

    @Test
    void chainsOperationsAndRepeatsEquals() {
        assertEquals("125", press("2+3×5==").value());
    }

    @Test
    void replacesAPendingOperatorAndResetsOnNewInput() {
        assertEquals("−1", press("2+−3=").value());
        assertEquals(new Calculator.Display("4", ""), press("4"));
    }

    @Test
    void recoversFromDivisionByZero() {
        assertEquals("Error", press("5÷0=").value());
        assertEquals("6", press("6").value());
    }

    @Test
    void editsSignedDecimalInput() {
        assertEquals("−2.6", press("2±.7⌫6").value());
    }

    private Calculator.Display press(String keys) {
        Calculator.Display display = null;
        for (var key : keys.split("")) {
            display = calculator.press(key);
        }
        return display;
    }
}
