package ru.wilyfox.client.hud.config;

import com.google.gson.annotations.SerializedName;

public enum ThemePreset {
    @SerializedName(value = "LINGONBERRY_PIE", alternate = "FROG")
    LINGONBERRY_PIE("Lingonberry Pie", 0x92140C, 0x1C0B19),
    @SerializedName(value = "WILD_FOX", alternate = "MINT")
    WILD_FOX("Wild Fox", 0xF18805, 0x0C0C08),
    @SerializedName(value = "SWAMP_FROG", alternate = "EMBER")
    SWAMP_FROG("Swamp Frog", 0x06D6A0, 0x2E2F2F),
    @SerializedName(value = "PICK_ME", alternate = "OCEAN")
    PICK_ME("PickMe", 0xFF2C55, 0xFEF5EF),
    CUSTOM("Custom", 0xD0D0D0, 0x9FD7C4);

    private final String title;
    private final int primaryRgb;
    private final int secondaryRgb;

    ThemePreset(String title, int primaryRgb, int secondaryRgb) {
        this.title = title;
        this.primaryRgb = primaryRgb;
        this.secondaryRgb = secondaryRgb;
    }

    public String getTitle() {
        return title;
    }

    public int getPrimaryRgb() {
        return primaryRgb;
    }

    public int getSecondaryRgb() {
        return secondaryRgb;
    }
}
