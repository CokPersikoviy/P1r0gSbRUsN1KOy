package ru.wilyfox.client.hud.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.IdentityHashMap;
import net.minecraft.network.chat.Component;
import ru.wilyfox.client.hud.config.WidgetCatalog;

public record QuestPanel(Component remaining, List<String> lines) {
    private static final char MARK = '\uE163';
    private static final IdentityHashMap<Component, QuestPanel> cache = new IdentityHashMap<>();

    public static Component bossText(Component name) {
        return WidgetCatalog.ACTIVE_QUEST.isAdded() ? read(name).remaining() : name;
    }

    static QuestPanel read(Component name) {
        if (cache.size() >= 32) cache.clear();
        return cache.computeIfAbsent(name, QuestPanel::parse);
    }

    private static boolean row(Component node) {
        var parts = node.getSiblings();
        return parts.size() >= 3 && parts.getFirst().getStyle().getFont().equals(parts.getLast().getStyle().getFont());
    }

    private static QuestPanel parse(Component node) {
        if (node.getString().indexOf(MARK) < 0) return new QuestPanel(node, List.of());
        var children = node.getSiblings();
        for (int i = 0; i < children.size(); i++) {
            var child = children.get(i);
            if (child.getString().indexOf(MARK) < 0) continue;
            var nested = parse(child);
            var rest = node.plainCopy().setStyle(node.getStyle());
            if (!nested.lines().isEmpty()) {
                for (int j = 0; j < children.size(); j++)
                    rest.append(j == i ? nested.remaining() : children.get(j));
                return new QuestPanel(rest, nested.lines());
            }
            if (!row(child)) continue;
            var text = new ArrayList<String>();
            int end = i;
            while (end < children.size() && row(children.get(end))) {
                String line = children.get(end++).getString().replaceAll("[\uF800-\uF8FF\uE163]", "").strip();
                if (!line.isEmpty()) {
                    if (end == i + 2 && !text.isEmpty()) text.set(0, text.getFirst() + " " + line);
                    else text.add(line);
                }
            }
            if (text.isEmpty()) continue;
            for (int j = 0; j < children.size(); j++)
                if (j < i || j >= end) rest.append(children.get(j));
            return new QuestPanel(rest, List.copyOf(text));
        }
        return new QuestPanel(node, List.of());
    }
}
