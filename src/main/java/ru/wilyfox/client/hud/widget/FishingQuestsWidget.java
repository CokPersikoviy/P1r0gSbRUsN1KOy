package ru.wilyfox.client.hud.widget;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.wilyfox.client.hud.HudEditingScreen;
import ru.wilyfox.client.hud.config.ConfigManager;
import ru.wilyfox.client.hud.config.FishingQuestDescriptionMode;
import ru.wilyfox.client.hud.config.FishingQuestTypeFilter;
import ru.wilyfox.client.hud.config.FishingWidgetVisibility;
import ru.wilyfox.client.hud.layer.HudLayer;
import ru.wilyfox.client.protocol.DiamondWorldProtocolClient;
import ru.wilyfox.client.protocol.DwHourlyQuestProgress;
import ru.wilyfox.client.protocol.DwHourlyQuestType;
import ru.wilyfox.client.protocol.DwQuest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FishingQuestsWidget extends AbstractWidget {
    private static final int PADDING_X = 6;
    private static final int PADDING_Y = 5;
    private static final int ICON_SIZE = 16;
    private static final int ICON_GAP = 4;
    private static final int ROW_GAP = 3;
    private static final int EMPTY_WIDTH = 154;
    private static final int EMPTY_HEIGHT = 28;
    private static final int MAX_ROWS = 3;
    private int pageIndex;
    private FishingQuestTypeFilter lastFilter;
    private Map<String, DwQuest> cachedQuests;
    private List<QuestView> cachedViews;
    private FishingQuestTypeFilter cachedFilter;
    private boolean cachedDescription;
    private int cachedPrimary, cachedSoft;

    public FishingQuestsWidget(int x, int y, HudLayer layer) {
        super(x, y, layer);
    }

    @Override
    public void render(GuiGraphicsExtractor context, DeltaTracker tickCounter) {
        if (!isVisible()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Page page = page();
        List<QuestView> quests = page.rows();
        context.pose().pushMatrix();
        context.pose().translate(page.x(), page.y());
        context.pose().scale(page.scale(), page.scale());

        if (quests.isEmpty()) {
            HudSurface.drawPlaceholderPanel(context, EMPTY_WIDTH, EMPTY_HEIGHT);
            context.text(mc.font, "Fishing Quests", PADDING_X, 6, WidgetTheme.TITLE);
            context.text(mc.font, "No active quests", PADDING_X, 15, WidgetTheme.TEXT_MUTED);
            context.pose().popMatrix();
            return;
        }

        HudSurface.drawPanel(context, page.width(), page.height());
        int y = PADDING_Y;
        if (WidgetUtils.showWidgetTitles()) {
            context.text(mc.font, "Fishing Quests", PADDING_X, y, WidgetTheme.TITLE);
            y += mc.font.lineHeight + 3;
        }

        ItemStack icon = new ItemStack(Items.PAPER);
        for (QuestView quest : quests) {
            WidgetUtils.drawItemIcon(context, icon, PADDING_X, y);
            int textX = PADDING_X + ICON_SIZE + ICON_GAP;
            for (QuestLine line : quest.lines()) {
                context.text(mc.font, line.text(), textX, y, line.color());
                y += mc.font.lineHeight + 1;
            }
            y += ROW_GAP;
        }
        if (!page.footer().isEmpty()) {
            context.text(mc.font, page.footer(), PADDING_X, y, WidgetTheme.TEXT_PRIMARY);
        }
        context.pose().popMatrix();
    }

    @Override
    public boolean isVisible() {
        return isInLayout()
                && (isEditorPreview() || matchesVisibility(ConfigManager.get().fishing.questsVisibility));
    }

    @Override
    public int getWidth() {
        Page page = page();
        return Math.round(page.width() * page.scale());
    }

    @Override
    public int getHeight() {
        Page page = page();
        return Math.round(page.height() * page.scale());
    }

    @Override public boolean isHovered(double x, double y) {
        Page p = page();
        return x >= p.x() && x < p.x() + p.width() * p.scale()
                && y >= p.y() && y < p.y() + p.height() * p.scale();
    }

    public boolean scroll(double delta) {
        if (delta == 0) return false;
        int count = page().count();
        if (count < 2) return false;
        pageIndex = Math.clamp(pageIndex - (int) Math.signum(delta), 0, count - 1);
        return true;
    }

    record Page(List<QuestView> rows, int count, String footer, int width, int height,
                        float scale, int x, int y) {}

    Page page() {
        Minecraft mc = Minecraft.getInstance();
        int sw = Math.max(1, mc.getWindow().getGuiScaledWidth());
        int sh = Math.max(1, mc.getWindow().getGuiScaledHeight());
        var filter = ConfigManager.get().fishing.questsTypeFilter;
        if (lastFilter != filter) {
            lastFilter = filter;
            pageIndex = 0;
        }
        List<QuestView> all = buildViews();
        int line = mc.font.lineHeight + 1;
        int header = PADDING_Y * 2 + (WidgetUtils.showWidgetTitles() ? mc.font.lineHeight + 3 : 0);
        int row = ICON_SIZE;
        for (var view : all) row = Math.max(row, view.lines().size() * line);
        // Keep the same page boundaries when adjacent quests have different description lengths.
        int budget = (int) (sh * 0.5f / scale);
        int capacity = Math.clamp((budget - header - line) / (row + ROW_GAP), 1, MAX_ROWS);
        int count = Math.max(1, Math.ceilDiv(all.size(), capacity));
        pageIndex = Math.min(pageIndex, count - 1);
        int first = pageIndex * capacity;
        var rows = all.subList(first, Math.min(first + capacity, all.size()));
        String footer = count == 1 ? "" : (pageIndex + 1) + "/" + count + "  ·  Листать колёсиком в чате";
        int w = rows.isEmpty() ? EMPTY_WIDTH : Math.max(getUnscaledWidth(rows, mc), mc.font.width(footer) + PADDING_X * 2);
        int h = rows.isEmpty() ? EMPTY_HEIGHT : getUnscaledHeight(rows, mc) + (count > 1 ? line : 0);
        float fitted = Math.min(scale, Math.min((float) sw / w, (float) sh / h));
        return new Page(rows, count, footer, w, h, fitted,
                Math.clamp(startX, 0, sw - Math.round(w * fitted)),
                Math.clamp(startY, 0, sh - Math.round(h * fitted)));
    }

    @Override
    public String getDisplayName() {
        return "Fishing Quests";
    }

    private List<QuestView> buildViews() {
        Map<Integer, DwHourlyQuestProgress> progress = DiamondWorldProtocolClient.getHourlyQuestProgress();
        boolean showDescription = matchesDescription(ConfigManager.get().fishing.questsDescription);
        FishingQuestTypeFilter filter = ConfigManager.get().fishing.questsTypeFilter;
        var quests = DiamondWorldProtocolClient.getQuests();
        if (cachedFilter != filter || cachedDescription != showDescription || !quests.equals(cachedQuests)
                || cachedPrimary != WidgetTheme.TEXT_PRIMARY
                || cachedSoft != WidgetTheme.TEXT_SOFT) {
            cachedViews = quests.values().stream()
                .filter(quest -> quest.category() == DwQuest.Category.FISHING)
                .map(quest -> createView(normalizeType(quest.dimension().name()), quest.name(), quest.description(),
                        quest.progress(), quest.required(), showDescription, filter, false))
                .filter(java.util.Objects::nonNull)
                .sorted(ORDER).toList();
            cachedQuests = quests;
            cachedFilter = filter;
            cachedDescription = showDescription;
            cachedPrimary = WidgetTheme.TEXT_PRIMARY;
            cachedSoft = WidgetTheme.TEXT_SOFT;
        }
        if (progress.isEmpty()) return cachedViews;
        Map<Integer, DwHourlyQuestType> types = DiamondWorldProtocolClient.getHourlyQuestTypes();
        List<QuestView> result = new ArrayList<>(cachedViews);
        progress.values().stream()
                .filter(entry -> entry.remainingMillis() > 0L)
                .map(entry -> createView(types.get(entry.id()), entry, showDescription, filter))
                .filter(java.util.Objects::nonNull)
                .forEach(result::add);
        result.sort(ORDER);

        return result;
    }

    private QuestView createView(DwHourlyQuestType type, DwHourlyQuestProgress progress,
                                 boolean showDescription, FishingQuestTypeFilter filter) {
        if (type == null) {
            return null;
        }
        return createView(normalizeType(type.type()), type.name() + " " + formatRemaining(progress.remainingMillis()),
                type.lore(), progress.progress(), type.needed(), showDescription, filter, true);
    }

    private QuestView createView(String questType, String title, String description, int progress, int required,
                                 boolean showDescription, FishingQuestTypeFilter filter, boolean timed) {
        if (progress < 0 || filter != FishingQuestTypeFilter.ALL && !filter.name().equals(questType)) {
            return null;
        }

        List<QuestLine> lines = new ArrayList<>();
        lines.add(new QuestLine(title, WidgetTheme.TEXT_PRIMARY));
        boolean completed = progress >= required;
        if (!completed && showDescription && description != null && !description.isBlank()) {
            for (String line : wrap(description, 44)) {
                lines.add(new QuestLine(line, WidgetTheme.TEXT_SOFT));
            }
        }
        if (completed) {
            lines.add(new QuestLine("Claim reward", WidgetTheme.TEXT_PRIMARY));
        } else {
            lines.add(new QuestLine("Progress: " + progress + "/" + required, WidgetTheme.TEXT_SOFT));
        }
        return new QuestView(questType, List.copyOf(lines), completed ? 0 : timed || progress > 0 ? 1 : 2);
    }

    private int getUnscaledWidth(List<QuestView> quests, Minecraft mc) {
        int max = WidgetUtils.showWidgetTitles() ? mc.font.width("Fishing Quests") : 0;
        for (QuestView quest : quests) {
            for (QuestLine line : quest.lines()) {
                max = Math.max(max, ICON_SIZE + ICON_GAP + mc.font.width(line.text()));
            }
        }
        return max + PADDING_X * 2;
    }

    private int getUnscaledHeight(List<QuestView> quests, Minecraft mc) {
        int height = PADDING_Y * 2 + (WidgetUtils.showWidgetTitles() ? mc.font.lineHeight + 3 : 0);
        for (QuestView quest : quests) {
            height += Math.max(ICON_SIZE, quest.lines().size() * (mc.font.lineHeight + 1)) + ROW_GAP;
        }
        return height;
    }

    private static boolean matchesVisibility(FishingWidgetVisibility visibility) {
        Minecraft mc = Minecraft.getInstance();
        return switch (visibility) {
            case ALWAYS -> true;
            case FISHING_WARP -> DiamondWorldProtocolClient.isCurrentFishingLocation();
            case FISHING_ROD -> mc.player != null && mc.player.getMainHandItem().is(Items.FISHING_ROD);
        };
    }

    private static boolean matchesDescription(FishingQuestDescriptionMode mode) {
        Minecraft mc = Minecraft.getInstance();
        return switch (mode) {
            case ALWAYS -> true;
            case FISHING_WARP -> DiamondWorldProtocolClient.isCurrentFishingLocation();
            case FISHING_ROD -> mc.player != null && mc.player.getMainHandItem().is(Items.FISHING_ROD);
        };
    }

    private static String normalizeType(String value) {
        String normalized = value == null ? "NORMAL" : value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "NETHER", "END" -> normalized;
            default -> "NORMAL";
        };
    }

    private static int typeOrder(String type) {
        return switch (type) {
            case "NORMAL" -> 0;
            case "NETHER" -> 1;
            case "END" -> 2;
            default -> 3;
        };
    }

    private static String formatRemaining(long millis) {
        long totalSeconds = Math.max(0L, millis) / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return hours > 0L
                ? String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
                : String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }

    private static List<String> wrap(String text, int maxLength) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (!line.isEmpty() && line.length() + word.length() + 1 > maxLength) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) {
                line.append(' ');
            }
            line.append(word);
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    private boolean isEditorPreview() {
        return Minecraft.getInstance().gui.screen() instanceof HudEditingScreen;
    }

    private static int questNumber(String title) {
        int mark = title.lastIndexOf('№');
        if (mark < 0) return Integer.MAX_VALUE;
        try { return Integer.parseInt(title.substring(mark + 1).strip()); }
        catch (NumberFormatException ignored) { return Integer.MAX_VALUE; }
    }

    private static final Comparator<QuestView> ORDER = Comparator.comparingInt(QuestView::priority)
            .thenComparingInt(view -> typeOrder(view.type()))
            .thenComparingInt(view -> questNumber(view.lines().getFirst().text()))
            .thenComparing(view -> view.lines().getFirst().text());

    record QuestView(String type, List<QuestLine> lines, int priority) {
    }

    record QuestLine(String text, int color) {
    }
}
