package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ArithmeticExpressionEvaluatorTest {

    @Test
    void verifiesManyOrderOfOperationsCombinations() {
        for (int a = -8; a <= 12; a++) {
            for (int b = 1; b <= 9; b++) {
                for (int c = 1; c <= 7; c++) {
                    ArithmeticExpressionEvaluator.Result result = ArithmeticExpressionEvaluator
                            .evaluate(a + " + " + b + " * " + c)
                            .orElseThrow();

                    assertThat(result.value()).isEqualByComparingTo(BigDecimal.valueOf(a + (long) b * c));
                }
            }
        }
    }

    @Test
    void verifiesManyParenthesizedCombinations() {
        for (int a = -5; a <= 10; a++) {
            for (int b = 1; b <= 8; b++) {
                for (int c = 1; c <= 6; c++) {
                    ArithmeticExpressionEvaluator.Result result = ArithmeticExpressionEvaluator
                            .evaluate("(" + a + " + " + b + ") * " + c)
                            .orElseThrow();

                    assertThat(result.value()).isEqualByComparingTo(BigDecimal.valueOf((a + (long) b) * c));
                }
            }
        }
    }

    @Test
    void refusesMalformedAndUnsafeExpressions() {
        assertThat(ArithmeticExpressionEvaluator.evaluate("12 / 0")).isEmpty();
        assertThat(ArithmeticExpressionEvaluator.evaluate("(2 + 3")).isEmpty();
        assertThat(ArithmeticExpressionEvaluator.evaluate("2 + abc")).isEmpty();
        assertThat(ArithmeticExpressionEvaluator.evaluate("2 ++ 3")).isPresent();
    }
}
