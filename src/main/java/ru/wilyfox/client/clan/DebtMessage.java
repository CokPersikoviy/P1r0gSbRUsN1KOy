package ru.wilyfox.client.clan;

import java.util.regex.Pattern;

record DebtMessage(Kind kind, String nick, long amount) {
    enum Kind { WITHDRAW, PAY, DEPOSIT }

    private static final String NICK = "([A-Za-z0-9_]{1,16})";
    private static final String MONEY = "([0-9][0-9 ,.a-zA-Z]{0,40})";
    private static final String PREFIX = "^(?:[>›»❯❱➤➜➢➥➣➠→\\p{Co}] ?)?";
    private static final Pattern WITHDRAW = Pattern.compile(PREFIX + "Игрок " + NICK + " снял " + MONEY + " из хранилища клана!$");
    private static final Pattern DEPOSIT = Pattern.compile(PREFIX + "Игрок " + NICK + " пожертвовал " + MONEY + " в хранилище клана!$");
    private static final Pattern PAY = Pattern.compile(PREFIX + MONEY
            + " ?\\$ \\(комиссия \\d+(?:[.,]\\d+)?%\\) были отправлены игроку (?:[^: ]{1,32} )?" + NICK + "\\.$");

    static DebtMessage parse(String line) {
        String text = line.replace('\u00a0', ' ').replace('\u202f', ' ').strip().replaceAll(" +", " ");
        var withdrawal = WITHDRAW.matcher(text);
        if (withdrawal.matches()) return create(Kind.WITHDRAW, withdrawal.group(1), withdrawal.group(2));
        var deposit = DEPOSIT.matcher(text);
        if (deposit.matches()) return create(Kind.DEPOSIT, deposit.group(1), deposit.group(2));
        var payment = PAY.matcher(text);
        if (payment.matches()) return create(Kind.PAY, payment.group(2), payment.group(1));
        return null;
    }

    private static DebtMessage create(Kind kind, String nick, String digits) {
        long amount = DebtMoney.parseChat(digits.strip());
        return amount > 0 ? new DebtMessage(kind, nick, amount) : null;
    }

    boolean confirms(Kind expected, String player, long sum) {
        return kind == expected && nick.equalsIgnoreCase(player) && amount == sum;
    }
}
