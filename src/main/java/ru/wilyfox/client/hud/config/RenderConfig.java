package ru.wilyfox.client.hud.config;

public class RenderConfig {
    public boolean debug = false;
    public boolean hideBlockBreakParticles = false;
    public boolean hideLightningEffect = false;
    public boolean hideHurtCameraShake = false;
    public boolean staticHand = false;
    public boolean hideFireOverlay = false;
    public boolean antiBlind = false;
    public boolean autoSprint = false;
    public boolean clearWater = false;
    public boolean clearLava = false;
    public boolean clearPowderSnow = false;
    public boolean hideFirstPersonCosmetics = true;
    public boolean cleanPlayerNames = false;
    public boolean cleanNamesShowClan = false;
    public boolean modUserBadge = true;                       // frog badge on FrogHelper users' nametags
    public boolean toneDownChat = false;
    public boolean copyChatMessages = true;
    public boolean fullMessageCopy = false;
    public boolean chatTimestamps = true;
    public boolean collapseChatRepeats = true;
    public ChatTimestampConfig timestamp = new ChatTimestampConfig();
    public boolean fixedChatWidgetFont = false;
    public int extraChatHistoryLines = 200;
    public boolean autoThanks = true;
    public boolean showCurrentServerInTab = true;
    public boolean dungeonRewardAlerts = true;
    public boolean commonDecorations = true;
    public boolean sturdyDecorations = true;
    public boolean largeSturdyDecorations = true;
    public int commonColor = 0xFFFFCF24;
    public int sturdyColor = 0xFFFFCF24;
    public int largeSturdyColor = 0xFFFFCF24;
    public boolean dungeonDecorationHighlight = true;
    public boolean usefulItemsHighlight = true;
    public boolean showAlchemyIngredientMarkers = true;
    public boolean unclutterWidgets = true;

    // Frost HUD surface language.
    public WidgetChrome widgetChrome = WidgetChrome.FROST;   // BARE / SOLID / FROST intensity
    public boolean nativeRenderer = false;                    // fall back to GuiGraphics (no blur/rounding)
    public boolean lightweightHud = false;                   // flat panels and text, without item models
}
