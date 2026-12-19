package gryyznylka;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Properties;

public class HudEditor extends Screen {

    private static final int ACCENT = 0xFFB9A5FF;
    private static final int WHITE = 0xFFF1EFF8;
    private static final int GRAY = 0xFFA39EB0;

    private static final Path CONFIG =
        FabricLoader.getInstance()
            .getConfigDir()
            .resolve("gryyznylka-hud.properties");

    private static final LinkedHashMap<String, Element>
        elements = new LinkedHashMap<>();

    private static boolean initialized = false;

    private Element selected;

    private int action = -1;

    private double startMouseX;
    private double startMouseY;

    private float startX;
    private float startY;
    private float startScale;

    public HudEditor() {
        super(Text.literal("Gryyznylka HUD Editor"));
    }

    public static class Element {

        public final String name;

        public float x;
        public float y;

        public int width;
        public int height;

        public float scale;

        private final float defaultX;
        private final float defaultY;
        private final float defaultScale;

        public Element(
            String name,
            float x,
            float y,
            int width,
            int height,
            float scale
        ) {
            this.name = name;

            this.x = x;
            this.y = y;

            this.width = width;
            this.height = height;

            this.scale = scale;

            this.defaultX = x;
            this.defaultY = y;
            this.defaultScale = scale;
        }

        public int scaledWidth() {
            return Math.round(width * scale);
        }

        public int scaledHeight() {
            return Math.round(height * scale);
        }

        public boolean contains(
            double mouseX,
            double mouseY
        ) {
            return mouseX >= x
                && mouseX <= x + scaledWidth()
                && mouseY >= y
                && mouseY <= y + scaledHeight();
        }

        public void reset() {
            x = defaultX;
            y = defaultY;
            scale = defaultScale;
        }

        public void clamp(
            int screenWidth,
            int screenHeight
        ) {
            x = Math.max(
                0,
                Math.min(
                    x,
                    screenWidth - scaledWidth()
                )
            );

            y = Math.max(
                0,
                Math.min(
                    y,
                    screenHeight - scaledHeight()
                )
            );
        }
    }

    public static void register() {

        if (initialized) {
            return;
        }

        initialized = true;

        add("Watermark", 8, 8, 235, 22, 0.75f);
        add("Keybinds", 8, 40, 135, 43, 0.80f);
        add("Clock", 330, 8, 70, 22, 0.75f);
        add("Coordinates", 8, 200, 190, 22, 0.75f);
        add("Armor HUD", 330, 200, 85, 22, 0.80f);
        add("Health HUD", 165, 155, 105, 25, 0.80f);
        add("TargetHUD", 165, 95, 158, 54, 0.85f);
        add("Notifications", 300, 150, 145, 37, 0.80f);
        add("Compass", 180, 8, 100, 22, 0.75f);
        add("AttackCooldown", 180, 130, 48, 8, 0.85f);
        add("DistanceHUD", 180, 75, 60, 18, 0.80f);
        add("AbsorptionHUD", 180, 175, 80, 20, 0.80f);
        add("LowHealth", 180, 40, 100, 22, 0.80f);

        load();

        KeyBinding editorKey =
            KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                    "Gryyznylka HUD Editor",
                    InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_H,
                    KeyBinding.Category.MISC
                )
            );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            while (editorKey.wasPressed()) {

                if (client.currentScreen == null
                    && client.player != null) {

                    client.setScreen(new HudEditor());
                }
            }
        });
    }

    private static void add(
        String name,
        float x,
        float y,
        int width,
        int height,
        float scale
    ) {
        elements.put(
            name,
            new Element(
                name,
                x,
                y,
                width,
                height,
                scale
            )
        );
    }

    public static Element get(String name) {
        return elements.get(name);
    }

    public static boolean editing() {
        return MinecraftClient.getInstance()
            .currentScreen instanceof HudEditor;
    }

    public static void begin(
        DrawContext ctx,
        String name,
        int width,
        int height
    ) {
        Element element = elements.get(name);

        ctx.getMatrices().pushMatrix();

        if (element == null) {
            return;
        }

        element.width = width;
        element.height = height;

        element.clamp(
            ctx.getScaledWindowWidth(),
            ctx.getScaledWindowHeight()
        );

        ctx.getMatrices().translate(
            element.x,
            element.y
        );

        ctx.getMatrices().scale(
            element.scale,
            element.scale
        );
    }

    public static void end(DrawContext ctx) {
        ctx.getMatrices().popMatrix();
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

        // Повышенная точность геометрии
        int quality = 4;

        ctx.getMatrices().pushMatrix();

        ctx.getMatrices().scale(
            1f / quality,
            1f / quality
        );

        int px = x * quality;
        int py = y * quality;

        int pw = w * quality;
        int ph = h * quality;

        int r = Math.min(
            radius * quality,
            Math.min(pw, ph) / 2
        );

        if (r == 0) {

            ctx.fill(
                px, py,
                px + pw,
                py + ph,
                color
            );

            ctx.getMatrices().popMatrix();
            return;
        }

        ctx.fill(
            px,
            py + r,
            px + pw,
            py + ph - r,
            color
        );

        for (int i = 0; i < r; i++) {

            double dy = r - i - 0.5;

            int offset = (int) Math.round(
                r - Math.sqrt(
                    Math.max(0, r * r - dy * dy)
                )
            );

            ctx.fill(
                px + offset,
                py + i,
                px + pw - offset,
                py + i + 1,
                color
            );

            ctx.fill(
                px + offset,
                py + ph - i - 1,
                px + pw - offset,
                py + ph - i,
                color
            );
        }

        ctx.getMatrices().popMatrix();
    }

    public static void panel(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h
    ) {

        // Мягкая тень

        rounded(
            ctx,
            x - 2,
            y - 1,
            w + 4,
            h + 4,
            8,
            0x18000000
        );

        rounded(
            ctx,
            x - 1,
            y,
            w + 2,
            h + 2,
            7,
            0x22000000
        );

        // Основная панель

        rounded(
            ctx,
            x,
            y,
            w,
            h,
            6,
            0xD91A1922
        );
    }

    private static void save() {

        try {

            Properties properties = new Properties();

            for (Element element : elements.values()) {

                String name = element.name;

                properties.setProperty(
                    name + ".x",
                    Float.toString(element.x)
                );

                properties.setProperty(
                    name + ".y",
                    Float.toString(element.y)
                );

                properties.setProperty(
                    name + ".scale",
                    Float.toString(element.scale)
                );
            }

            Files.createDirectories(CONFIG.getParent());

            try (var output = Files.newOutputStream(CONFIG)) {

                properties.store(
                    output,
                    "Gryyznylka HUD Layout"
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static float readFloat(
        Properties properties,
        String key,
        float fallback
    ) {
        try {

            float result = Float.parseFloat(
                properties.getProperty(
                    key,
                    Float.toString(fallback)
                )
            );

            return Float.isFinite(result)
                ? result
                : fallback;

        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void load() {

        if (!Files.exists(CONFIG)) {
            return;
        }

        try (var input = Files.newInputStream(CONFIG)) {

            Properties properties = new Properties();

            properties.load(input);

            for (Element element : elements.values()) {

                String name = element.name;

                element.x = readFloat(
                    properties,
                    name + ".x",
                    element.x
                );

                element.y = readFloat(
                    properties,
                    name + ".y",
                    element.y
                );

                element.scale = Math.max(
                    0.4f,
                    Math.min(
                        2f,
                        readFloat(
                            properties,
                            name + ".scale",
                            element.scale
                        )
                    )
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void init() {

        for (Element element : elements.values()) {
            element.clamp(width, height);
        }
    }

    @Override
    public void render(
        DrawContext ctx,
        int mouseX,
        int mouseY,
        float delta
    ) {

        // Затемнение мира

        ctx.fill(
            0, 0,
            width, height,
            0x55090811
        );

        // Направляющие по центру

        ctx.fill(
            width / 2,
            0,
            width / 2 + 1,
            height,
            0x25B9A5FF
        );

        ctx.fill(
            0,
            height / 2,
            width,
            height / 2 + 1,
            0x25B9A5FF
        );

        // Предпросмотр элементов

        for (Element element : elements.values()) {

            element.clamp(width, height);

            boolean hovered = element.contains(
                mouseX,
                mouseY
            );

            boolean active = selected == element;

            int x = Math.round(element.x);
            int y = Math.round(element.y);

            int w = element.scaledWidth();
            int h = element.scaledHeight();

            if (hovered || active) {

                rounded(
                    ctx,
                    x - 2,
                    y - 2,
                    w + 4,
                    h + 4,
                    7,
                    active
                        ? 0xAAB9A5FF
                        : 0x66B9A5FF
                );
            }

            begin(
                ctx,
                element.name,
                element.width,
                element.height
            );

            panel(
                ctx,
                0,
                0,
                element.width,
                element.height
            );

            String preview = switch (element.name) {

                case "Watermark" ->
                    "Gryyznylka | 144 FPS | 32 ms";

                case "Keybinds" ->
                    "Keybinds";

                case "Clock" ->
                    "19:42:31";

                case "Coordinates" ->
                    "X 124  Y 68  Z 321";

                case "Armor HUD" ->
                    "Armor: 20";

                case "Health HUD" ->
                    "20.0 HP";

                case "TargetHUD" ->
                    "TargetHUD";

                case "Notifications" ->
                    "Notifications";

                case "Compass" ->
                    "NORTH  180°";

                case "DistanceHUD" ->
                    "2.84 m";

                case "AbsorptionHUD" ->
                    "+4.0 HP";

                case "LowHealth" ->
                    "LOW HEALTH";

                default -> element.name;
            };

            if (element.name.equals("AttackCooldown")) {

                rounded(
                    ctx,
                    2, 2,
                    element.width - 4,
                    4,
                    2,
                    ACCENT
                );

            } else if (element.name.equals("TargetHUD")) {

                rounded(
                    ctx,
                    7, 7,
                    40, 40,
                    7,
                    0xFF3C3153
                );

                ctx.drawCenteredTextWithShadow(
                    textRenderer,
                    "G",
                    27, 22,
                    ACCENT
                );

                ctx.drawText(
                    textRenderer,
                    "Gryyznylka",
                    53, 9,
                    WHITE,
                    false
                );

                ctx.drawText(
                    textRenderer,
                    "18.5 HP",
                    53, 23,
                    GRAY,
                    false
                );

                rounded(
                    ctx,
                    53, 38,
                    95, 5,
                    2,
                    0xFF393442
                );

                rounded(
                    ctx,
                    53, 38,
                    81, 5,
                    2,
                    ACCENT
                );

            } else if (element.name.equals("Keybinds")) {

                ctx.drawText(
                    textRenderer,
                    "Keybinds",
                    9, 7,
                    WHITE,
                    false
                );

                ctx.drawText(
                    textRenderer,
                    "Menu",
                    9, 25,
                    GRAY,
                    false
                );

                ctx.drawText(
                    textRenderer,
                    "RSHIFT",
                    83, 25,
                    ACCENT,
                    false
                );

            } else {

                String clipped = textRenderer.trimToWidth(
                    preview,
                    Math.max(1, element.width - 12)
                );

                ctx.drawText(
                    textRenderer,
                    clipped,
                    6,
                    Math.max(
                        1,
                        (element.height - 8) / 2
                    ),
                    WHITE,
                    false
                );
            }

            end(ctx);
        }

        // Размер выбранного элемента

        if (selected != null) {

            String size =
                selected.name
                + "  "
                + Math.round(selected.scale * 100)
                + "%";

            int textWidth = textRenderer.getWidth(size);

            int sx = Math.max(
                3,
                Math.min(
                    mouseX + 10,
                    width - textWidth - 18
                )
            );

            int sy = Math.max(3, mouseY - 25);

            rounded(
                ctx,
                sx, sy,
                textWidth + 12,
                18,
                5,
                0xF01A1922
            );

            ctx.drawText(
                textRenderer,
                size,
                sx + 6,
                sy + 5,
                ACCENT,
                false
            );
        }

        // Подсказки

        String help =
            "ЛКМ: размер | ПКМ: перемещение | СКМ: сброс | ESC: выход";

        int helpWidth = textRenderer.getWidth(help) + 20;

        if (helpWidth < width - 8) {

            int hx = (width - helpWidth) / 2;
            int hy = height - 27;

            rounded(
                ctx,
                hx, hy,
                helpWidth,
                20,
                6,
                0xE6191821
            );

            ctx.drawCenteredTextWithShadow(
                textRenderer,
                help,
                width / 2,
                hy + 6,
                ACCENT
            );
        }
    }

    @Override
    public boolean mouseClicked(
        Click click,
        boolean doubled
    ) {

        double mouseX = click.x();
        double mouseY = click.y();

        var list = new ArrayList<>(elements.values());

        for (int i = list.size() - 1; i >= 0; i--) {

            Element element = list.get(i);

            if (!element.contains(mouseX, mouseY)) {
                continue;
            }

            // Средняя кнопка — сброс

            if (click.button() == 2) {

                element.reset();
                element.clamp(width, height);

                save();

                return true;
            }

            if (click.button() != 0
                && click.button() != 1) {

                return false;
            }

            selected = element;

            action = click.button();

            startMouseX = mouseX;
            startMouseY = mouseY;

            startX = element.x;
            startY = element.y;

            startScale = element.scale;

            return true;
        }

        return false;
    }

    @Override
    public boolean mouseDragged(
        Click click,
        double offsetX,
        double offsetY
    ) {

        if (selected == null) {
            return false;
        }

        double mouseX = click.x();
        double mouseY = click.y();

        // ЛКМ — изменение размера

        if (action == 0) {

            float difference =
                (float) (mouseX - startMouseX) / 100f;

            selected.scale = Math.max(
                0.4f,
                Math.min(
                    2.0f,
                    startScale + difference
                )
            );
        }

        // ПКМ — перемещение

        if (action == 1) {

            selected.x = startX
                + (float) (mouseX - startMouseX);

            selected.y = startY
                + (float) (mouseY - startMouseY);
        }

        selected.clamp(width, height);

        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {

        if (selected != null) {

            selected = null;

            action = -1;

            save();

            return true;
        }

        return false;
    }

    @Override
    public void close() {

        save();

        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
