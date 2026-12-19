package gryyznylka;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

import java.util.Locale;

public class VisualCombat {

    private static final int ACCENT = 0xFFB9A5FF;
    private static final int WHITE = 0xFFF1EFF8;
    private static final int GRAY = 0xFFA39EB0;
    private static final int RED = 0xFFFF657A;
    private static final int GOLD = 0xFFFFD76B;

    private static float animatedHealth = 1f;
    private static int previousTarget = -1;

    private static long lastFrame = System.nanoTime();

    public static void register() {

        Gryyznylka.modules.put("TargetHUD", true);
        Gryyznylka.modules.put("DamageFlash", true);
        Gryyznylka.modules.put("LowHealth", true);
        Gryyznylka.modules.put("Compass", false);
        Gryyznylka.modules.put("AttackCooldown", true);
        Gryyznylka.modules.put("DistanceHUD", true);
        Gryyznylka.modules.put("AbsorptionHUD", true);
        Gryyznylka.modules.put("DynamicCrosshair", false);
    }

    private static boolean enabled(String name) {
        return Gryyznylka.enabled(name);
    }

    private static void begin(
        DrawContext ctx,
        String name,
        int width,
        int height
    ) {
        HudEditor.begin(ctx, name, width, height);

        HudEditor.panel(
            ctx,
            0, 0,
            width, height
        );
    }

    private static void end(DrawContext ctx) {
        HudEditor.end(ctx);
    }

    public static void render(DrawContext ctx) {

        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player == null
            || mc.options.hudHidden
            || HudEditor.editing()) {
            return;
        }

        var player = mc.player;
        var font = mc.textRenderer;

        int width = ctx.getScaledWindowWidth();
        int height = ctx.getScaledWindowHeight();

        int centerX = width / 2;
        int centerY = height / 2;

        long now = System.nanoTime();

        float dt = Math.min(
            0.1f,
            (now - lastFrame) / 1_000_000_000f
        );

        lastFrame = now;

        // DAMAGE FLASH

        if (enabled("DamageFlash")
            && player.hurtTime > 0) {

            int alpha = Math.min(
                90,
                player.hurtTime * 7
            );

            for (int i = 0; i < 10; i++) {

                int opacity = alpha * (10 - i) / 10;

                int color =
                    (opacity << 24) | 0x00FF4267;

                ctx.fill(
                    0, i,
                    width, i + 1,
                    color
                );

                ctx.fill(
                    0, height - i - 1,
                    width, height - i,
                    color
                );

                ctx.fill(
                    i, 0,
                    i + 1, height,
                    color
                );

                ctx.fill(
                    width - i - 1, 0,
                    width - i, height,
                    color
                );
            }
        }

        // LOW HEALTH

        if (enabled("LowHealth")
            && player.getHealth() <= 6f
            && player.isAlive()) {

            begin(ctx, "LowHealth", 100, 22);

            ctx.drawCenteredTextWithShadow(
                font,
                "LOW HEALTH",
                50, 7,
                RED
            );

            end(ctx);
        }

        // COMPASS

        if (enabled("Compass")) {

            String direction = player
                .getHorizontalFacing()
                .toString()
                .toUpperCase(Locale.ROOT);

            int yaw = Math.floorMod(
                Math.round(player.getYaw()),
                360
            );

            String text = direction
                + "  " + yaw + "°";

            int panelWidth = Math.max(
                100,
                font.getWidth(text) + 18
            );

            begin(
                ctx,
                "Compass",
                panelWidth,
                22
            );

            ctx.drawCenteredTextWithShadow(
                font,
                text,
                panelWidth / 2,
                7,
                ACCENT
            );

            end(ctx);
        }

        // ATTACK COOLDOWN

        float cooldown = Math.max(
            0f,
            Math.min(
                1f,
                player.getAttackCooldownProgress(0f)
            )
        );

        if (enabled("AttackCooldown")) {

            HudEditor.begin(
                ctx,
                "AttackCooldown",
                48, 8
            );

            HudEditor.rounded(
                ctx,
                0, 0,
                48, 8,
                4,
                0xC91A1922
            );

            HudEditor.rounded(
                ctx,
                2, 2,
                44, 4,
                2,
                0xFF393442
            );

            int progress = (int) (44 * cooldown);

            if (progress > 0) {

                HudEditor.rounded(
                    ctx,
                    2, 2,
                    progress, 4,
                    2,
                    cooldown >= 0.99f
                        ? ACCENT
                        : 0xFF806BA6
                );
            }

            end(ctx);
        }

        // DYNAMIC CROSSHAIR

        if (enabled("DynamicCrosshair")) {

            int gap = 3
                + (int) ((1f - cooldown) * 5);

            ctx.fill(
                centerX - gap - 4,
                centerY,
                centerX - gap,
                centerY + 1,
                ACCENT
            );

            ctx.fill(
                centerX + gap,
                centerY,
                centerX + gap + 4,
                centerY + 1,
                ACCENT
            );

            ctx.fill(
                centerX,
                centerY - gap - 4,
                centerX + 1,
                centerY - gap,
                ACCENT
            );

            ctx.fill(
                centerX,
                centerY + gap,
                centerX + 1,
                centerY + gap + 4,
                ACCENT
            );
        }

        // ABSORPTION HUD

        if (enabled("AbsorptionHUD")
            && player.getAbsorptionAmount() > 0f) {

            String text = String.format(
                Locale.ROOT,
                "+%.1f HP",
                player.getAbsorptionAmount()
            );

            int w = Math.max(
                80,
                font.getWidth(text) + 16
            );

            begin(
                ctx,
                "AbsorptionHUD",
                w, 20
            );

            ctx.drawCenteredTextWithShadow(
                font,
                text,
                w / 2,
                6,
                GOLD
            );

            end(ctx);
        }

        // TARGET HUD

        if (mc.targetedEntity instanceof LivingEntity target
            && target != player
            && target.isAlive()) {

            float health = target.getHealth();

            float maxHealth = Math.max(
                1f,
                target.getMaxHealth()
            );

            float percent = Math.max(
                0f,
                Math.min(
                    1f,
                    health / maxHealth
                )
            );

            if (previousTarget != target.getId()) {

                animatedHealth = percent;
                previousTarget = target.getId();
            }

            float speed =
                1f - (float) Math.exp(-12f * dt);

            animatedHealth +=
                (percent - animatedHealth) * speed;

            if (enabled("TargetHUD")) {

                begin(
                    ctx,
                    "TargetHUD",
                    158, 54
                );

                // Avatar background

                HudEditor.rounded(
                    ctx,
                    7, 7,
                    40, 40,
                    7,
                    0xFF382E4D
                );

                HudEditor.rounded(
                    ctx,
                    10, 10,
                    34, 34,
                    6,
                    0xFF493960
                );

                String name =
                    target.getName().getString();

                String initial = name.isEmpty()
                    ? "?"
                    : name.substring(
                        0,
                        name.offsetByCodePoints(0, 1)
                    );

                ctx.drawCenteredTextWithShadow(
                    font,
                    initial,
                    27, 22,
                    ACCENT
                );

                // Target name

                String shortName = font.trimToWidth(
                    name,
                    97
                );

                ctx.drawText(
                    font,
                    shortName,
                    53, 8,
                    WHITE,
                    false
                );

                // Health information

                String hp = String.format(
                    Locale.ROOT,
                    "%.1f / %.1f HP",
                    health,
                    maxHealth
                );

                ctx.drawText(
                    font,
                    font.trimToWidth(hp, 98),
                    53, 22,
                    GRAY,
                    false
                );

                // Health background

                HudEditor.rounded(
                    ctx,
                    53, 38,
                    95, 5,
                    2,
                    0xFF393442
                );

                // Animated health bar

                int barWidth = Math.round(
                    95 * animatedHealth
                );

                int healthColor =
                    animatedHealth > 0.3f
                    ? ACCENT
                    : RED;

                if (barWidth > 0) {

                    HudEditor.rounded(
                        ctx,
                        53, 38,
                        barWidth, 5,
                        2,
                        healthColor
                    );
                }

                end(ctx);
            }

            // DISTANCE HUD

            if (enabled("DistanceHUD")) {

                float distance =
                    player.distanceTo(target);

                String text = String.format(
                    Locale.ROOT,
                    "%.2f m",
                    distance
                );

                begin(
                    ctx,
                    "DistanceHUD",
                    60, 18
                );

                ctx.drawCenteredTextWithShadow(
                    font,
                    text,
                    30, 5,
                    ACCENT
                );

                end(ctx);
            }

        } else {

            previousTarget = -1;
        }
    }
}
