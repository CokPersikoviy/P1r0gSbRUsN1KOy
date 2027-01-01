package ru.wilyfox.client.protocol;

import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuctionQuoteTest {
    @Test void formatsLargeQuotesWithoutScientificNotation() {
        assertEquals("400M", AuctionPrices.amount(399_999_996d));
        assertEquals("399 999 996", AuctionPrices.fullAmount(399_999_996d));
        assertEquals("607.14M", AuctionPrices.amount(607_140_000));
        assertEquals("10B", AuctionPrices.amount(1e10));
        assertEquals("10T", AuctionPrices.amount(1e13));
        assertEquals("1Q", AuctionPrices.amount(1e15));
        assertEquals("1Qi", AuctionPrices.amount(1e18));
        assertEquals("12 345.125", AuctionPrices.amount(12345.125));
    }

    @Test void sparseChartSnapsToRecordedPriceAndHandlesSingleSample() {
        var points = new TreeMap<Long, Double>();
        points.put(0L, 607_140_000d);
        var single = new AuctionMenu.Plot(new DwAuction.Chart(null, "Gold", DwAuction.Period.DAY, points, 0, "gold"));
        assertEquals(0, single.nearest(171).getKey());
        points.put(92_000L, 399_999_996d);
        points.put(100_000L, 399_999_996d);
        var plot = new AuctionMenu.Plot(new DwAuction.Chart(null, "Gold", DwAuction.Period.DAY, points, 0, "gold"));
        assertEquals(0, plot.nearest(0).getKey());
        var hovered = plot.nearest(114);
        assertEquals(92_000L, hovered.getKey());
        assertEquals(156, plot.column(hovered.getKey()));
        assertEquals(68, plot.height(hovered.getValue()));
        assertEquals(100_000L, plot.nearest(171).getKey());
    }

    @Test void refreshFollowsServerExpiryWithThrottledRetries() {
        assertEquals(13_000, AuctionPrices.refreshAt(10_000, 13_000));
        assertEquals(12_000, AuctionPrices.refreshAt(10_000, 0));
        assertEquals(100_000, AuctionPrices.refreshAt(10_000, 100_000));
        assertEquals(6_000, AuctionPrices.retryDelay(0));
        assertEquals(12_000, AuctionPrices.retryDelay(1));
        assertEquals(30_000, AuctionPrices.retryDelay(10));
    }
}
