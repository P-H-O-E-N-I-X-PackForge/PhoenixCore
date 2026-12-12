package net.phoenix.core.client.shader;

import net.irisshaders.iris.gl.uniform.FloatSupplier;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.phoenix.conflux.common.dimension.DisciplineKey;
import net.phoenix.core.PhoenixCore;

import org.joml.Vector3f;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The values the PFT shader pack can read. Declare them in GLSL like any other uniform, for example
 * {@code uniform float pft_pulse;}. Iris only sets a uniform that a program declares.
 * <p>
 * This class refers to Iris types, so it is only loaded from the Iris mixin, which only applies when Iris is present.
 */
public final class PftUniforms {

    private static boolean logged;

    private PftUniforms() {}

    public static void register(UniformHolder uniforms) {
        FloatSupplier pulse = () -> (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 500.0));
        FloatSupplier health = PftUniforms::health;
        IntSupplier discipline = PftUniforms::discipline;

        uniforms.uniform1f(UniformUpdateFrequency.PER_FRAME, "pft_pulse", pulse);
        uniforms.uniform1f(UniformUpdateFrequency.PER_FRAME, "pft_health", health);
        uniforms.uniform1i(UniformUpdateFrequency.PER_TICK, "pft_discipline", discipline);

        for (int i = 0; i < SLOTS; i++) {
            final int slot = i;
            uniforms.uniform3f(UniformUpdateFrequency.PER_FRAME, "pft_planet" + i + "_pos",
                    (Supplier<Vector3f>) () -> planetPos(slot));
            uniforms.uniform3f(UniformUpdateFrequency.PER_FRAME, "pft_planet" + i + "_color",
                    (Supplier<Vector3f>) () -> planetColor(slot));
            uniforms.uniform1f(UniformUpdateFrequency.PER_FRAME, "pft_planet" + i + "_radius",
                    (FloatSupplier) () -> planetField(slot, 2));
            uniforms.uniform1f(UniformUpdateFrequency.PER_FRAME, "pft_planet" + i + "_glow",
                    (FloatSupplier) () -> planetField(slot, 7));
        }
        uniforms.uniform3f(UniformUpdateFrequency.PER_FRAME, "pft_planet_light", (Supplier<Vector3f>) () -> {
            Vector3f l = new Vector3f(LIGHT_DIR).normalize();
            return l.rotateY((float) Math.toRadians(skyYaw()));
        });

        if (!logged) {
            logged = true;
            PhoenixCore.LOGGER.info("[PFT shaders] Added the pft_* uniforms to Iris");
        }
    }

    private static float health() {
        Player player = Minecraft.getInstance().player;
        return player == null ? 1.0f : Math.min(1.0f, player.getHealth() / Math.max(1.0f, player.getMaxHealth()));
    }

    /** 0 in the normal world, then 1 to 5 for the Conflux disciplines. */
    private static int discipline() {
        var level = Minecraft.getInstance().level;
        if (level == null) return 0;
        return switch (DisciplineKey.of(level)) {
            case "void" -> 1;
            case "phoenix" -> 2;
            case "sculk" -> 3;
            case "sealed_a" -> 4;
            case "sealed_b" -> 5;
            default -> 0;
        };
    }

    // ---- the sky bodies, copied from the Conflux sky renderers so the pack can draw them ----

    private static final int SLOTS = 3;
    private static final Vector3f LIGHT_DIR = new Vector3f(1.0f, 0.25f, -0.15f);

    /** orbit radius, speed, body radius, centre x, y, z, colour 0xRRGGBB, glow intensity */
    private static final double[][][] BODIES = {
            {}, // 0: normal world
            { // void
                    { 187, 0.0002, 2.5, 0, 75, 0, 0xFFFFFF, 1.5 },
                    { 200, 0.0001, 1.9, 0, 69, 0, 0xFFFFCC, 1.2 } },
            { // phoenix
                    { 100, 0.001, 7.5, 0, 50, 0, 0xFF6600, 1.2 } },
            { // sculk
                    { 75, 0.0008, 6.25, 0, 44, 0, 0x00FF88, 1.5 },
                    { 94, 0.0006, 5, 0, 38, 0, 0x00FFFF, 1.3 } },
            { // sealed A
                    { 87, 0.0007, 5, 0, 50, 0, 0xFF00FF, 1.1 },
                    { 106, 0.0005, 4.4, 0, 47, 0, 0x00FFFF, 1.0 } },
            { // sealed B
                    { 112, 0.002, 6.25, 0, 44, 0, 0xFF00FF, 1.4 },
                    { 125, 0.0015, 5.6, 0, 50, 0, 0x00FFFF, 1.3 },
                    { 100, 0.0025, 4.4, 0, 38, 0, 0xFFFF00, 1.2 } }
    };

    private static double[] body(int slot) {
        int d = discipline();
        if (d < 0 || d >= BODIES.length || slot >= BODIES[d].length) return null;
        return BODIES[d][slot];
    }

    private static float skyYaw() {
        var level = Minecraft.getInstance().level;
        return level == null ? 0.0f : level.getGameTime() * 0.005f;
    }

    private static float planetField(int slot, int index) {
        double[] b = body(slot);
        return b == null ? 0.0f : (float) b[index];
    }

    /** Where the body is, as a direction-space offset from the camera (the sky is drawn without translation). */
    private static Vector3f planetPos(int slot) {
        double[] b = body(slot);
        var level = Minecraft.getInstance().level;
        if (b == null || level == null) return new Vector3f();
        float angle = (float) ((level.getGameTime() * (float) b[1]) % 360f);
        float radians = (float) Math.toRadians(angle);
        float x = (float) (Math.cos(radians) * b[0] + b[3]);
        float z = (float) (Math.sin(radians) * b[0] + b[5]);
        float y = (float) (Math.sin(radians * 0.5f) * (b[0] * 0.3f) + b[4]);
        return new Vector3f(x, y, z).rotateY((float) Math.toRadians(skyYaw()));
    }

    private static Vector3f planetColor(int slot) {
        double[] b = body(slot);
        if (b == null) return new Vector3f();
        int c = (int) b[6];
        return new Vector3f(((c >> 16) & 0xFF) / 255.0f, ((c >> 8) & 0xFF) / 255.0f, (c & 0xFF) / 255.0f);
    }
}
