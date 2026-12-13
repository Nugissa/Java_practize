public class SimpleCalcTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== ЗАПУСК 22 ЮНИТ-ТЕСТОВ ДЛЯ SMART CALCULATOR ===\n");

        testBasicArithmetic();
        testOperatorPrecedence();
        testParenthesesNesting();
        testRightAssociativePower();
        testUnaryMinusAndPlus();
        testFloatingPointNumbers();
        testTrigRadians();
        testTrigDegrees();
        testOtherMathFunctions();
        testConstantsPiAndE();
        testVariablesCreateAndUse();

        testVariableDeleteAndOverwriteConstant();
        testMemoryOperations();
        testFormattingOutput();
        testDivisionByZeroError();
        testNegativeSqrtError();
        testLogarithmDomainError();
        testTanUndefinedInDegreesError();
        testUnknownFunctionPositionError();
        testUnclosedParenthesisPositionError();
        testExtraDotInNumberError();
        testEmptyInputError();

        System.out.println("\n=== ИТОГ: Пройдено " + passed + " из " + (passed + failed) + " тестов ===");
        if (failed > 0) {
            System.exit(1);
        }
    }

    static void testBasicArithmetic() {
        runTest("1. Базовая арифметика (+, -, *, /)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(15.0, calc.calculate("10 + 5"), 1e-9);
            assertEquals(6.0, calc.calculate("10 - 4"), 1e-9);
            assertEquals(42.0, calc.calculate("6 * 7"), 1e-9);
            assertEquals(2.5, calc.calculate("5 / 2"), 1e-9);
        });
    }

    static void testOperatorPrecedence() {
        runTest("2. Приоритет операций (2 + 3 * 4 = 14)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(14.0, calc.calculate("2 + 3 * 4"), 1e-9);
            assertEquals(10.0, calc.calculate("20 - 20 / 2"), 1e-9);
        });
    }

    static void testParenthesesNesting() {
        runTest("3. Вложенные скобки любой глубины", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(20.0, calc.calculate("(2 + 3) * 4"), 1e-9);
            assertEquals(29.0, calc.calculate("2 + 3 * (4 - 1)^2"), 1e-9);
            assertEquals(6.0, calc.calculate("(((1 + 2) * (3 - 1)))"), 1e-9);
        });
    }

    static void testRightAssociativePower() {
        runTest("4. Правоассоциативность степени (2^3^2 = 512)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(512.0, calc.calculate("2^3^2"), 1e-9);
            assertEquals(16.0, calc.calculate("2^2^2"), 1e-9);
        });
    }

    static void testUnaryMinusAndPlus() {
        runTest("5. Унарный минус и плюс (-5, -(2+3), -2^2)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(-5.0, calc.calculate("-5"), 1e-9);
            assertEquals(5.0, calc.calculate("--5"), 1e-9);
            assertEquals(-5.0, calc.calculate("-(2 + 3)"), 1e-9);
            assertEquals(-4.0, calc.calculate("-2^2"), 1e-9);
        });
    }

    static void testFloatingPointNumbers() {
        runTest("6. Дробные числа и точки (.5 + 2.5)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(3.0, calc.calculate(".5 + 2.5"), 1e-9);
            assertEquals(0.25, calc.calculate("0.5 * 0.5"), 1e-9);
        });
    }

    static void testTrigRadians() {
        runTest("7. Тригонометрия в радианах (RAD)", () -> {
            SimpleCalc calc = new SimpleCalc();
            calc.setDegrees(false);
            assertEquals(1.0, calc.calculate("sin(pi / 2)"), 1e-9);
            assertEquals(-1.0, calc.calculate("cos(pi)"), 1e-9);
        });
    }

    static void testTrigDegrees() {
        runTest("8. Тригонометрия в градусах (DEG)", () -> {
            SimpleCalc calc = new SimpleCalc();
            calc.setDegrees(true);
            assertEquals(0.5, calc.calculate("sin(30)"), 1e-9);
            assertEquals(0.5, calc.calculate("cos(60)"), 1e-9);
            assertEquals(1.0, calc.calculate("tan(45)"), 1e-9);
        });
    }

    static void testOtherMathFunctions() {
        runTest("9. Математические функции (sqrt, abs, ln, log, exp, round, floor, ceil)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(4.0, calc.calculate("sqrt(16)"), 1e-9);
            assertEquals(7.5, calc.calculate("abs(-7.5)"), 1e-9);
            assertEquals(1.0, calc.calculate("ln(e)"), 1e-9);
            assertEquals(2.0, calc.calculate("log(100)"), 1e-9);
            assertEquals(Math.E, calc.calculate("exp(1)"), 1e-9);
            assertEquals(4.0, calc.calculate("round(3.6)"), 1e-9);
            assertEquals(3.0, calc.calculate("floor(3.9)"), 1e-9);
            assertEquals(4.0, calc.calculate("ceil(3.1)"), 1e-9);
        });
    }

    static void testConstantsPiAndE() {
        runTest("10. Встроенные константы pi и e", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(Math.PI * 2, calc.calculate("2 * pi"), 1e-9);
            assertEquals(Math.E + 1, calc.calculate("e + 1"), 1e-9);
        });
    }

    static void testVariablesCreateAndUse() {
        runTest("11. Создание и использование переменных (x = 2 + 3)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertEquals(5.0, calc.calculate("x = 2 + 3"), 1e-9);
            assertEquals(10.0, calc.calculate("x * 2"), 1e-9);
        });
    }

    static void testVariableDeleteAndOverwriteConstant() {
        runTest("12. Удаление переменной и запрет перезаписи pi/e", () -> {
            SimpleCalc calc = new SimpleCalc();
            calc.calculate("y = 10");
            calc.removeVariable("y");
            assertThrowsPosition(calc, "y + 1", 0);
            assertThrowsPosition(calc, "pi = 3", 0);
        });
    }

    static void testMemoryOperations() {
        runTest("13. Операции памяти калькулятора (M+, MR, MC)", () -> {
            SimpleCalc calc = new SimpleCalc();
            calc.memoryAdd(15.5);
            calc.memoryAdd(4.5);
            assertEquals(20.0, calc.memoryRecall(), 1e-9);
            calc.memoryClear();
            assertEquals(0.0, calc.memoryRecall(), 1e-9);
        });
    }

    static void testFormattingOutput() {
        runTest("14. Форматирование вывода (без 0.30000000000000004, пробелы, E)", () -> {
            assertEqualsStr("0.3", SimpleCalc.formatNumber(0.1 + 0.2));
            assertEqualsStr("2 500 000", SimpleCalc.formatNumber(2500000.0));
            assertEqualsStr("1E15", SimpleCalc.formatNumber(1e15));
            assertEqualsStr("0", SimpleCalc.formatNumber(-0.0));
        });
    }

    static void testDivisionByZeroError() {
        runTest("15. Ошибка деления на ноль с позицией", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertThrowsPosition(calc, "10 / (2 - 2)", 3);
        });
    }

    static void testNegativeSqrtError() {
        runTest("16. Ошибка корня из отрицательного числа", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertThrowsPosition(calc, "sqrt(-4)", 0);
        });
    }

    static void testLogarithmDomainError() {
        runTest("17. Ошибка логарифма от нуля и отрицательного числа", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertThrowsPosition(calc, "ln(0)", 0);
            assertThrowsPosition(calc, "log(-10)", 0);
        });
    }

    static void testTanUndefinedInDegreesError() {
        runTest("18. Ошибка tan(90) в режиме градусов", () -> {
            SimpleCalc calc = new SimpleCalc();
            calc.setDegrees(true);
            assertThrowsPosition(calc, "tan(90)", 0);
        });
    }

    static void testUnknownFunctionPositionError() {
        runTest("19. Неизвестная функция и точная позиция (2 + sinn(5))", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertThrowsPosition(calc, "2 + sinn(5)", 4);
        });
    }

    static void testUnclosedParenthesisPositionError() {
        runTest("20. Незакрытая скобка с позицией", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertThrowsPosition(calc, "(2 + 3 * 4", 10);
        });
    }

    static void testExtraDotInNumberError() {
        runTest("21. Лишняя точка в числе (3.14.5)", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertThrowsPosition(calc, "3.14.5", 4);
        });
    }

    static void testEmptyInputError() {
        runTest("22. Пустая строка ввода", () -> {
            SimpleCalc calc = new SimpleCalc();
            assertThrowsPosition(calc, "   ", 0);
        });
    }

    @FunctionalInterface
    interface TestAction {
        void run() throws Exception;
    }

    private static void runTest(String name, TestAction action) {
        try {
            action.run();
            System.out.println("[OK]   " + name);
            passed++;
        } catch (Throwable e) {
            System.out.println("[FAIL] " + name + " -> " + e.getMessage());
            failed++;
        }
    }

    private static void assertEquals(double expected, double actual, double delta) {
        if (Math.abs(expected - actual) > delta) {
            throw new AssertionError("Ожидалось " + expected + ", но получено " + actual);
        }
    }

    private static void assertEqualsStr(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Ожидалось '" + expected + "', но получено '" + actual + "'");
        }
    }

    private static void assertThrowsPosition(SimpleCalc calc, String expr, int expectedPos) {
        try {
            calc.calculate(expr);
            throw new AssertionError("Ожидалось исключение CalcException для '" + expr + "', но расчёт прошёл успешно");
        } catch (SimpleCalc.CalcException e) {
            if (e.getPosition() != expectedPos) {
                throw new AssertionError("Неверная позиция ошибки для '" + expr + "': ожидалось " + expectedPos
                        + ", получено " + e.getPosition());
            }
        }
    }
}
