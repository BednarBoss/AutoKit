package pl.autokit;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public class AutoKit implements ClientModInitializer {
    public static Config config;
    private enum State { IDLE, WAIT_MENU, WAIT_ITEMS }
    private static State state = State.IDLE;
    public static int countdown = 40;
    private static int wait, timeout, menuSyncId;
    private static final Set<String> taken = new HashSet<>();

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autokit.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.autokit"));
        ClientPlayConnectionEvents.JOIN.register((h, s, c) -> { state = State.IDLE; countdown = 100; });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new ConfigScreen());
            tick(client);
        });
    }

    public static void runNow() { countdown = 0; state = State.IDLE; }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.interactionManager == null) return;
        if (countdown > 0) countdown--;

        if (state == State.IDLE) {
            if (!config.enabled || countdown > 0) return;
            if (mc.currentScreen != null && !(mc.currentScreen instanceof GameMenuScreen)) return;
            countdown = config.intervalSeconds * 20;
            mc.player.networkHandler.sendChatCommand(config.command);
            state = State.WAIT_MENU;
            wait = config.delayTicks;
            timeout = 100;
            taken.clear();
            return;
        }

        if (--timeout <= 0) { finish(mc, "nie znaleziono przedmiotu w menu"); return; }
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return;
        if (wait > 0) { wait--; return; }
        ScreenHandler handler = screen.getScreenHandler();

        if (state == State.WAIT_MENU) {
            int slot = find(handler, config.kitIcon, -1);
            if (slot < 0) return;
            menuSyncId = handler.syncId;
            click(mc, handler, slot);
            state = State.WAIT_ITEMS;
            wait = config.delayTicks;
            timeout = 100;
        } else {
            // czekamy, az serwer faktycznie podmieni menu
            if (handler.syncId == menuSyncId && find(handler, config.kitIcon, -1) >= 0) return;
            for (String id : config.items) {
                if (taken.contains(id)) continue;
                int slot = find(handler, id, config.slot);
                if (slot < 0) continue;
                click(mc, handler, slot);
                taken.add(id);
                wait = config.delayTicks;
                if (taken.size() >= config.items.size()) state = State.WAIT_ITEMS;
                return;
            }
            if (!taken.isEmpty()) finish(mc, null);
        }
    }

    /** Szuka tylko w oknie kitu, nigdy w ekwipunku gracza. */
    private static int find(ScreenHandler h, String id, int preferred) {
        int size = h.slots.size() - 36;
        if (preferred >= 0 && preferred < size && is(h, preferred, id)) return preferred;
        for (int i = 0; i < size; i++) if (is(h, i, id)) return i;
        return -1;
    }

    private static boolean is(ScreenHandler h, int slot, String id) {
        var stack = h.getSlot(slot).getStack();
        return !stack.isEmpty() && Registries.ITEM.getId(stack.getItem()).toString().equals(id);
    }

    private static void click(MinecraftClient mc, ScreenHandler h, int slot) {
        mc.interactionManager.clickSlot(h.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
    }

    private static void finish(MinecraftClient mc, String error) {
        state = State.IDLE;
        if (mc.currentScreen instanceof HandledScreen<?>) mc.player.closeHandledScreen();
        if (error != null) mc.player.sendMessage(Text.literal("[AutoKit] " + error), false);
    }
}
