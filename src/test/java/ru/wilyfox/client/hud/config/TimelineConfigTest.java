package ru.wilyfox.client.hud.config;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static ru.wilyfox.client.hud.config.TimelineConfig.Category.*;

class TimelineConfigTest {
    @Test void settingsSurviveSharingAndInvalidValuesFallBack() {
        var gson = new Gson();
        var config = gson.fromJson("{}", TimelineConfig.class);
        assertEquals(10, config.minutes);
        assertTrue(config.shows(BOSSES));
        assertFalse(config.shows(MARKET));
        config.minutes = 30;
        config.setShown(BOSSES, false);
        config.setShown(MARKET, true);
        var copy = gson.fromJson(gson.toJson(config), TimelineConfig.class);
        copy.sanitize();
        assertEquals(30, copy.minutes);
        assertFalse(copy.shows(BOSSES));
        assertTrue(copy.shows(MARKET));
        var invalid = gson.fromJson("{minutes:0,hidden:null}", TimelineConfig.class);
        invalid.sanitize();
        assertEquals(10, invalid.minutes);
        assertTrue(invalid.shows(BOSSES));
    }
}
