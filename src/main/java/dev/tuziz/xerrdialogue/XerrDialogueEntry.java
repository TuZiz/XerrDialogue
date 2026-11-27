package dev.tuziz.xerrdialogue;

import com.typewritermc.basic.entries.dialogue.SpokenDialogueEntry;
import com.typewritermc.core.entries.Ref;
import com.typewritermc.core.interaction.InteractionContext;
import com.typewritermc.engine.paper.entry.Criteria;
import com.typewritermc.engine.paper.entry.Modifier;
import com.typewritermc.engine.paper.entry.TriggerableEntry;
import com.typewritermc.engine.paper.entry.dialogue.DialogueMessenger;
import com.typewritermc.engine.paper.entry.entries.DialogueEntry;
import com.typewritermc.engine.paper.entry.entries.SpeakerEntry;
import com.typewritermc.engine.paper.entry.entries.Var;
import java.time.Duration;
import java.util.List;
import org.bukkit.entity.Player;

public final class XerrDialogueEntry implements DialogueEntry {
    private String id;
    private String name;
    private List<Criteria> criteria;
    private List<Modifier> modifiers;
    private List<Ref<TriggerableEntry>> triggers;
    private Ref<SpeakerEntry> speaker;
    private Var<String> text;
    private Var<Duration> duration;
    private String hint;
    private String step;
    private String controls;
    private String reveal;
    private String layout;
    private Boolean leftClick;

    @Override public String getId() { return id; }
    @Override public String getName() { return name; }
    @Override public List<Criteria> getCriteria() { return criteria; }
    @Override public List<Modifier> getModifiers() { return modifiers; }
    @Override public List<Ref<TriggerableEntry>> getTriggers() { return triggers; }
    @Override public Ref<SpeakerEntry> getSpeaker() { return speaker; }

    @Override
    public DialogueMessenger<?> messenger(Player player, InteractionContext context) {
        String selectedLayout = layout == null || layout.isBlank() ? "xerrdialogue_spoken" : layout;
        boolean click = !Boolean.FALSE.equals(leftClick);
        var footer = new XerrDialoguePanel.Footer(step, controls, reveal, hint, click);
        if (XerrDialoguePanel.available(player, selectedLayout)) {
            return new XerrDialogueMessenger(player, context, this, text, duration, footer, selectedLayout, click);
        }
        // Keep Typewriter's own renderer and input path for clients without the HUD.
        return new SpokenDialogueEntry(id, name, criteria, modifiers, triggers, speaker,
                text, duration).messenger(player, context);
    }
}
