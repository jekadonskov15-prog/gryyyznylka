package gryyznylka;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.fabricmc.loader.api.FabricLoader;

import java.util.*;
import java.nio.file.*;

public class ClickGUI extends Screen {

    private static final int BG = 0xFC141319;
    private static final int SIDE = 0xFF1A191F;
    private static final int CARD = 0xFF222128;
    private static final int HOVER = 0xFF2B2933;
    private static final int ACTIVE = 0xFF39304D;
    private static final int PURPLE = 0xFFB9A5FF;
    private static final int WHITE = 0xFFF1EFF8;
    private static final int GRAY = 0xFF9692A3;
    private static final int TRACK = 0xFF403D49;

    private static final String[] CATEGORIES = {
        "Combat",
        "Visual",
        "Render",
        "Player",
        "Misc"
    };

    private static final String[][] MODULES = {
        {
            "TrainingAura",
            "AimTrainer",
            "AttackCooldown",
            "DistanceHUD",
            "CPS Counter",
            "ComboCounter"
        },
        {
            "Watermark",
            "TargetHUD",
            "Keybinds",
            "Clock"
        },
        {
            "Crosshair",
            "DynamicCrosshair",
            "DamageFlash",
            "Compass"
        },
        {
            "Coordinates",
            "Speedometer",
            "Armor HUD",
            "Health HUD",
            "AbsorptionHUD",
            "LowHealth"
        },
        {
            "Notifications",
            "HUD Editor"
        }
    };

    private static final String[] LABELS = {
        "Дистанция",
        "Скорость поворота",
        "Угол обзора"
    };

    private static final float[] MIN = {
        1f, 1f, 20f
    };

    private static final float[] MAX = {
        3f, 15f, 180f
    };

    private static final Path CONFIG =
        FabricLoader.getInstance()
            .getConfigDir()
            .resolve("gryyznylka-settings.properties");

    private static int category = 0;
    private static boolean loaded = false;

    private final Map<String, Float> animations =
        new HashMap<>();

    private final List<Row> rows = new ArrayList<>();

    private int x, y, w, h;
    private int listX, listY, listW, listH;

    private int scroll = 0;
    private int maxScroll = 0;
    private int slider = -1;

    private String expanded = "";

    private record Row(String name, int top, int size) {}

    public ClickGUI() {
        super(Text.literal("Gryyznylka"));
    }

    @Override
    protected void init() {
        w = Math.min(460, width - 16);
        h = Math.min(285, height - 16);

        x = (width - w) / 2;
        y = (height - h) / 2;

        listX = x + 105;
        listY = y + 42;
        listW = w - 119;
        listH = h - 66;

        if (!loaded) {
            loadSettings();
            loaded = true;
        }
    }

    private void box(DrawContext ctx,
                     int px, int py,
                     int pw, int ph,
                     int radius, int color) {

        if (pw <= 0 || ph <= 0) return;

        HudEditor.rounded(
            ctx, px, py, pw, ph,
            Math.min(radius, Math.min(pw, ph) / 2),
            color
        );
    }

    private void label(DrawContext ctx,
                       String text,
                       int px, int py,
                       int color) {

        ctx.drawText(
            textRenderer,
            text,
            px,
            py,
            color,
            false
        );
    }

    private boolean inside(double mx, double my,
                           int px, int py,
                           int pw, int ph) {

        return mx >= px && mx < px + pw
            && my >= py && my < py + ph;
    }

    private boolean configurable(String name) {
        return name.equals("TrainingAura")
            || name.equals("AimTrainer");
    }

    private boolean trainingAvailable() {
        return client != null
            && client.isInSingleplayer()
            && client.getServer() != null
            && !client.getServer().isRemote();
    }

    private String description(String name) {
        return switch (name) {
            case "TrainingAura" ->
                "Тренировка на манекене";
            case "AimTrainer" ->
                "Тренировка наведения";
            case "AttackCooldown" ->
                "Индикатор перезарядки";
            case "DistanceHUD" ->
                "Расстояние до цели";
            case "CPS Counter" ->
                "Количество кликов";
            case "ComboCounter" ->
                "Счётчик серии ударов";
            case "Watermark" ->
                "Название, FPS и пинг";
            case "TargetHUD" ->
                "Информация о цели";
            case "Keybinds" ->
                "Активные клавиши";
            case "Clock" ->
                "Текущее время";
            case "Crosshair" ->
                "Пользовательский прицел";
            case "DynamicCrosshair" ->
                "Динамический прицел";
            case "DamageFlash" ->
                "Эффект получения урона";
            case "Compass" ->
                "Направление движения";
            case "Coordinates" ->
                "Координаты игрока";
            case "Speedometer" ->
                "Скорость движения";
            case "Armor HUD" ->
                "Информация о броне";
            case "Health HUD" ->
                "Полоска здоровья";
            case "AbsorptionHUD" ->
                "Дополнительное здоровье";
            case "LowHealth" ->
                "Предупреждение о здоровье";
            case "Notifications" ->
                "Уведомления клиента";
            case "HUD Editor" ->
                "Размер и положение HUD";
            default -> "";
        };
    }

    @Override
    public void render(DrawContext ctx,
                       int mouseX,
                       int mouseY,
                       float delta) {

        ctx.fill(0, 0, width, height, 0x65000000);

        box(ctx, x - 4, y - 3,
            w + 8, h + 9, 12, 0x38000000);

        box(ctx, x, y, w, h, 10, BG);

        box(ctx, x + 4, y + 4,
            91, h - 8, 8, SIDE);

        box(ctx, x + 12, y + 12,
            22, 22, 7, ACTIVE);

        label(ctx, "G",
            x + 20, y + 19, PURPLE);

        label(ctx, "Gryyznylka",
            x + 38, y + 19, WHITE);

        for (int i = 0; i < CATEGORIES.length; i++) {

            int cy = y + 48 + i * 25;

            boolean hover = inside(
                mouseX, mouseY,
                x + 10, cy, 79, 21
            );

            if (category == i || hover) {
                box(ctx, x + 10, cy,
                    79, 21, 5,
                    category == i ? ACTIVE : HOVER);
            }

            if (category == i) {
                box(ctx, x + 13, cy + 6,
                    2, 9, 1, PURPLE);
            }

            label(ctx, CATEGORIES[i],
                x + 22, cy + 7,
                category == i ? PURPLE : GRAY);
        }

        if (h >= 211) {
            box(ctx, x + 10, y + h - 30,
                79, 20, 5, ACTIVE);

            label(ctx, "HUD Editor",
                x + 22, y + h - 24, PURPLE);
        }

        label(ctx, CATEGORIES[category],
            listX + 2, y + 17, WHITE);

        int enabled = 0;
        int total = 0;

        for (String name : MODULES[category]) {
            if (!name.equals("HUD Editor")) {
                total++;

                if (Gryyznylka.enabled(name)) {
                    enabled++;
                }
            }
        }

        String count = enabled + " / " + total;

        box(ctx, listX + listW - 47,
            y + 11, 47, 20, 6, ACTIVE);

        label(ctx, count,
            listX + listW - 39,
            y + 17, PURPLE);

        ctx.fill(listX, y + 34,
            listX + listW, y + 35,
            0xFF302E39);

        int content = 0;

        for (String name : MODULES[category]) {
            content += 39;

            if (expanded.equals(name)) {
                content += 96;
            }
        }

        maxScroll = Math.max(0, content - listH);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        rows.clear();

        ctx.enableScissor(
            listX, listY,
            listX + listW, listY + listH
        );

        int currentY = listY - scroll;

        for (String name : MODULES[category]) {

            boolean open = expanded.equals(name);
            int rowHeight = open ? 131 : 35;

            rows.add(new Row(name, currentY, rowHeight));

            boolean hover = inside(
                mouseX, mouseY,
                listX, currentY,
                listW - 5, 35
            );

            box(ctx, listX, currentY,
                listW - 5, rowHeight,
                6, hover ? HOVER : CARD);

            String title = name;

            if (configurable(name)) {
                title += open ? "  -" : "  +";
            }

            label(ctx, title,
                listX + 10,
                currentY + 6,
                WHITE);

            String desc = textRenderer.trimToWidth(
                description(name),
                Math.max(20, listW - 58)
            );

            label(ctx, desc,
                listX + 10,
                currentY + 20,
                GRAY);

            if (name.equals("HUD Editor")) {

                label(ctx, ">",
                    listX + listW - 24,
                    currentY + 13, PURPLE);

            } else {

                boolean state = Gryyznylka.enabled(name);

                float target = state ? 1f : 0f;

                float progress = animations.getOrDefault(
                    name, target
                );

                progress += (target - progress) * 0.22f;

                animations.put(name, progress);

                int tx = listX + listW - 39;
                int ty = currentY + 11;

                box(ctx, tx, ty,
                    24, 13, 6,
                    state ? PURPLE : TRACK);

                box(ctx,
                    tx + 2 + Math.round(progress * 11),
                    ty + 2,
                    9, 9, 4, WHITE);
            }

            if (open) {
                renderSettings(ctx, currentY + 35);
            }

            currentY += rowHeight + 4;
        }

        ctx.disableScissor();

        if (maxScroll > 0) {

            int barH = Math.max(
                15,
                listH * listH / (listH + maxScroll)
            );

            int barY = listY
                + (listH - barH) * scroll / maxScroll;

            box(ctx, listX + listW - 2,
                listY, 2, listH, 1, TRACK);

            box(ctx, listX + listW - 2,
                barY, 2, barH, 1, PURPLE);
        }

        label(ctx, "Gryyznylka",
            listX, y + h - 15, GRAY);

        String hint = "ПКМ: настройки";

        label(ctx, hint,
            listX + listW - textRenderer.getWidth(hint),
            y + h - 15, PURPLE);
    }

    private float value(int index) {
        return switch (index) {
            case 0 -> Combat.range;
            case 1 -> Combat.rotationSpeed;
            default -> Combat.fov;
        };
    }

    private void setValue(int index, float value) {

        if (!Float.isFinite(value)) return;

        value = Math.max(
            MIN[index],
            Math.min(MAX[index], value)
        );

        if (index == 2) {
            value = Math.round(value);
        } else {
            value = Math.round(value * 10f) / 10f;
        }

        switch (index) {
            case 0 -> Combat.range = value;
            case 1 -> Combat.rotationSpeed = value;
            case 2 -> Combat.fov = value;
        }
    }

    private void renderSettings(DrawContext ctx,
                                int top) {

        int sx = listX + 12;
        int sw = Math.max(10, listW - 30);

        for (int i = 0; i < 3; i++) {

            int sy = top + i * 31;
            float current = value(i);

            float progress =
                (current - MIN[i]) / (MAX[i] - MIN[i]);

            progress = Math.max(0f, Math.min(1f, progress));

            String number;

            if (i == 2) {
                number = Math.round(current) + "°";
            } else {
                number = String.format(
                    Locale.ROOT, "%.1f", current
                );
            }

            label(ctx, LABELS[i],
                sx, sy + 3, WHITE);

            label(ctx, number,
                sx + sw - textRenderer.getWidth(number),
                sy + 3, PURPLE);

            box(ctx, sx, sy + 18,
                sw, 3, 1, TRACK);

            int filled = Math.round(sw * progress);

            box(ctx, sx, sy + 18,
                filled, 3, 1, PURPLE);

            box(ctx, sx + filled - 3,
                sy + 16, 7, 7, 3, WHITE);
        }
    }

    private void updateSlider(double mouseX) {

        if (slider < 0 || slider > 2) return;

        int sx = listX + 12;
        int sw = Math.max(10, listW - 30);

        float progress = (float) ((mouseX - sx) / sw);

        progress = Math.max(0f, Math.min(1f, progress));

        float result = MIN[slider]
            + progress * (MAX[slider] - MIN[slider]);

        setValue(slider, result);
    }

    private void openEditor() {
        saveSettings();

        if (client != null) {
            client.setScreen(new HudEditor());
        }
    }

    @Override
    public boolean mouseClicked(Click click,
                                boolean doubled) {

        double mx = click.x();
        double my = click.y();

        int button = click.button();

        for (int i = 0; i < CATEGORIES.length; i++) {

            int cy = y + 48 + i * 25;

            if (button == 0 && inside(
                mx, my, x + 10, cy, 79, 21
            )) {

                category = i;
                expanded = "";
                scroll = 0;
                slider = -1;

                return true;
            }
        }

        if (h >= 211 && button == 0 && inside(
            mx, my,
            x + 10, y + h - 30,
            79, 20
        )) {
            openEditor();
            return true;
        }

        if (!inside(mx, my,
            listX, listY, listW, listH)) {
            return false;
        }

        for (Row row : rows) {

            String name = row.name();
            int top = row.top();

            if (inside(mx, my,
                listX, top, listW - 5, 35)) {

                if (button == 1 && configurable(name)) {

                    expanded = expanded.equals(name)
                        ? "" : name;

                    return true;
                }

                if (button == 0) {

                    if (name.equals("HUD Editor")) {
                        openEditor();
                        return true;
                    }

                    if (configurable(name)
                        && !trainingAvailable()
                        && !Gryyznylka.enabled(name)) {

                        if (client != null
                            && client.player != null) {

                            client.player.sendMessage(
                                Text.literal(
                                    "Только одиночная тренировка"
                                ),
                                true
                            );
                        }

                        return true;
                    }

                    Gryyznylka.toggle(name);

                    return true;
                }
            }

            if (expanded.equals(name) && button == 0) {

                for (int i = 0; i < 3; i++) {

                    int sy = top + 35 + i * 31;

                    if (inside(
                        mx, my,
                        listX + 8, sy + 12,
                        listW - 22, 16
                    )) {

                        slider = i;
                        updateSlider(mx);
                        return true;
                    }
                }
            }
        }

        return false;
    }

    @Override
    public boolean mouseDragged(Click click,
                                double offsetX,
                                double offsetY) {

        if (slider >= 0) {
            updateSlider(click.x());
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {

        if (slider >= 0) {
            slider = -1;
            saveSettings();
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX,
                                 double mouseY,
                                 double horizontalAmount,
                                 double verticalAmount) {

        if (inside(mouseX, mouseY,
            listX, listY, listW, listH)) {

            scroll -= (int) (verticalAmount * 25);

            scroll = Math.max(
                0, Math.min(maxScroll, scroll)
            );

            return true;
        }

        return false;
    }

    private void saveSettings() {

        Properties properties = new Properties();

        properties.setProperty(
            "range",
            Float.toString(Combat.range)
        );

        properties.setProperty(
            "rotationSpeed",
            Float.toString(Combat.rotationSpeed)
        );

        properties.setProperty(
            "fov",
            Float.toString(Combat.fov)
        );

        try {
            Files.createDirectories(CONFIG.getParent());

            try (var output = Files.newOutputStream(CONFIG)) {
                properties.store(
                    output, "Gryyznylka Settings"
                );
            }
        } catch (Exception e) {
            System.err.println(
                "Gryyznylka: " + e.getMessage()
            );
        }
    }

    private void loadSettings() {

        if (!Files.exists(CONFIG)) return;

        Properties properties = new Properties();

        try (var input = Files.newInputStream(CONFIG)) {

            properties.load(input);

            String[] keys = {
                "range",
                "rotationSpeed",
                "fov"
            };

            for (int i = 0; i < keys.length; i++) {

                try {
                    String saved = properties.getProperty(
                        keys[i],
                        Float.toString(value(i))
                    );

                    setValue(i, Float.parseFloat(saved));

                } catch (NumberFormatException ignored) {
                }
            }

        } catch (Exception e) {
            System.err.println(
                "Gryyznylka: " + e.getMessage()
            );
        }
    }

    @Override
    public void close() {
        saveSettings();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
