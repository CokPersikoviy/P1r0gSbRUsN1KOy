package ru.wilyfox.client.hud.config;

public class FishingConfig {
    public boolean showPetExperienceOverlay = true;
    public int petExperienceOverlayScalePercent = 100;
    public enum MarkerShape { RING, BOX }
    public MarkerShape markerShape = MarkerShape.RING;
    public int markerWidth = 3;
    public boolean markerTheme = true;
    public int markerColor = 0xFFFFFFFF;
    public boolean showFishingMarkers = true;
    public boolean showCastPreview = false;
    public boolean showFishingNibblesWidget = false;
    public FishingWidgetVisibility nibblesVisibility = FishingWidgetVisibility.FISHING_WARP;
    public FishingNibblesSort nibblesSort = FishingNibblesSort.DIMENSION;
    public boolean showFishingQuestsWidget = false;
    public FishingWidgetVisibility questsVisibility = FishingWidgetVisibility.FISHING_WARP;
    public FishingQuestTypeFilter questsTypeFilter = FishingQuestTypeFilter.ALL;
    public FishingQuestDescriptionMode questsDescription = FishingQuestDescriptionMode.FISHING_ROD;
    public boolean higherBitingNotification = true;
    public boolean autoFish = false;
    public int autoFishDelayTicks = 1;
}
