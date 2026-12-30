package pl.autokit;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import java.util.*;

public class ConfigScreen extends Screen {
    private static final int W = 320, H = 200;
    private static final int[] ACCENTS = {0xFF8B5CF6, 0xFF22C55E, 0xFF3B82F6, 0xFFEF4444, 0xFFF59E0B, 0xFFEC4899};
    private static final String[] ACCENT_NAMES = {"Fiolet", "Zielony", "Niebieski", "Czerwony", "Pomarańczowy", "Różowy"};
    private static final int[] BACKGROUNDS = {0xF0161622, 0xF0000000, 0xF02B2D31, 0xF00F1F33};
    private static final String[] BG_NAMES = {"Granat", "Czarny", "Szary", "Morski"};
    private static final String[] TABS = {"Główne", "Czas", "Przedmioty", "Wygląd"};
    private static final Item[] ITEMS = {Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
            Items.TOTEM_OF_UNDYING, Items.ARROW, Items.COOKED_BEEF, Items.EXPERIENCE_BOTTLE, Items.OBSIDIAN};
    private static int tab = 0;

    private record Button(int x, int y, int w, int h, Runnable action) { }
    private final List<Button> buttons = new ArrayList<>();
    private DrawContext ctx;
    private int mx, my;

    public ConfigScreen() { super(Text.literal("AutoKit")); }

    private Config c() { return AutoKit.config; }
    private float factor() {
        // nie pozwalamy, zeby okno wyszlo poza ekran
        return Math.min(c().scale / 100f, Math.min((float) width / W, (float) height / H));
    }
    private int left() { return (int) ((width / factor() - W) / 2); }
    private int top() { return (int) ((height / factor() - H) / 2); }
    private int accent() { return ACCENTS[Math.floorMod(c().accent, ACCENTS.length)]; }

    private void button(int x, int y, int w, String label, boolean active, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 20;
        ctx.fill(x, y, x + w, y + 20, active ? accent() : hover ? 0xFF4A4A5E : 0xFF2E2E3E);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 6, 0xFFFFFFFF);
        buttons.add(new Button(x, y, w, 20, action));
    }

    private void stepper(int y, String label, String value, Runnable minus, Runnable plus) {
        int x = left() + 20;
        ctx.drawTextWithShadow(textRenderer, label, x, y + 6, 0xFFDDDDDD);
        button(x + 140, y, 24, "-", false, minus);
        ctx.drawCenteredTextWithShadow(textRenderer, value, x + 210, y + 6, 0xFFFFFFFF);
        button(x + 256, y, 24, "+", false, plus);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ctx = context;
        float f = factor();
        mx = (int) (mouseX / f);
        my = (int) (mouseY / f);
        buttons.clear();
        context.fill(0, 0, width, height, 0x80000000);
        context.getMatrices().push();
        context.getMatrices().scale(f, f, 1);
        int x = left(), y = top();
        context.fill(x, y, x + W, y + H, BACKGROUNDS[Math.floorMod(c().background, BACKGROUNDS.length)]);
        context.fill(x, y, x + W, y + 3, accent());
        context.drawCenteredTextWithShadow(textRenderer, "AutoKit", x + W / 2, y + 10, accent());
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            button(x + 8 + i * 77, y + 26, 73, TABS[i], tab == i, () -> tab = t);
        }
        if (tab == 0) {
            button(x + 60, y + 65, 200, c().enabled ? "Automat: WŁĄCZONY" : "Automat: WYŁĄCZONY", c().enabled,
                    () -> { c().enabled = !c().enabled; if (c().enabled) AutoKit.runNow(); });
            button(x + 60, y + 92, 200, "Odbierz teraz (gdy włączony)", false, () -> { AutoKit.runNow(); close(); });
            context.drawCenteredTextWithShadow(textRenderer,
                    "Następny odbiór za: " + (c().enabled ? AutoKit.countdown / 20 + " s" : "-"), x + W / 2, y + 130, 0xFFDDDDDD);
            context.drawCenteredTextWithShadow(textRenderer, "Komenda: /" + c().command, x + W / 2, y + 148, 0xFF999999);
        } else if (tab == 1) {
            stepper(y + 65, "Co ile odbierać", c().intervalSeconds + " s",
                    () -> setInterval(-10), () -> setInterval(10));
            stepper(y + 95, "Opóźnienie kliknięć", c().delayTicks + " tick",
                    () -> c().delayTicks = Math.max(2, c().delayTicks - 2),
                    () -> c().delayTicks = Math.min(40, c().delayTicks + 2));
        } else if (tab == 2) {
            context.drawCenteredTextWithShadow(textRenderer, "Zaznaczone = odbierane", x + W / 2, y + 56, 0xFFDDDDDD);
            for (int i = 0; i < ITEMS.length; i++) {
                String id = Registries.ITEM.getId(ITEMS[i]).toString();
                int bx = x + 48 + (i % 4) * 58, by = y + 70 + (i / 4) * 26;
                button(bx, by, 50, "", c().items.contains(id), () -> { if (!c().items.remove(id)) c().items.add(id); });
                context.drawItem(new ItemStack(ITEMS[i]), bx + 17, by + 2);
            }
            stepper(y + 130, "Preferowany slot", String.valueOf(c().slot),
                    () -> c().slot = Math.max(0, c().slot - 1), () -> c().slot = Math.min(53, c().slot + 1));
        } else {
            stepper(y + 65, "Wielkość okna", c().scale + "%",
                    () -> c().scale = Math.max(60, c().scale - 10), () -> c().scale = Math.min(160, c().scale + 10));
            stepper(y + 95, "Kolor akcentu", ACCENT_NAMES[Math.floorMod(c().accent, ACCENTS.length)],
                    () -> c().accent = Math.floorMod(c().accent - 1, ACCENTS.length),
                    () -> c().accent = Math.floorMod(c().accent + 1, ACCENTS.length));
            stepper(y + 125, "Kolor tła", BG_NAMES[Math.floorMod(c().background, BACKGROUNDS.length)],
                    () -> c().background = Math.floorMod(c().background - 1, BACKGROUNDS.length),
                    () -> c().background = Math.floorMod(c().background + 1, BACKGROUNDS.length));
        }
        button(x + 110, y + 172, 100, "Zapisz i zamknij", false, this::close);
        context.getMatrices().pop();
    }

    private void setInterval(int d) { c().intervalSeconds = Math.max(10, Math.min(3600, c().intervalSeconds + d)); }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        double x = mouseX / factor(), y = mouseY / factor();
        for (Button b : List.copyOf(buttons)) {
            if (x >= b.x && x < b.x + b.w && y >= b.y && y < b.y + b.h) { b.action.run(); return true; }
        }
        return false;
    }

    @Override
    public void close() { c().save(); super.close(); }

    @Override
    public boolean shouldPause() { return false; }
}
