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

    public static final String VERSION = "1.3";

    public static final int ACCENT = 0xFFB9A5FF;
    public static final int WHITE = 0xFFF1EFF8;
    public static final int MUTED = 0xFFA39EB0;
    public static final int BACKGROUND = 0xD91A1922;

    public static final LinkedHashMap<String, Boolean> modules =
        new LinkedHashMap<>();

    private static final Path CONFIG =
        FabricLoader.getInstance()
            .getConfigDir()
            .resolve("gryyznylka.properties");

    private static final DateTimeFormatter TIME =
        DateTimeFormatter.ofPattern("HH:mm:ss");

    private static String notification = "";
    private static boolean notificationState;
    private static long notificationTime;

    @Override
    public void onInitializeClient() {

        // Основные модули

        modules.put("Watermark", true);
        modules.put("Coordinates", true);
        modules.put("Speedometer", true);
        modules.put("Keybinds", true);
        modules.put("Clock", true);
        modules.put("Crosshair", false);
        modules.put("Armor HUD", true);
        modules.put("Health HUD", true);
        modules.put("Notifications", true);

        // Регистрация функций

        VisualCombat.register();
        Combat.register();
        HudEditor.register();

        // Загрузка конфигурации

        load();

        // Тренировочные функции включаются вручную

        modules.put("TrainingAura", false);
        modules.put("AimTrainer", false);

        // Открытие ClickGUI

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

                if (client.currentScreen == null
                    && client.player != null) {

                    client.setScreen(new ClickGUI());
                }
            }
        });

        // Отрисовка интерфейса

        HudElementRegistry.addLast(
            Identifier.of("gryyznylka", "hud"),
            (context, tickCounter) -> {

                MinecraftClient mc =
                    MinecraftClient.getInstance();

                if (mc.player == null
                    || mc.options.hudHidden
                    || HudEditor.editing()) {

                    return;
                }

                renderHud(context);

                VisualCombat.render(context);

                Combat.render(context);

                renderNotification(context);
            }
        );

        System.out.println(
            "[Gryyznylka] Client " + VERSION + " initialized"
        );

        System.out.println(
            "[Gryyznylka] Modules: " + modules.size()
        );
    }

    public static boolean enabled(String name) {

        return modules.getOrDefault(name, false);
    }

    public static void toggle(String name) {

        if (!modules.containsKey(name)) {
            return;
        }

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

    public static void save() {

        try {

            Properties props = new Properties();

            modules.forEach((name, value) ->
                props.setProperty(
                    name,
                    value.toString()
                )
            );

            Files.createDirectories(CONFIG.getParent());

            try (var output = Files.newOutputStream(CONFIG)) {

                props.store(
                    output,
                    "Gryyznylka Client 1.3"
                );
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
                    props.getProperty(
                        name,
                        value.toString()
                    )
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

        HudEditor.rounded(
            ctx,
            x, y,
            w, h,
            radius,
            color
        );
    }

    public static void panel(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h
    ) {

        HudEditor.panel(
            ctx,
            x, y,
            w, h
        );
    }

    private static void beginPanel(
        DrawContext ctx,
        String name,
        int w,
        int h
    ) {

        HudEditor.begin(ctx, name, w, h);

        panel(ctx, 0, 0, w, h);
    }

    private static void endPanel(DrawContext ctx) {

        HudEditor.end(ctx);
    }

    private static void renderHud(DrawContext ctx) {

        MinecraftClient mc =
            MinecraftClient.getInstance();

        if (mc.player == null) {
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

            String nickname =
                player.getName().getString();

            String fps =
                mc.getCurrentFps() + " fps";

            String latency =
                ping + " ms";

            int w = font.getWidth(brand)
                + font.getWidth(nickname)
                + font.getWidth(fps)
                + font.getWidth(latency)
                + 52;

            beginPanel(ctx, "Watermark", w, 22);

            int pos = 8;

            ctx.drawText(
                font,
                brand,
                pos, 7,
                ACCENT,
                false
            );

            pos += font.getWidth(brand) + 12;

            ctx.drawText(
                font,
                nickname,
                pos, 7,
                WHITE,
                false
            );

            pos += font.getWidth(nickname) + 12;

            ctx.drawText(
                font,
                fps,
                pos, 7,
                WHITE,
                false
            );

            pos += font.getWidth(fps) + 12;

            ctx.drawText(
                font,
                latency,
                pos, 7,
                MUTED,
                false
            );

            endPanel(ctx);
        }

        // KEYBINDS

        if (enabled("Keybinds")) {

            boolean training =
                enabled("TrainingAura")
                && mc.isInSingleplayer()
                && mc.getServer() != null
                && !mc.getServer().isRemote();

            int panelHeight = training ? 73 : 57;

            beginPanel(
                ctx,
                "Keybinds",
                145,
                panelHeight
            );

            ctx.drawText(
                font,
                "Keybinds",
                9, 7,
                ACCENT,
                false
            );

            ctx.drawText(
                font,
                "ClickGUI",
                9, 24,
                WHITE,
                false
            );

            ctx.drawText(
                font,
                "RSHIFT",
                94, 24,
                ACCENT,
                false
            );

            ctx.drawText(
                font,
                "HUD Editor",
                9, 40,
                WHITE,
                false
            );

            ctx.drawText(
                font,
                "H",
                124, 40,
                ACCENT,
                false
            );

            if (training) {

                ctx.drawText(
                    font,
                    "TrainingAura",
                    9, 56,
                    WHITE,
                    false
                );

                ctx.drawText(
                    font,
                    "R",
                    124, 56,
                    ACCENT,
                    false
                );
            }

            endPanel(ctx);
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
                coordinates += "    ";
            }

            coordinates += String.format(
                Locale.ROOT,
                "%.2f bps",
                speed
            );
        }

        if (!coordinates.isEmpty()) {

            int w = font.getWidth(coordinates) + 18;

            beginPanel(
                ctx,
                "Coordinates",
                w,
                22
            );

            ctx.drawText(
                font,
                coordinates,
                9, 7,
                WHITE,
                false
            );

            endPanel(ctx);
        }

        // CLOCK

        if (enabled("Clock")) {

            String time =
                LocalTime.now().format(TIME);

            int w = font.getWidth(time) + 18;

            beginPanel(
                ctx,
                "Clock",
                w,
                22
            );

            ctx.drawText(
                font,
                time,
                9, 7,
                ACCENT,
                false
            );

            endPanel(ctx);
        }

        // ARMOR HUD

        if (enabled("Armor HUD")) {

            String armor =
                "Armor: " + player.getArmor();

            int w = font.getWidth(armor) + 18;

            beginPanel(
                ctx,
                "Armor HUD",
                w,
                22
            );

            ctx.drawText(
                font,
                armor,
                9, 7,
                WHITE,
                false
            );

            endPanel(ctx);
        }

        // HEALTH HUD

        if (enabled("Health HUD")) {

            beginPanel(
                ctx,
                "Health HUD",
                105,
                25
            );

            String hp = String.format(
                Locale.ROOT,
                "%.1f HP",
                player.getHealth()
            );

            ctx.drawText(
                font,
                hp,
                8, 5,
                WHITE,
                false
            );

            float progress = Math.max(
                0f,
                Math.min(
                    1f,
                    player.getHealth()
                        / Math.max(
                            1f,
                            player.getMaxHealth()
                        )
                )
            );

            int color = progress > 0.3f
                ? ACCENT
                : 0xFFFF657A;

            rounded(
                ctx,
                8, 17,
                89, 3,
                1,
                0xFF383341
            );

            rounded(
                ctx,
                8, 17,
                (int) (89 * progress),
                3,
                1,
                color
            );

            endPanel(ctx);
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

    // NOTIFICATIONS

    private static void renderNotification(
        DrawContext ctx
    ) {

        MinecraftClient mc =
            MinecraftClient.getInstance();

        if (!enabled("Notifications")) {
            return;
        }

        long elapsed =
            System.currentTimeMillis()
                - notificationTime;

        if (elapsed >= 2200
            || notification.isEmpty()) {

            return;
        }

        var font = mc.textRenderer;

        String status = notificationState
            ? "Включено"
            : "Выключено";

        int color = notificationState
            ? ACCENT
            : 0xFFFF8097;

        int w = Math.max(
            145,
            font.getWidth(notification) + 24
        );

        beginPanel(
            ctx,
            "Notifications",
            w,
            37
        );

        ctx.drawText(
            font,
            notification,
            10, 6,
            WHITE,
            false
        );

        ctx.drawText(
            font,
            status,
            10, 19,
            color,
            false
        );

        int progress = (int) (
            (w - 20)
                * (1f - elapsed / 2200f)
        );

        rounded(
            ctx,
            10, 32,
            progress,
            2,
            1,
            color
        );

        endPanel(ctx);
    }
}
