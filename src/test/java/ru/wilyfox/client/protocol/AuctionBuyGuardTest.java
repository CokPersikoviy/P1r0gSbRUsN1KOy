package ru.wilyfox.client.protocol;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuctionBuyGuardTest {
    private final AuctionBuyGuard guard = new AuctionBuyGuard();

    static String title(String price, int stock) {
        return "Покупка|Золотой орех|" + price + "$|В наличии: " + stock
                + "|Итого: " + price + "$|1шт.|все|Купить|Обновить|";
    }

    private void update(String price, int stock) {
        guard.update(6, title(price, stock).replace("|", "\uF801\uF820"));
        guard.content(6);
    }

    @Test void duplicateRepliesDoNotUnlockAnotherPurchase() {
        guard.update(6, "Покупка 0$ В наличии: 0 Итого: 0$ Купить");
        guard.content(6);
        assertTrue(guard.block(6, 43));
        update("500M", 473);
        assertFalse(guard.block(6, 43));
        assertTrue(guard.block(6, 43));
        update("500M", 473);
        assertTrue(guard.block(6, 43));
        update("500M", 472);
        assertFalse(guard.block(6, 43));
        update("500M", 472);
        assertTrue(guard.block(6, 43));
        update("800M", 471);
        update("800M", 471);
        assertTrue(guard.increased());
        assertTrue(guard.block(6, 43));
        var displayed = AuctionBuyGuard.parse(title("800M",471).replace('|',' '));
        assertTrue(guard.accept(displayed));
        assertFalse(guard.block(6, 43));
        assertTrue(guard.block(6, 43));
        assertFalse(guard.block(7, 43));
        guard.reset();
        assertFalse(guard.block(6, 43));
    }

    @Test void acceptCannotApplyToNewerOffer() {
        update("2B", 440);
        update("3.92B", 418);
        var previous = AuctionBuyGuard.parse(title("3.92B",418).replace('|',' '));
        assertTrue(guard.increased());
        update("10T", 417);
        assertFalse(guard.accept(previous));
        assertTrue(guard.block(6, 43));
        update("1,9B", 416);
        assertFalse(guard.increased());
        assertFalse(guard.block(6, 43));
        update("2B", 415);
        assertTrue(guard.increased());
    }

    @Test void onlyValidContentEnablesBuyAndNavigationStaysAvailable() {
        guard.update(6, title("800M",469).replace('|',' '));
        assertTrue(guard.block(6, 43));
        guard.content(6);
        assertFalse(guard.block(6, 58));
        assertFalse(guard.block(6, 54));
        assertFalse(guard.block(6, 43));
        assertTrue(guard.block(6, 42));
        update("800M", 468);
        assertFalse(guard.block(6, 43));
        update("800M", 468);
        assertTrue(guard.block(6, 43));
        update("1XYZ", 467);
        assertTrue(guard.block(6, 43));
    }
}
