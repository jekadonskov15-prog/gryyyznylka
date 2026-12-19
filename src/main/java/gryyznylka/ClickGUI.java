package gryyznylka;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public class ClickGUI extends Screen {

    private static final int BG = 0xFC141419;
    private static final int SIDE = 0xFF1B1A21;
    private static final int CARD = 0xFF1E1D24;
    private static final int HOVER = 0xFF282630;
    private static final int ACTIVE = 0xFF322B46;

    private static final int ACCENT = 0xFFB9A5FF;
    private static final int WHITE = 0xFFF1EFF8;
    private static final int GRAY = 0xFF9692A3;
    private static final int DARK = 0xFF393641;

    private static final Path SETTINGS =
        FabricLoader.getInstance()
            .getConfigDir()
            .resolve("gryyznylka-settings.properties");

    private static final String[] CATEGORIES = {
        "Combat",
        "Visual",
        "Render",
        "Player",
        "Misc"
    };

    private static final String[] ICONS = {
        "C", "V", "R", "P", "M"
    };

    private static int selectedCategory = 0;

    private static boolean settingsLoaded = false;

    private final Map<String, Float> animations =
        new HashMap<>();

    private final List<Row> rows = new ArrayList<>();

    private int x;
    private int y;
    private int w;
    private int h;

    private int listX;
    private int listY;
    private int listW;
    private int listH;

    private int scroll = 0;
    private int maxScroll = 0;

    private String expanded = "";

    private int activeSlider = -1;
    private int sliderStartX;
    private int sliderWidth;

    private long lastFrame;

    private TextFieldWidget search;

    private String previousSearch = "";

    private record Row(
        String name,
        int x,
        int y,
        int width,
        int height
    ) {}

    public ClickGUI() {
        super(Text.literal("Gryyznylka Client"));
    }

    @Override
    protected void init() {

        w = Math.min(490, width - 16);
        h = Math.min(300, height - 16);

        x = (width - w) / 2;
        y = (height - h) / 2;

        listX = x + 54;
        listY = y + 44;
        listW = w - 68;
        listH = h - 70;

        lastFrame = System.nanoTime();

        if (!settingsLoaded) {
            loadSettings();
            settingsLoaded = true;
        }

        animations.clear();

        Gryyznylka.modules.forEach((name, value) ->
            animations.put(
                name,
                value ? 1f : 0f
            )
        );

        int searchWidth = Math.max(
            65,
            Math.min(135, w - 205)
        );

        String oldSearch = search == null
            ? ""
            : search.getText();

        search = new TextFieldWidget(
            textRenderer,
            x + w - searchWidth - 38,
            y + 18,
            searchWidth - 12,
            12,
            Text.literal("Поиск")
        );

        search.setMaxLength(40);
        search.setDrawsBackground(false);
        search.setEditableColor(WHITE);
        search.setText(oldSearch);

        addSelectableChild(search);
    }

    private List<String> categoryModules(int category) {

        return switch (category) {

            case 0 -> List.of(
                "TrainingAura",
                "AimTrainer",
                "AttackCooldown",
                "DistanceHUD",
                "CPS Counter",
                "ComboCounter"
            );

            case 1 -> List.of(
                "Watermark",
                "TargetHUD",
                "Keybinds",
                "Clock"
            );

            case 2 -> List.of(
                "Crosshair",
                "DynamicCrosshair",
                "DamageFlash",
                "Compass"
            );

            case 3 -> List.of(
                "Coordinates",
                "Speedometer",
                "Armor HUD",
                "Health HUD",
                "AbsorptionHUD",
                "LowHealth"
            );

            case 4 -> List.of(
                "Notifications",
                "HUD Editor"
            );

            default -> List.of();
        };
    }

    private List<String> visibleModules() {

        String query = search.getText()
            .trim()
            .toLowerCase(Locale.ROOT);

        if (query.isEmpty()) {
            return categoryModules(selectedCategory);
        }

        List<String> result = new ArrayList<>();

        for (int i = 0; i < CATEGORIES.length; i++) {

            for (String module : categoryModules(i)) {

                boolean matchesName = module
                    .toLowerCase(Locale.ROOT)
                    .contains(query);

                boolean matchesDescription =
                    description(module)
                        .toLowerCase(Locale.ROOT)
                        .contains(query);

                if (matchesName || matchesDescription) {
                    result.add(module);
                }
            }
        }

        return result;
    }

    private String description(String name) {

        return switch (name) {

            case "TrainingAura" ->
                "Атака манекена в одиночном мире";

            case "AimTrainer" ->
                "Наведение на тренировочный манекен";

            case "AttackCooldown" ->
                "Готовность следующего удара";

            case "DistanceHUD" ->
                "Расстояние до цели";

            case "CPS Counter" ->
                "Количество нажатий в секунду";

            case "ComboCounter" ->
                "Серия тренировочных ударов";

            case "Watermark" ->
                "Ник, FPS и задержка";

            case "TargetHUD" ->
                "Информация и здоровье цели";

            case "Keybinds" ->
                "Панель назначенных клавиш";

            case "Clock" ->
                "Отображение текущего времени";

            case "Crosshair" ->
                "Статичный прицел";

            case "DynamicCrosshair" ->
                "Динамический прицел";

            case "DamageFlash" ->
                "Эффект получения урона";

            case "Compass" ->
                "Направление камеры";

            case "Coordinates" ->
                "Координаты персонажа";

            case "Speedometer" ->
                "Скорость передвижения";

            case "Armor HUD" ->
                "Информация о броне";

            case "Health HUD" ->
                "Полоска здоровья персонажа";

            case "AbsorptionHUD" ->
                "Дополнительное здоровье";

            case "LowHealth" ->
                "Предупреждение о низком HP";

            case "Notifications" ->
                "Уведомления о переключении модулей";

            case "HUD Editor" ->
                "Изменение положения и размера плашек";

            default -> "";
        };
    }

    private boolean hasSettings(String name) {

        return name.equals("TrainingAura")
            || name.equals("AimTrainer");
    }

    private boolean inside(
        double mx,
        double my,
        int rx,
        int ry,
        int rw,
        int rh
    ) {

        return mx >= rx
            && mx < rx + rw
            && my >= ry
            && my < ry + rh;
    }

    private void rect(
        DrawContext ctx,
        int rx,
        int ry,
        int rw,
        int rh,
        int radius,
        int color
    ) {

        if (rw <= 0 || rh <= 0) {
            return;
        }

        Gryyznylka.rounded(
            ctx,
            rx, ry,
            rw, rh,
            radius,
            color
        );
    }

    private void text(
        DrawContext ctx,
        String value,
        int tx,
        int ty,
        int color
    ) {

        ctx.drawText(
            textRenderer,
            value,
            tx,
            ty,
            color,
            false
        );
    }

    private int mix(
        int first,
        int second,
        float value
    ) {

        value = Math.max(
            0f,
            Math.min(1f, value)
        );

        int r1 = (first >> 16) & 255;
        int g1 = (first >> 8) & 255;
        int b1 = first & 255;

        int r2 = (second >> 16) & 255;
        int g2 = (second >> 8) & 255;
        int b2 = second & 255;

        int r = (int) (r1 + (r2 - r1) * value);
        int g = (int) (g1 + (g2 - g1) * value);
        int b = (int) (b1 + (b2 - b1) * value);

        return 0xFF000000
            | (r << 16)
            | (g << 8)
            | b;
    }

    @Override
    public void render(
        DrawContext ctx,
        int mouseX,
        int mouseY,
        float delta
    ) {

        long now = System.nanoTime();

        float dt = Math.min(
            0.1f,
            (now - lastFrame) / 1_000_000_000f
        );

        lastFrame = now;

        float smoothing =
            1f - (float) Math.exp(-18f * dt);

        String currentSearch = search.getText();

        if (!currentSearch.equals(previousSearch)) {

            previousSearch = currentSearch;

            scroll = 0;
            expanded = "";
            activeSlider = -1;
        }

        // Затемнение мира

        ctx.fill(
            0,
            0,
            width,
            height,
            0x66080710
        );

        // Тень окна

        for (int i = 6; i >= 1; i--) {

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

        // Основной фон

        rect(
            ctx,
            x, y,
            w, h,
            11,
            BG
        );

        // Боковая навигация

        rect(
            ctx,
            x + 7,
            y + 7,
            39,
            h - 14,
            8,
            SIDE
        );

        // Логотип

        rect(
            ctx,
            x + 13,
            y + 13,
            27,
            27,
            8,
            ACTIVE
        );

        ctx.drawCenteredTextWithShadow(
            textRenderer,
            "G",
            x + 26,
            y + 22,
            ACCENT
        );

        int categoryStep = Math.max(
            20,
            Math.min(31, (h - 61) / 5)
        );

        for (int i = 0; i < CATEGORIES.length; i++) {

            int cy = y + 48 + i * categoryStep;

            int buttonHeight = categoryStep - 4;

            boolean hovered = inside(
                mouseX,
                mouseY,
                x + 12,
                cy,
                29,
                buttonHeight
            );

            boolean selected =
                selectedCategory == i
                && search.getText().isBlank();

            if (selected || hovered) {

                rect(
                    ctx,
                    x + 12,
                    cy,
                    29,
                    buttonHeight,
                    6,
                    selected ? ACTIVE : HOVER
                );
            }

            if (selected) {

                rect(
                    ctx,
                    x + 7,
                    cy + 4,
                    2,
                    buttonHeight - 8,
                    1,
                    ACCENT
                );
            }

            ctx.drawCenteredTextWithShadow(
                textRenderer,
                ICONS[i],
                x + 26,
                cy + (buttonHeight - 8) / 2,
                selected || hovered
                    ? ACCENT
                    : GRAY
            );
        }

        // Нижняя кнопка HUD Editor

        if (h >= 245) {

            boolean hovered = inside(
                mouseX,
                mouseY,
                x + 13,
                y + h - 41,
                27,
                27
            );

            rect(
                ctx,
                x + 13,
                y + h - 41,
                27,
                27,
                7,
                hovered
                    ? 0xFF51416F
                    : ACTIVE
            );

            ctx.drawCenteredTextWithShadow(
                textRenderer,
                "H",
                x + 26,
                y + h - 32,
                ACCENT
            );
        }

        // Заголовок

        rect(
            ctx,
            x + 54,
            y + 8,
            78,
            28,
            7,
            SIDE
        );

        String title = search.getText().isBlank()
            ? CATEGORIES[selectedCategory]
            : "Поиск";

        ctx.drawCenteredTextWithShadow(
            textRenderer,
            title,
            x + 93,
            y + 18,
            WHITE
        );

        // Счётчик модулей

        long activeCount =
            Gryyznylka.modules.values()
                .stream()
                .filter(Boolean::booleanValue)
                .count();

        if (w >= 350) {

            rect(
                ctx,
                x + 139,
                y + 8,
                60,
                28,
                7,
                SIDE
            );

            ctx.drawCenteredTextWithShadow(
                textRenderer,
                activeCount + " / "
                    + Gryyznylka.modules.size(),
                x + 169,
                y + 18,
                ACCENT
            );
        }

        // Строка поиска

        int searchWidth = Math.max(
            65,
            Math.min(135, w - 205)
        );

        int searchX = x + w - searchWidth - 44;

        rect(
            ctx,
            searchX,
            y + 8,
            searchWidth,
            28,
            7,
            search.isFocused()
                ? ACTIVE
                : SIDE
        );

        if (search.getText().isEmpty()
            && !search.isFocused()) {

            text(
                ctx,
                "Search...",
                searchX + 7,
                y + 18,
                GRAY
            );
        }

        search.render(
            ctx,
            mouseX,
            mouseY,
            delta
        );

        // Кнопка закрытия

        boolean closeHovered = inside(
            mouseX,
            mouseY,
            x + w - 36,
            y + 8,
            28,
            28
        );

        rect(
            ctx,
            x + w - 36,
            y + 8,
            28,
            28,
            7,
            closeHovered
                ? 0xFF573044
                : SIDE
        );

        ctx.drawCenteredTextWithShadow(
            textRenderer,
            "x",
            x + w - 22,
            y + 18,
            closeHovered
                ? 0xFFFF8199
                : GRAY
        );

        // Разделительная линия

        ctx.fill(
            x + 55,
            y + 40,
            x + w - 10,
            y + 41,
            0xFF25242C
        );

        // Список модулей

        List<String> modules = visibleModules();

        rows.clear();

        int totalHeight = 0;

        for (String name : modules) {

            totalHeight += 37;

            if (expanded.equals(name)
                && hasSettings(name)) {

                totalHeight += 105;
            }
        }

        maxScroll = Math.max(
            0,
            totalHeight - listH
        );

        scroll = Math.max(
            0,
            Math.min(scroll, maxScroll)
        );

        ctx.enableScissor(
            listX,
            listY,
            listX + listW,
            listY + listH
        );

        int currentY = listY - scroll;

        for (String name : modules) {

            boolean open =
                expanded.equals(name)
                && hasSettings(name);

            Row row = new Row(
                name,
                listX,
                currentY,
                listW - 3,
                32
            );

            rows.add(row);

            if (currentY + 32 >= listY
                && currentY < listY + listH) {

                renderModule(
                    ctx,
                    row,
                    mouseX,
                    mouseY,
                    smoothing
                );
            }

            currentY += 37;

            if (open) {

                renderSettings(
                    ctx,
                    listX,
                    currentY,
                    listW - 3
                );

                currentY += 105;
            }
        }

        if (modules.isEmpty()) {

            ctx.drawCenteredTextWithShadow(
                textRenderer,
                "Ничего не найдено",
                listX + listW / 2,
                listY + 30,
                GRAY
            );
        }

        ctx.disableScissor();

        // Полоса прокрутки

        if (maxScroll > 0) {

            int barX = x + w - 10;

            int barHeight = Math.max(
                18,
                (int) (
                    (float) listH * listH
                        / totalHeight
                )
            );

            int barY = listY + (int) (
                (float) scroll
                    / maxScroll
                    * 
