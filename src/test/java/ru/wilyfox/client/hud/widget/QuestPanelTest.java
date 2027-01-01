package ru.wilyfox.client.hud.widget;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestPanelTest {
    private static Component row(String label) {
        return Component.empty().append("\uF801").append(label).append("\uF802");
    }

    @Test void onlyQuestRowsMoveOutOfBossText() {
        var block = Component.empty().append(row("\uE163Mine")).append(row("ore")).append(row("7/10"));
        var name = Component.literal("Boss").append(block).append(" 50%");
        var parsed = QuestPanel.read(name);
        assertEquals(java.util.List.of("Mine ore", "7/10"), parsed.lines());
        assertEquals("Boss 50%", parsed.remaining().getString());
        assertTrue(name.getString().contains("7/10"));
        assertTrue(QuestPanel.read(Component.literal("Normal")).lines().isEmpty());
    }
}
