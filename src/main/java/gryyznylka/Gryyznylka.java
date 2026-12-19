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

    public static final String VERSION = "1.1";

    public static final int ACCENT = 0xFFB6A1FF;
    public static final int WHITE = 0xFFE8E7EF;
    public static final int MUTED = 0xFF96939F;
    public static final int BACKGROUND = 0xE617161E;

    public static final LinkedHashMap<String, Boolean> modules =
        new LinkedHashMap<>();

    private static final Path CONFIG =
        FabricLoader.getInstance()
            .getConfigDir()
            .resolve("gryyznylka.properties");

    private static final DateTimeFormatter TIME =
        DateTimeFormatter.ofPattern("HH:mm:ss");

    private static String notification = "";
    private static long notificationTime = 0;
    private static boolean notificationState = false;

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
        modules.put("Notifications", true);

        VisualCombat.register();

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
            (context, tickCounter) -> {
                renderHud(context);
                VisualCombat.render(context);
                renderNotification(context);
            }
        );
    }

    public static boolean enabled(String name) {
        return modules.getOrDefault(name, false);
    }

    public static void toggle(String name) {

        boolean state = !enabled(name);

        modules.put(name, state);

        if (state && name.equals("Crosshair")) {
            modules.put("DynamicCrosshair", false);
        }

        if (state && name.equals("DynamicCrosshair")) {
            modules.put("Crosshair", false);
        }

        notification = name;
        notificationState = state;
        notificationTime = System.currentTimeMillis();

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
                props.store(output, "Gryyznylka Client 1.1");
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
        int x,
        int y,
        int w,
        int h,
        int radius,
        int color
    ) {

        if (w <= 0 || h <= 0) {
            return;
        }

        int r = Math.min(
            radius,
            Math.min(w, h) / 2
        );

        ctx.fill(
            x,
            y + r,
            x + w,
            y + h - r,
            color
        );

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
        int x,
        int y,
        int w,
        int h
    ) {

        // Shadow

        rounded(
            ctx,
            x - 3, y - 3,
            w + 6, h + 6,
            10, 0x18000000
        );

        rounded(
            ctx,
            x - 2, y - 2,
            w + 4, h + 4,
            9, 0x25000000
        );

        // Purple outline

        rounded(
            ctx,
            x - 1, y - 1,
            w + 2, h + 2,
            8, 0x553D3259
        );

        // Main background

        rounded(
            ctx,
            x, y,
            w, h,
            7, BACKGROUND
        );

        int c = ACCENT;

        // Top left

        ctx.fill(
            x + 4, y,
            x + 10, y + 1,
            c
        );

        ctx.fill(
            x, y + 4,
            x + 1, y + 9,
            c
        );

        // Top right

        ctx.fill(
            x + w - 10, y,
            x + w - 4, y + 1,
            c
        );

        ctx.fill(
            x + w - 1, y + 4,
            x + w, y + 9,
            c
        );

        // Bottom left

        ctx.fill(
            x + 4, y + h - 1,
            x + 10, y + h,
            c
        );

        ctx.fill(
            x, y + h - 9,
            x + 1, y + h - 4,
            c
        );

        // Bottom right

        ctx.fill(
            x + w - 10, y + h - 1,
            x + w - 4, y + h,
            c
        );

        ctx.fill(
            x + w - 1, y + h - 9,
            x + w, y + h - 4,
            c
        );
    }

    private static void renderNotification(DrawContext ctx) {

        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player == null || mc.options.hudHidden) {
            return;
        }

        if (!enabled("Notifications")) {
            return;
        }

        long elapsed =
            System.currentTimeMillis() - notificationTime;

        if (elapsed >= 2200 || notification.isEmpty()) {
            return;
        }

        var font = mc.textRenderer;

        int width = ctx.getScaledWindowWidth();
        int height = ctx.getScaledWindowHeight();

        String status = notificationState
            ? "Включено"
            : "Выключено";

        int color = notificationState
            ? ACCENT
            : 0xFFFF8097;

        int w = Math.max(
            130,
            font.getWidth(notification) + 34
        );

        float animation = Math.min(1f, elapsed / 200f);

        if (elapsed > 1950) {
            animation = (2200 - elapsed) / 250f;
        }

        animation = Math.max(
            0f,
            Math.min(1f, animation)
        );

        int x = width - w - 10
            + (int) ((1f - animation) * (w + 12));

        int y = height - 82;

        panel(ctx, x, y, w, 37);

        rounded(
            ctx,
            x + 7, y + 7,
            3, 22,
            1, color
        );

        ctx.drawText(
            font,
            notification,
            x + 17,
            y + 6,
            WHITE,
            false
        );

        ctx.drawText(
            font,
            status,
            x + 17,
            y + 19,
            color,
            false
        );

        int progress = (int) (
            (w - 20) * (1f - elapsed / 2200f)
        );

        rounded(
            ctx,
            x + 10,
            y + 32,
            progress,
            2,
            1,
            color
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

        // WATERMARK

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
                + "  |  "
                + mc.getCurrentFps()
                + " FPS  |  "
                + ping
                + " ms";

            int brandWidth = font.getWidth(brand);
            int infoWidth = font.getWidth(info);

            panel(
                ctx,
                7, 7,
                brandWidth + infoWidth + 48,
                24
            );

            rounded(
                ctx,
                13, 12,
                14, 14,
                5,
                0xFF40345C
            );

            ctx.drawCenteredTextWithShadow(
                font,
                "G",
                20, 15,
                ACCENT
            );

            ctx.drawText(
                font,
                brand,
                33, 15,
                ACCENT,
                false
            );

            ctx.drawText(
                font,
                info,
                41 + brandWidth,
                15,
                WHITE,
                false
            );
        }

        // KEYBINDS

        if (enabled("Keybinds")) {

            panel(ctx, 7, 42, 145, 46);

            ctx.drawText(
                font,
                "Keybinds",
                16, 49,
                ACCENT,
                false
            );

            ctx.fill(
                15, 61,
                144, 62,
                0xFF302D3B
            );

            ctx.drawText(
                font,
                "Menu",
                16, 69,
                WHITE,
                false
            );

            ctx.drawText(
                font,
                "RSHIFT",
                100, 69,
                ACCENT,
                false
            );
        }

        // COORDINATES AND SPEED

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
                coordinates += "  |  ";
            }

            coordinates += String.format(
                Locale.ROOT,
                "%.2f bps",
                speed
            );
        }

        if (!coordinates.isEmpty()) {

            panel(
                ctx,
                7,
                height - 29,
                font.getWidth(coordinates) + 18,
                22
            );

            ctx.drawText(
                font,
                coordinates,
                16,
                height - 22,
                WHITE,
                false
            );
        }

        // CLOCK

        if (enabled("Clock")) {

            String time = LocalTime.now().format(TIME);

            int w = font.getWidth(time) + 18;

            panel(
                ctx,
                width - w - 7,
                7,
                w,
                22
            );

            ctx.drawText(
                font,
                time,
                width - w + 2,
                14,
                ACCENT,
                false
            );
        }

        // ARMOR HUD

        if (enabled("Armor HUD")) {

            String armor = "Armor: " + player.getArmor();

            int w = font.getWidth(armor) + 18;

            panel(
                ctx,
                width - w - 7,
                height - 29,
                w,
                22
            );

            ctx.drawText(
                font,
                armor,
                width - w + 2,
                height - 22,
                WHITE,
                false
            );
        }

        // HEALTH HUD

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
                font,
                hp,
                x + 8,
                y + 5,
                WHITE,
                false
            );

            float progress = Math.max(
                0f,
                Math.min(
                    1f,
                    player.getHealth()
                        / Math.max(1f, player.getMaxHealth())
                )
            );

            int healthColor = progress > 0.3f
                ? ACCENT
                : 0xFFFF657A;

            rounded(
                ctx,
                x + 8,
                y + 17,
                84,
                4,
                2,
                0xFF373241
            );

            int bar = (int) (84 * progress);

            if (bar > 0) {

                rounded(
                    ctx,
                    x + 8,
                    y + 17,
                    bar,
                    4,
                    2,
                    healthColor
                );
            }
        }

        // CUSTOM CROSSHAIR

        if (enabled("Crosshair")
            && !enabled("DynamicCrosshair")) {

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
