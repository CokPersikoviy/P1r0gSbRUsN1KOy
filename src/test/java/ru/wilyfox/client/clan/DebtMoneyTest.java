package ru.wilyfox.client.clan;

import org.junit.jupiter.api.Test;
import java.math.BigInteger;
import static org.junit.jupiter.api.Assertions.*;

class DebtMoneyTest {
    @Test void parsesAmountsWithoutFloatingPointLoss() {
        assertEquals(1250, DebtMoney.parse("1,25k"));
        assertEquals(1_200_000, DebtMoney.parse("1.2M"));
        assertEquals(250_000_000, DebtMoney.parse("0.25b"));
        assertEquals(123_456_789_000_001L, DebtMoney.parse("123.456789000001T"));
        assertEquals(Long.MAX_VALUE, DebtMoney.parse("9.223372036854775807Qi"));
        assertEquals(1_000_000_000_000_000L, DebtMoney.parse("1q"));
        assertEquals(125_500_000_000_000L, ClanDebts.Edit.parse("/clandebts repay Fox 125,5T").amount());
        for (String invalid : new String[]{"1.1","1.0001K","0T","-1K","1e6","1TT","1,5.1B","1X","10Qi"})
            assertEquals(0, DebtMoney.parse(invalid), invalid);
    }

    @Test void matchesChatForAllStages() {
        var withdrawal = DebtMessage.parse("Игрок Fox снял 125,50 T из хранилища клана!");
        var payment = DebtMessage.parse("❯ 125.5T$ (комиссия 0%) были отправлены игроку BOSS Alex.");
        var loan = new ClanDebts.Loan("Alex", 125_500_000_000_000L, DebtMessage.Kind.WITHDRAW, 10);
        assertNull(loan.advance(withdrawal, "Fox", 1).advance(payment, "Fox", 2));
        assertFalse(withdrawal.confirms(DebtMessage.Kind.WITHDRAW, "Fox", loan.amount() + 1));
        assertEquals(950_000_000_000L, DebtMessage.parse("Игрок Alex пожертвовал 950B в хранилище клана!").amount());
        assertEquals(1_234_567, DebtMoney.parseChat("1 234 567"));
        assertNull(DebtMessage.parse("Игрок Alex пожертвовал 1.0001K в хранилище клана!"));
    }

    @Test void compactDisplay() {
        assertEquals("999", DebtMoney.format(999));
        assertEquals("1K", DebtMoney.format(1000));
        assertEquals("1M", DebtMoney.format(999_999));
        assertEquals("1.25B", DebtMoney.format(1_250_000_000L));
        assertEquals("125.56T", DebtMoney.format(125_555_000_000_000L));
        assertEquals("9.22Qi", DebtMoney.format(Long.MAX_VALUE));
        assertEquals("2Sx", DebtMoney.format(new BigInteger("2000000000000000000000")));
    }
}
