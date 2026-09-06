package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyCollectionWordSolverTest {
    private final MoneyCollectionWordSolver solver = new MoneyCollectionWordSolver();

    @Test void decidesWhetherCoinsAreEnoughForPurchase() {
        answer("Zosia dostała od mamy 3 monety po 1 zł i 2 monety po 2 zł. Czy wystarczy jej pieniędzy na kredki, które kosztują 8 zł?",
                "Nie. Ma łącznie 7 zł, więc brakuje 1 zł.");
        answer("Kuba ma 2 banknoty po 10 zł i 3 monety po 2 zł. Czy wystarczy mu na grę kosztującą 24 zł?",
                "Tak. Ma łącznie 26 zł, a po zakupie zostanie 2 zł.");
    }

    @Test void handlesGroszeTotalsMissingMoneyAndMoneyLeft() {
        answer("Ola ma 3 monety po 50 gr i 2 monety po 20 gr. Ile ma razem pieniędzy?", "Razem ma 1,9 zł.");
        answer("Ada ma 3 monety po 2 zł. Lizak kosztuje 8 zł. Ile jej brakuje?", "Brakuje 2 zł.");
        answer("Antek ma 4 monety po 5 zł. Kupi zeszyt kosztujący 13 zł. Ile mu zostanie?", "Zostanie 7 zł.");
    }

    private void answer(String question, String expected) {
        MathHelpSolution result = solver.solve(question);
        assertThat(result).as(question).isNotNull();
        assertThat(result.supported()).as(question).isTrue();
        assertThat(result.answer()).as(question).isEqualTo(expected);
        assertThat(result.steps()).as(question).hasSizeGreaterThanOrEqualTo(3);
    }
}