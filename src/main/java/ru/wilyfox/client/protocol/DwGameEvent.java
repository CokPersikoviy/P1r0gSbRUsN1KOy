package ru.wilyfox.client.protocol;

public enum DwGameEvent {
    NONE(""),
    MYTHICAL_EVENT("\u00A7dMythical Event"),
    GOLDEN_CHIN("\u00A76Gold Rush"),
    ANCIENT_GUARDIAN("\u00A7cAncient Guardian"),
    GENEROUS_OWL("\u00A7bGenerous Owl");

    private final String displayName;

    DwGameEvent(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
