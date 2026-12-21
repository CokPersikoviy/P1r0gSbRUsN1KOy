package ru.wilyfox.client.clan;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Pattern;

final class DebtMoney {
    private static final String[] UNITS = {"", "K", "M", "B", "T", "Q", "Qi", "Sx"};
    private static final Pattern COMPACT = Pattern.compile("(?i)([0-9]{1,19}(?:[.,][0-9]{1,18})?) ?(K|M|B|T|Q[adi]?)");
    private static final Pattern INTEGER = Pattern.compile("[1-9][0-9]{0,18}");
    private static final Pattern GROUPED = Pattern.compile("[1-9][0-9]{0,2}([ ,.])[0-9]{3}(?:\\1[0-9]{3}){0,5}");

    private DebtMoney() {}

    // Zero is never a valid transaction. Never round user input into a different amount.
    static long parse(String text) {
        try {
            if (INTEGER.matcher(text).matches()) return Long.parseLong(text);
            var match = COMPACT.matcher(text);
            if (!match.matches()) return 0;
            int power = switch (match.group(2).toUpperCase(Locale.ROOT)) {
                case "K" -> 3;
                case "M" -> 6;
                case "B" -> 9;
                case "T" -> 12;
                case "Q", "QD", "QA" -> 15;
                case "QI" -> 18;
                default -> throw new IllegalStateException();
            };
            return new BigDecimal(match.group(1).replace(',', '.')).movePointRight(power).longValueExact();
        } catch (NumberFormatException | ArithmeticException invalid) {
            return 0;
        }
    }

    static long parseChat(String text) {
        if (GROUPED.matcher(text).matches()) return parse(text.replaceAll("[ ,.]", ""));
        return parse(text);
    }

    static String format(long amount) {
        return format(BigInteger.valueOf(amount));
    }

    static String format(BigInteger amount) {
        if (amount.abs().compareTo(BigInteger.valueOf(1000)) < 0) return amount.toString();
        BigDecimal value = new BigDecimal(amount);
        int unit = Math.min((value.precision() - 1) / 3, UNITS.length - 1);
        BigDecimal scaled = value.movePointLeft(unit * 3).setScale(2, RoundingMode.HALF_UP);
        if (scaled.abs().compareTo(BigDecimal.valueOf(1000)) >= 0 && unit + 1 < UNITS.length) {
            scaled = scaled.movePointLeft(3);
            unit++;
        }
        return scaled.stripTrailingZeros().toPlainString() + UNITS[unit];
    }
}
