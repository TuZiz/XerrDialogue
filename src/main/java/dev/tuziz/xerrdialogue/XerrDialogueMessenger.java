package dev.tuziz.xerrdialogue;

import static com.typewritermc.engine.paper.TypewriterPaperPluginKt.getPlugin;

import com.typewritermc.core.interaction.InteractionContext;
import com.typewritermc.engine.paper.entry.dialogue.DialogueMessenger;
import com.typewritermc.engine.paper.entry.dialogue.MessengerState;
import com.typewritermc.engine.paper.entry.dialogue.TickContext;
import com.typewritermc.engine.paper.entry.entries.Var;
import com.typewritermc.engine.paper.interaction.Confirmation;
import com.typewritermc.engine.paper.interaction.ConfirmationKey;
import com.typewritermc.engine.paper.interaction.ConfirmationsKt;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import java.time.Duration;
import kotlin.Unit;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

final class XerrDialogueMessenger extends DialogueMessenger<XerrDialogueEntry> {
    private final InteractionContext context;
    private final Var<String> text;
    private final Var<Duration> duration;
    private final XerrDialoguePanel.Footer footer;
    private final String layout;
    private final boolean leftClick;
    private final Object owner = new Object();
    private Confirmation confirmation;
    private String source;
    private String title;
    private String body;
    private long durationMillis;
    private int sent = -1;
    private volatile boolean animationComplete;
    private volatile boolean disposed;
    private volatile boolean usingChat;

    XerrDialogueMessenger(Player player, InteractionContext context, XerrDialogueEntry entry,
                          Var<String> text, Var<Duration> duration, XerrDialoguePanel.Footer footer,
                          String layout, boolean leftClick) {
        super(player, context, entry);
        this.context = context;
        this.text = text;
        this.duration = duration;
        this.footer = footer;
        this.layout = layout;
        this.leftClick = leftClick;
    }

    @Override public boolean getAnimationComplete() { return animationComplete; }
    @Override public void setAnimationComplete(boolean complete) { animationComplete = complete; }

    @Override
    public void init() {
        super.init();
        source = text.get(getPlayer(), context);
        title = XerrDialoguePanel.plain(getEntry().getSpeakerDisplayName().get(getPlayer(), context));
        body = XerrDialoguePanel.plain(source);
        durationMillis = Math.max(0, duration.get(getPlayer(), context).toMillis());
        confirmation = ConfirmationsKt.awaitConfirmation(getPlayer(), ConfirmationKey.SNEAK, () -> {
            confirm();
            return Unit.INSTANCE;
        });
    }

    @EventHandler
    public void swing(PlayerArmSwingEvent event) {
        if (!captures(event.getPlayer()) || event.getHand() != EquipmentSlot.HAND) return;
        event.setCancelled(true);
        confirm();
    }

    @EventHandler
    public void attack(PrePlayerAttackEntityEvent event) {
        if (captures(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler
    public void hitBlock(PlayerInteractEvent event) {
        if (captures(event.getPlayer()) && event.getAction() == Action.LEFT_CLICK_BLOCK)
            event.setCancelled(true);
    }

    private boolean captures(Player player) {
        return leftClick && !disposed && getState() == MessengerState.RUNNING
                && player.getUniqueId().equals(getPlayer().getUniqueId());
    }

    private synchronized void confirm() {
        if (!disposed && getState() == MessengerState.RUNNING) completeOrFinish();
    }

    @Override
    public void tick(TickContext tick) {
        if (getState() != MessengerState.RUNNING) return;
        long elapsed = tick.getPlayTime().toMillis();
        int length = body.codePointCount(0, body.length());
        int visible = animationComplete || elapsed >= durationMillis ? length
                : (int) (length * (elapsed / (double) durationMillis));
        boolean complete = visible == length;
        if (complete) animationComplete = true;
        if (visible == sent) return;
        sent = visible;
        String partial = body.substring(0, body.offsetByCodePoints(0, visible));
        onMain(() -> {
            if (disposed || usingChat || !getPlayer().isOnline()) return;
            if (!XerrDialoguePanel.fits(title,body)
                    || !XerrDialoguePanel.render(getPlayer(),owner,layout,title,partial,footer,complete)) {
                usingChat = true;
                animationComplete = true;
                XerrDialoguePanel.sendChat(getPlayer(), owner, source, footer);
            }
        });
    }

    @Override
    public void dispose() {
        disposed = true;
        super.dispose();
        if (confirmation != null) confirmation.dispose();
        onMain(() -> XerrDialoguePanel.remove(getPlayer(),owner));
    }

    private static void onMain(Runnable action) {
        if (Bukkit.isPrimaryThread()) action.run();
        else if (getPlugin().isEnabled()) Bukkit.getScheduler().runTask(getPlugin(),action);
    }
}
