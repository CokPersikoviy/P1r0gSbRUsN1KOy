package ru.wilyfox.client.hud.config;

import ru.wilyfox.client.booster.BoosterStore.Kind;

import java.util.EnumSet;

public class BoostersConfig {
    public boolean active = true;
    public boolean compact = true;
    private EnumSet<Kind> hiddenTypes = EnumSet.noneOf(Kind.class);

    public boolean showsAny() {
        return hiddenTypes == null || hiddenTypes.size() < Kind.values().length;
    }

    public boolean shows(Kind kind) {
        return hiddenTypes == null || !hiddenTypes.contains(kind);
    }

    public void setShown(Kind kind, boolean shown) {
        if (hiddenTypes == null) hiddenTypes = EnumSet.noneOf(Kind.class);
        if (shown) hiddenTypes.remove(kind);
        else hiddenTypes.add(kind);
    }
}
