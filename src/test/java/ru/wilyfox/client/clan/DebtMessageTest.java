package ru.wilyfox.client.clan;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DebtMessageTest {
    @Test void parsesManualCorrections() {
        assertEquals(new ClanDebts.Edit("add", "Fox", 50), ClanDebts.Edit.parse("/clandebts add Fox 50"));
        assertEquals(new ClanDebts.Edit("repay", "Fox", 5), ClanDebts.Edit.parse("/clandebts REPAY Fox 5"));
        for (String invalid : new String[]{"add Fox 0","repay Fox -1","add Fox 9999999999999999999",
                "add Fox 5 Mod","loan Fox 5","repay @a 5"})
            assertNull(ClanDebts.Edit.parse("/clandebts " + invalid));
    }

    @Test void onlyOnePayAfterOwnWithdrawalAndOnlyOneMatchingReceipt() {
        var start = new ClanDebts.Loan("Fox", 100, DebtMessage.Kind.WITHDRAW, 10);
        var withdrawal = new DebtMessage(DebtMessage.Kind.WITHDRAW, "Mod", 100);
        var receipt = new DebtMessage(DebtMessage.Kind.PAY, "Fox", 100);
        assertSame(start, start.advance(receipt, "Mod", 1));
        assertSame(start, start.advance(withdrawal, "Other", 2));
        assertSame(start, start.advance(withdrawal, "Mod", 10));
        var sent = start.advance(withdrawal, "Mod", 3);
        assertEquals(DebtMessage.Kind.PAY, sent.waiting());
        assertSame(sent, sent.advance(withdrawal, "Mod", 4));
        assertSame(sent, sent.advance(new DebtMessage(DebtMessage.Kind.PAY, "Other", 100), "Mod", 5));
        assertSame(sent, sent.advance(new DebtMessage(DebtMessage.Kind.PAY, "Fox", 1), "Mod", 6));
        assertNull(sent.advance(receipt, "Mod", 7));
    }

    @Test void matchesOnlyTheExpectedOperation() {
        var withdrawal = DebtMessage.parse("Игрок Kirito_kek снял 1 из хранилища клана!");
        assertTrue(withdrawal.confirms(DebtMessage.Kind.WITHDRAW, "kirito_kek", 1));
        assertFalse(withdrawal.confirms(DebtMessage.Kind.WITHDRAW, "Fox", 1));
        assertFalse(withdrawal.confirms(DebtMessage.Kind.WITHDRAW, "Kirito_kek", 10));
        var pay = DebtMessage.parse("❯ 1$ (комиссия 0%) были отправлены игроку BOSS fekza.");
        assertTrue(pay.confirms(DebtMessage.Kind.PAY, "fekza", 1));
        assertFalse(pay.confirms(DebtMessage.Kind.PAY, "BOSS", 1));
        assertNull(DebtMessage.parse("Fox: Игрок Kirito_kek снял 1 из хранилища клана!"));
        assertNull(DebtMessage.parse("Игрок Fox снял 9999999999999999999 из хранилища клана!"));
    }

    @Test void parsesDeposit() {
        assertTrue(DebtMessage.parse("Игрок Kirito_kek пожертвовал 1 в хранилище клана!")
                .confirms(DebtMessage.Kind.DEPOSIT, "Kirito_kek", 1));
    }
}
