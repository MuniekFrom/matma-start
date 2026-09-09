package pl.matematykapodstawowka.curriculum;

import java.math.BigInteger;

/** Exact arithmetic for the trusted, versioned exercise recipes (never evaluates code). */
record BankNumber(BigInteger numerator, BigInteger denominator) {
    BankNumber {
        if (denominator.signum() == 0) throw new ArithmeticException("Zero denominator");
        if (denominator.signum() < 0) { numerator = numerator.negate(); denominator = denominator.negate(); }
        BigInteger gcd = numerator.gcd(denominator);
        numerator = numerator.divide(gcd);
        denominator = denominator.divide(gcd);
    }
    static BankNumber of(long n) { return new BankNumber(BigInteger.valueOf(n), BigInteger.ONE); }
    BankNumber add(BankNumber b) { return new BankNumber(numerator.multiply(b.denominator).add(b.numerator.multiply(denominator)), denominator.multiply(b.denominator)); }
    BankNumber subtract(BankNumber b) { return add(new BankNumber(b.numerator.negate(), b.denominator)); }
    BankNumber multiply(BankNumber b) { return new BankNumber(numerator.multiply(b.numerator), denominator.multiply(b.denominator)); }
    BankNumber divide(BankNumber b) { return new BankNumber(numerator.multiply(b.denominator), denominator.multiply(b.numerator)); }
    @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }

    static BankNumber evaluate(String expression, java.util.Map<String, BankNumber> variables) {
        class Parser {
            final String text = expression.replace(" ", "");
            int position;
            boolean take(char c) { if (position < text.length() && text.charAt(position) == c) { position++; return true; } return false; }
            BankNumber sum() {
                BankNumber result = product();
                while (true) { if (take('+')) result = result.add(product()); else if (take('-')) result = result.subtract(product()); else return result; }
            }
            BankNumber product() {
                BankNumber result = atom();
                while (true) { if (take('*')) result = result.multiply(atom()); else if (take('/')) result = result.divide(atom()); else return result; }
            }
            BankNumber atom() {
                if (take('-')) return of(0).subtract(atom());
                if (take('+')) return atom();
                if (take('(')) { BankNumber result = sum(); if (!take(')')) throw new IllegalArgumentException("Missing )"); return result; }
                int start = position;
                while (position < text.length() && Character.isLetterOrDigit(text.charAt(position))) position++;
                String token = text.substring(start, position);
                if (token.matches("[0-9]+")) return new BankNumber(new BigInteger(token), BigInteger.ONE);
                BankNumber value = variables.get(token);
                if (value == null) throw new IllegalArgumentException("Unknown recipe variable: " + token);
                return value;
            }
        }
        Parser parser = new Parser();
        BankNumber result = parser.sum();
        if (parser.position != parser.text.length()) throw new IllegalArgumentException("Invalid recipe expression: " + expression);
        return result;
    }
}
