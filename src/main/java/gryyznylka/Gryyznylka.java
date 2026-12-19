package gryyznylka;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Properties;

public class Gryyznylka implements ClientModInitializer {

    public static final int ACCENT = 0xFFB6A1FF;
    public static final int WHITE = 0xFFE8E7EF;
    public static final int MUTED = 0xFF96939F;

    public static final LinkedHashMap<String, Boolean> modules =
        new LinkedHashMap<>();

    private static final Path CONFIG =
        FabricLoader.getInstance()
            .getConfigDir()
            .resolve("gryyznylka.properties");

    private static final DateTimeFormatter TIME =
        DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void onInitializeClient() {

        modules.put("Watermark", true);
        modules.put("Coordinates", true);
        modules.put("Speedometer", true);
        modules.put("Keybinds", true);
        modules.put("Clock", true);
        modules.put("Crosshair", false);
        modules.put("Armor HUD", true);
        modules.put("Health HUD", true);

        load();

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "Gryyznylka Menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ClickGUI());
                }
            }
        });

        HudElementRegistry.addLast(
            Identifier.of("gryyznylka", "hud"),
            (context, tickCounter) -> renderHud(context)
        );
    }

    public static boolean enabled(String name) {
        return modules.getOrDefault(name, false);
    }

    public static void toggle(String name) {
        modules.put(name, !enabled(name));
        save();
    }

    private static void save() {
        try {
            Properties props = new Properties();

            modules.forEach((name, value) ->
                props.setProperty(name, value.toString())
            );

            Files.createDirectories(CONFIG.getParent());

            try (var output = Files.newOutputStream(CONFIG)) {
                props.store(output, "Gryyznylka Client");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void load() {

        if (!Files.exists(CONFIG)) {
            return;
        }

        try (var input = Files.newInputStream(CONFIG)) {

            Properties props = new Properties();
            props.load(input);

            modules.replaceAll((name, value) ->
                Boolean.parseBoolean(
                    props.getProperty(name, value.toString())
                )
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void rounded(
        DrawContext ctx,
        int x, int y,
        int w, int h,
        int radius, int color
    ) {
        if (w <= 0 || h <= 0) {
            return;
        }

        int r = Math.min(radius, Math.min(w, h) / 2);

        ctx.fill(x, y + r, x + w, y + h - r, color);

        for (int i = 0; i < r; i++) {

            double dy = r - i - 0.5;

            int offset = (int) Math.round(
                r - Math.sqrt(r * r - dy * dy)
            );

            ctx.fill(
                x + offset,
                y + i,
                x + w - offset,
                y + i + 1,
                color
            );

            ctx.fill(
                x + offset,
                y + h - i - 1,
                x + w - offset,
                y + h - i,
                color
            );
        }
    }

    public static void panel(
        DrawContext ctx,
        int x, int y,
        int w, int h
    ) {
        rounded(
            ctx, x - 2, y - 2,
            w + 4, h + 4,
            9, 0x22000000
        );

        rounded(
            ctx, x - 1, y - 1,
            w + 2, h + 2,
            8, 0x443E305E
        );

        rounded(
            ctx, x, y,
            w, h,
            7, 0xE617161E
        );

        int c = ACCENT;

        ctx.fill(x + 4, y, x + 10, y + 1, c);
        ctx.fill(x, y + 4, x + 1, y + 9, c);

        ctx.fill(
            x + w - 10, y,
            x + w - 4, y + 1, c
        );

        ctx.fill(
            x + w - 1, y + 4,
            x + w, y + 9, c
        );

        ctx.fill(
            x + 4, y + h - 1,
            x + 10, y + h, c
        );

        ctx.fill(
            x, y + h - 9,
            x + 1, y + h - 4, c
        );

        ctx.fill(
            x + w - 10, y + h - 1,
            x + w - 4, y + h, c
        );

        ctx.fill(
            x + w - 1, y + h - 9,
            x + w, y + h - 4, c
        );
    }

    private static void renderHud(DrawContext ctx) {

        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player == null || mc.options.hudHidden) {
            return;
        }

        var player = mc.player;
        var font = mc.textRenderer;

        int width = ctx.getScaledWindowWidth();
        int height = ctx.getScaledWindowHeight();

        // Watermark

        if (enabled("Watermark")) {

            int ping = 0;

            if (mc.getNetworkHandler() != null) {

                var entry = mc.getNetworkHandler()
                    .getPlayerListEntry(player.getUuid());

                if (entry != null) {
                    ping = entry.getLatency();
                }
            }

            String brand = "Gryyznylka";

            String info =
                player.getName().getString()
                + " | " + mc.getCurrentFps()
                + " FPS | " + ping + " ms";

            int brandWidth = font.getWidth(brand);
            int infoWidth = font.getWidth(info);

            panel(
                ctx, 7, 7,
                brandWidth + infoWidth + 30,
                22
            );

            ctx.drawText(
                font, brand,
                15, 14,
                ACCENT, false
            );

            ctx.drawText(
                font, info,
                25 + brandWidth, 14,
                WHITE, false
            );
        }

        // Keybinds

        if (enabled("Keybinds")) {

            panel(ctx, 7, 40, 145, 45);

            ctx.drawText(
                font, "Keybinds",
                16, 47,
                ACCENT, false
            );

            ctx.fill(
                15, 59,
                144, 60,
                0xFF302D3B
            );

            ctx.drawText(
                font, "Menu",
                16, 67,
                WHITE, false
            );

            ctx.drawText(
                font, "RSHIFT",
                100, 67,
                ACCENT, false
            );
        }

        // Coordinates and Speedometer

        String coordinates = "";

        if (enabled("Coordinates")) {

            coordinates = String.format(
                Locale.ROOT,
                "X %d  Y %d  Z %d",
                player.getBlockX(),
                player.getBlockY(),
                player.getBlockZ()
            );
        }

        if (enabled("Speedometer")) {

            double speed = Math.hypot(
                player.getVelocity().x,
                player.getVelocity().z
            ) * 20;

            if (!coordinates.isEmpty()) {
                coordinates += " | ";
            }

            coordinates += String.format(
                Locale.ROOT,
                "%.2f bps",
                speed
            );
        }

        if (!coordinates.isEmpty()) {

            panel(
                ctx, 7, height - 29,
                font.getWidth(coordinates) + 18,
                22
            );

            ctx.drawText(
                font, coordinates,
                16, height - 22,
                WHITE, false
            );
        }

        // Clock

        if (enabled("Clock")) {

            String time = LocalTime.now().format(TIME);

            int w = font.getWidth(time) + 18;

            panel(
                ctx,
                width - w - 7,
                7,
                w, 22
            );

            ctx.drawText(
                font, time,
                width - w + 2,
                14,
                ACCENT, false
            );
        }

        // Armor HUD

        if (enabled("Armor HUD")) {

            String armor = "Armor: " + player.getArmor();

            int w = font.getWidth(armor) + 18;

            panel(
                ctx,
                width - w - 7,
                height - 29,
                w, 22
            );

            ctx.drawText(
                font, armor,
                width - w + 2,
                height - 22,
                WHITE, false
            );
        }

        // Health HUD

        if (enabled("Health HUD")) {

            String hp = String.format(
                Locale.ROOT,
                "%.1f HP",
                player.getHealth()
            );

            int w = 100;
            int x = width / 2 - w / 2;
            int y = height - 80;

            panel(ctx, x, y, w, 26);

            ctx.drawText(
                font, hp,
                x + 8, y + 5,
                WHITE, false
            );

            float progress = Math.max(
                0f,
                Math.min(
                    1f,
                    player.getHealth()
                        / Math.max(1f, player.getMaxHealth())
                )
            );

            rounded(
                ctx,
                x + 8, y + 17,
                84, 4,
                2, 0xFF373241
            );

            int bar = (int) (84 * progress);

            if (bar > 0) {
                rounded(
                    ctx,
                    x + 8, y + 17,
                    bar, 4,
                    2, ACCENT
                );
            }
        }

        // Custom Crosshair

        if (enabled("Crosshair")) {

            int x = width / 2;
            int y = height / 2;

            ctx.fill(
                x - 5, y,
                x - 1, y + 1,
                ACCENT
            );

            ctx.fill(
                x + 2, y,
                x + 6, y + 1,
                ACCENT
            );

            ctx.fill(
                x, y - 5,
                x + 1, y - 1,
                ACCENT
            );

            ctx.fill(
                x, y + 2,
                x + 1, y + 6,
                ACCENT
            );
        }
    }
}
