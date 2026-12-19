package gryyznylka;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClickGUI extends Screen {

    private static final int BACKGROUND = 0xFA141318;
    private static final int SIDEBAR = 0xFF1B1A21;
    private static final int CARD = 0xFF1E1D24;
    private static final int HOVER = 0xFF292731;
    private static final int ACTIVE = 0xFF342C49;

    private static final int ACCENT = 0xFFB6A1FF;
    private static final int WHITE = 0xFFE8E7EF;
    private static final int GRAY = 0xFF918E9E;

    private final String[] categories = {
        "Visual",
        "Render",
        "Player",
        "Misc"
    };

    private final String[] icons = {
        "V", "R", "P", "M"
    };

    private final Map<String, Float> animations =
        new HashMap<>();

    private int selected = 0;

    private int x;
    private int y;
    private int w;
    private int h;

    private long lastFrame;

    public ClickGUI() {
        super(Text.literal("Gryyznylka"));
    }

    @Override
    protected void init() {

        w = Math.min(480, width - 20);
        h = Math.min(295, height - 20);

        x = (width - w) / 2;
        y = (height - h) / 2;

        lastFrame = System.nanoTime();

        Gryyznylka.modules.forEach((name, enabled) ->
            animations.put(name, enabled ? 1f : 0f)
        );
    }

    private List<String> getModules() {

        return switch (selected) {

            case 0 -> List.of(
                "Watermark",
                "Keybinds",
                "Clock"
            );

            case 1 -> List.of(
                "Crosshair"
            );

            case 2 -> List.of(
                "Coordinates",
                "Speedometer",
                "Armor HUD",
                "Health HUD"
            );

            default -> List.of();
        };
    }

    private String description(String name) {

        return switch (name) {

            case "Watermark" ->
                "Название клиента, FPS и Ping";

            case "Keybinds" ->
                "Панель клавиш";

            case "Clock" ->
                "Текущее время";

            case "Crosshair" ->
                "Лавандовый прицел";

            case "Coordinates" ->
                "Координаты игрока";

            case "Speedometer" ->
                "Скорость передвижения";

            case "Armor HUD" ->
                "Количество очков брони";

            case "Health HUD" ->
                "Полоска здоровья";

            default -> "";
        };
    }

    private boolean inside(
        double mouseX,
        double mouseY,
        int left,
        int top,
        int width,
        int height
    ) {
        return mouseX >= left
            && mouseX < left + width
            && mouseY >= top
            && mouseY < top + height;
    }

    private void rect(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h,
        int radius,
        int color
    ) {
        Gryyznylka.rounded(
            ctx, x, y, w, h, radius, color
        );
    }

    private int mix(int first, int second, float value) {

        value = Math.max(0f, Math.min(1f, value));

        int r1 = (first >> 16) & 255;
        int g1 = (first >> 8) & 255;
        int b1 = first & 255;

        int r2 = (second >> 16) & 255;
        int g2 = (second >> 8) & 255;
        int b2 = second & 255;

        int r = (int) (r1 + (r2 - r1) * value);
        int g = (int) (g1 + (g2 - g1) * value);
        int b = (int) (b1 + (b2 - b1) * value);

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    public void render(
        DrawContext ctx,
        int mouseX,
        int mouseY,
        float delta
    ) {

        long now = System.nanoTime();

        float frameTime = Math.min(
            0.1f,
            (now - lastFrame) / 1_000_000_000f
        );

        lastFrame = now;

        float smoothing =
            1f - (float) Math.exp(-16f * frameTime);

        // Затемнение игрового мира

        ctx.fill(0, 0, width, height, 0x55080710);

        // Мягкая тень

        for (int i = 5; i >= 1; i--) {

            rect(
                ctx,
                x - i,
                y - i,
                w + i * 2,
                h + i * 2,
                12 + i,
                0x10000000
            );
        }

        // Основное окно

        rect(
            ctx,
            x, y,
            w, h,
            12,
            BACKGROUND
        );

        // Боковая панель

        rect(
            ctx,
            x + 8,
            y + 8,
            40,
            h - 16,
            9,
            SIDEBAR
        );

        // Логотип Gryyznylka

        rect(
            ctx,
            x + 14,
            y + 15,
            28, 28,
            8,
            ACTIVE
        );

        ctx.drawCenteredTextWithShadow(
            textRenderer,
            "G",
            x + 28,
            y + 25,
            ACCENT
        );

        // Категории

        for (int i = 0; i < categories.length; i++) {

            int cy = y + 53 + i * 31;

            boolean hovered = inside(
                mouseX, mouseY,
                x + 13, cy,
                30, 25
            );

            if (selected == i || hovered) {

                rect(
                    ctx,
                    x + 13,
                    cy,
                    30, 25,
                    7,
                    selected == i ? ACTIVE : HOVER
                );
            }

            if (selected == i) {

                rect(
                    ctx,
                    x + 8,
                    cy + 5,
                    2, 15,
                    1,
                    ACCENT
                );
            }

            ctx.drawCenteredTextWithShadow(
                textRenderer,
                icons[i],
                x + 28,
                cy + 8,
                selected == i ? ACCENT : GRAY
            );
        }

        // Аватарка снизу

        if (h >= 230) {

            rect(
                ctx,
                x + 14,
                y + h - 43,
                28, 28,
                8,
                ACCENT
            );

            rect(
                ctx,
                x + 16,
                y + h - 41,
                24, 24,
                7,
                ACTIVE
            );

            ctx.drawCenteredTextWithShadow(
                textRenderer,
                "G",
                x + 28,
                y + h - 33,
                WHITE
            );
        }

        // Заголовок категории

        rect(
            ctx,
            x + 57,
            y + 9,
            92, 28,
            7,
            SIDEBAR
        );

        ctx.drawText(
            textRenderer,
            categories[selected],
            x + 70,
            y + 19,
            WHITE,
            false
        );

        // Счётчик включённых модулей

        long enabledCount = Gryyznylka.modules.values()
            .stream()
            .filter(Boolean::booleanValue)
            .count();

        rect(
            ctx,
            x + 155,
            y + 9,
            64, 28,
            7,
            SIDEBAR
        );

        ctx.drawCenteredTextWithShadow(
            textRenderer,
            enabledCount + " / "
                + Gryyznylka.modules.size(),
            x + 187,
            y + 19,
            ACCENT
        );

        // Название клиента

        if (w > 345) {

            ctx.drawText(
                textRenderer,
                "Gryyznylka",
                x + w - 108,
                y + 19,
                ACCENT,
                false
            );
        }

        // Закрытие меню

        boolean closeHover = inside(
            mouseX, mouseY,
            x + w - 30,
            y + 10,
            21, 24
        );

        rect(
            ctx,
            x + w - 30,
            y + 10,
            21, 24,
            6,
            closeHover ? 0xFF553141 : SIDEBAR
        );

        ctx.drawCenteredTextWithShadow(
            textRenderer,
            "x",
            x + w - 20,
            y + 18,
            closeHover ? 0xFFFF8CA4 : GRAY
        );

        // Разделительная линия

        ctx.fill(
            x + 58,
            y + 42,
            x + w - 10,
            y + 43,
            0xFF24232C
        );

        // Список модулей

        List<String> modules = getModules();

        int spacing = Math.min(
            43,
            Math.max(30, (h - 78) / 4)
        );

        for (int i = 0; i < modules.size(); i++) {

            String name = modules.get(i);

            int mx = x + 57;
            int my = y + 50 + i * spacing;
            int mw = w - 67;
            int mh = spacing - 5;

            boolean enabled = Gryyznylka.enabled(name);

            boolean hovered = inside(
                mouseX, mouseY,
                mx, my, mw, mh
            );

            float current = animations.getOrDefault(
                name, enabled ? 1f : 0f
            );

            float target = enabled ? 1f : 0f;

            current += (target - current) * smoothing;

            animations.put(name, current);

            // Фон модуля

            rect(
                ctx,
                mx, my,
                mw, mh,
                7,
                hovered ? HOVER : CARD
            );

            // Индикатор состояния

            rect(
                ctx,
                mx + 9,
                my + mh / 2 - 3,
                6, 6,
                3,
                mix(GRAY, ACCENT, current)
            );

            // Название

            ctx.drawText(
                textRenderer,
                name,
                mx + 23,
                my + (mh >= 32 ? 6 : 8),
                mix(GRAY, WHITE, current),
                false
            );

            // Описание

            if (mh >= 32 && mw > 260) {

                ctx.drawText(
                    textRenderer,
                    description(name),
                    mx + 23,
                    my + 19,
                    GRAY,
                    false
                );
            }

            // Анимированный переключатель

            int sx = mx + mw - 40;
            int sy = my + mh / 2 - 7;

            rect(
                ctx,
                sx, sy,
                29, 14,
                7,
                mix(0xFF3A3743, ACCENT, current)
            );

            int position = (int) (15 * current);

            rect(
                ctx,
                sx + 2 + position,
                sy + 2,
                10, 10,
                5,
                mix(0xFF96919F, 0xFFFFFFFF, current)
            );
        }

        // Информация о клиенте

        if (selected == 3) {

            rect(
                ctx,
                x + 57,
                y + 50,
                w - 67,
                112,
                8,
                CARD
            );

            ctx.drawText(
                textRenderer,
                "Gryyznylka Client",
                x + 70,
                y + 62,
                ACCENT,
                false
            );

            ctx.drawText(
                textRenderer,
                "Version: 1.0.0",
                x + 70,
                y + 82,
                WHITE,
                false
            );

            ctx.drawText(
                textRenderer,
                "Minecraft: 1.21.11",
                x + 70,
                y + 98,
                WHITE,
                false
            );

            ctx.drawText(
                textRenderer,
                "Theme: Lavender",
                x + 70,
                y + 114,
                GRAY,
                false
            );

            ctx.drawText(
                textRenderer,
                "Menu: RIGHT SHIFT",
                x + 70,
                y + 130,
                GRAY,
                false
            );
        }

        // Нижняя строка

        if (h >= 210) {

            ctx.drawText(
                textRenderer,
                "Gryyznylka  /  1.0.0",
                x + 59,
                y + h - 21,
                GRAY,
                false
            );

            if (w > 340) {

                ctx.drawText(
                    textRenderer,
                    "Lavender",
                    x + w - 65,
                    y + h - 21,
                    ACCENT,
                    false
                );
            }
        }
    }

    @Override
    public boolean mouseClicked(
        Click click,
        boolean doubled
    ) {

        double mouseX = click.x();
        double mouseY = click.y();

        if (click.button() != 0) {
            return false;
        }

        // Закрытие

        if (inside(
            mouseX, mouseY,
            x + w - 30,
            y + 10,
            21, 24
        )) {
            close();
            return true;
        }

        // Выбор категории

        for (int i = 0; i < categories.length; i++) {

            int cy = y + 53 + i * 31;

            if (inside(
                mouseX, mouseY,
                x + 13, cy,
                30, 25
            )) {
                selected = i;
                return true;
            }
        }

        // Переключение модулей

        List<String> modules = getModules();

        int spacing = Math.min(
            43,
            Math.max(30, (h - 78) / 4)
        );

        for (int i = 0; i < modules.size(); i++) {

            if (inside(
                mouseX, mouseY,
                x + 57,
                y + 50 + i * spacing,
                w - 67,
                spacing - 5
            )) {

                Gryyznylka.toggle(modules.get(i));
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
