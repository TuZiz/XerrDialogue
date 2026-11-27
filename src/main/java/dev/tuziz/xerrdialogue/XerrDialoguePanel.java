package dev.tuziz.xerrdialogue;

import com.google.gson.JsonParser;
import com.hiusers.xerr.api.XerrAPI;
import com.hiusers.xerr.api.builder.ComponentBuilder;
import com.hiusers.xerr.api.container.BossbarHudRenderer;
import com.hiusers.xerr.api.font.PositionedText;
import java.util.Map;
import java.util.Objects;
import java.util.HashMap;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

final class XerrDialoguePanel {
    record Footer(String step, String controls, String reveal, String advance, boolean click) {
        Footer {
            step = Objects.requireNonNullElse(step, "");
            controls = defaultText(controls, click ? "controls.click" : "controls.sneak");
            advance = defaultText(advance, "advance");
            reveal = defaultText(reveal, "reveal");
        }
    }
    private static final String SLOT = "xerrdialogue:spoken";
    // Accessed only on Paper's main thread. An old entry cannot remove its successor's frame.
    private static final Map<UUID,Object> owners = new HashMap<>();
    private static final LegacyComponentSerializer XERR_COLOR_TRANSPORT =
            LegacyComponentSerializer.builder().hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private static final ResourceBundle DEFAULTS = ResourceBundle.getBundle("lang.messages", Locale.ROOT);

    private static String defaultText(String value, String key) {
        return value == null || value.isBlank() ? DEFAULTS.getString(key) : value;
    }

    static boolean available(Player player, String layout) {
        if (!player.hasResourcePack() || !Bukkit.getPluginManager().isPluginEnabled("Xerr")) return false;
        try {
            return XerrAPI.get().layouts().exists(layout);
        } catch (RuntimeException | LinkageError error) {
            log("resolve layout", error);
            return false;
        }
    }

    static String plain(String text) {
        return PlainTextComponentSerializer.plainText().serialize(MiniMessage.miniMessage().deserialize(text));
    }

    // Panel layers are rendered and removed on the Paper main thread.
    static boolean render(Player player, Object owner, String layout, String title, String body, Footer footer, boolean complete) {
        if (!available(player, layout)) return false;
        try {
            String positioned = positioned(player, layout, title, body, footer, complete);
            if (positioned == null) return false;
            BossbarHudRenderer.INSTANCE.appendLayoutRaw(player, SLOT, positioned);
            owners.put(player.getUniqueId(), owner);
            return true;
        } catch (RuntimeException | LinkageError error) {
            log("render layout for " + player.getUniqueId(), error);
            return false;
        }
    }

    static boolean fits(String title, String body) {
        String[] lines = body.split("\\R", -1);
        return title.codePointCount(0, title.length()) <= 26 && !title.contains("\n") && !title.contains("\r")
                && lines.length <= 2
                && java.util.Arrays.stream(lines).allMatch(line -> line.codePointCount(0,line.length()) <= 26);
    }

    static String positioned(Player player, String layout, String title, String body, Footer footer, boolean complete) {
        String[] lines = body.split("\\R", 2);
        Map<String, String> values = Map.of("speaker", xerrColor(title, 0xAEE8F5),
                "line1", xerrColor(lines[0], 0xEEF3FC),
                "line2", lines.length == 2 ? xerrColor(lines[1], 0xEEF3FC) : "",
                "step", xerrColor(footer.step(), 0xA9B9CC),
                "controls", xerrColor(footer.controls(), 0xA9B9CC),
                "hint", xerrColor(complete ? footer.advance() : footer.reveal(), complete ? 0xB7E9AA : 0xD2DCEA));
        String source = XerrAPI.get().layouts().renderString(player, layout, values, true, "bossbar:" + SLOT);
        if (source == null) return null;
        String raw = ComponentBuilder.INSTANCE.buildRaw(source);
        return PositionedText.INSTANCE.render(JsonParser.parseString(raw), Map.of(), 255, 0);
    }

    private static String xerrColor(String value, int rgb) {
        return XERR_COLOR_TRANSPORT.serialize(Component.text(value, TextColor.color(rgb)));
    }

    static void remove(Player player, Object owner) {
        if (!owners.remove(player.getUniqueId(), owner) || !player.isOnline()
                || !Bukkit.getPluginManager().isPluginEnabled("Xerr")) return;
        try {
            BossbarHudRenderer.INSTANCE.removeLayout(player, SLOT);
        } catch (RuntimeException | LinkageError error) {
            log("remove layout for " + player.getUniqueId(), error);
        }
    }

    static void sendChat(Player player, Object owner, String source, Footer footer) {
        remove(player, owner);
        player.sendMessage(MiniMessage.miniMessage().deserialize(source));
        String hint = footer.controls().isEmpty() ? footer.advance() : footer.controls() + "  ·  " + footer.advance();
        player.sendMessage(Component.text(hint, TextColor.color(0xCBE594)));
    }

    private static void log(String operation, Throwable error) {
        Bukkit.getLogger().log(Level.WARNING, "XerrDialogue: " + operation, error);
    }
}
