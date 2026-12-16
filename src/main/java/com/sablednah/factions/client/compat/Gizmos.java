package com.sablednah.factions.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * The two calls the border makes on 1.21.11's {@code net.minecraft.gizmos.Gizmos}, for a Minecraft
 * that does not have it.
 *
 * <p>Same names and arguments on purpose, so {@code ClaimBorderRenderer} differs from the newer
 * lines by its imports and its entry point and by nothing that decides what is drawn. Vanilla's
 * class collects shapes into whatever collector is active; this one collects into two buffers
 * between {@link #begin} and {@link #end}, and is only ever used from the render thread.</p>
 *
 * <h2>Matching what the newer lines look like</h2>
 *
 * <p>Read from 1.21.11's pipelines rather than judged by eye: quads are {@code position_color},
 * blended and <b>culled</b>, so a panel's fill shows from one side; lines use the lines shader at
 * their own width. The one deliberate difference is that the quads do not write depth. Vanilla
 * sorts them instead, which is the other way to stop one translucent panel hiding the next.</p>
 *
 * <p>Both shaders are ones Iris replaces with the pack's own, so the border needs no
 * {@code ShaderPackCompat} here: that class exists for a 1.21.11 render pipeline Iris had no
 * program for.</p>
 */
public final class Gizmos {

    private static final ByteBufferBuilder QUAD_BYTES = new ByteBufferBuilder(1 << 18);
    private static final ByteBufferBuilder LINE_BYTES = new ByteBufferBuilder(1 << 16);

    private static BufferBuilder quads;
    private static BufferBuilder lines;
    private static PoseStack.Pose pose;
    private static Vec3 camera;
    private static float width;

    /** Start a frame. Positions given to the calls below are world positions, as in vanilla's. */
    public static void begin(PoseStack.Pose at, Vec3 cameraPosition) {
        pose = at;
        camera = cameraPosition;
        quads = new BufferBuilder(QUAD_BYTES, VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_COLOR);
        lines = new BufferBuilder(LINE_BYTES, VertexFormat.Mode.LINES,
                DefaultVertexFormat.POSITION_COLOR_NORMAL);
    }

    /** ⚠ One width per frame: the width is a uniform here, where 1.21.11 carries it per line. */
    public static void line(Vec3 from, Vec3 to, int argb, float lineWidth) {
        width = lineWidth;
        Vec3 along = to.subtract(from).normalize();
        lineEnd(from, argb, along);
        lineEnd(to, argb, along);
    }

    private static void lineEnd(Vec3 at, int argb, Vec3 along) {
        lines.addVertex(pose, (float) (at.x - camera.x), (float) (at.y - camera.y),
                        (float) (at.z - camera.z))
                .setColor(argb)
                .setNormal(pose, (float) along.x, (float) along.y, (float) along.z);
    }

    public static void rect(Vec3 a, Vec3 b, Vec3 c, Vec3 d, GizmoStyle style) {
        corner(a, style.fill());
        corner(b, style.fill());
        corner(c, style.fill());
        corner(d, style.fill());
    }

    /** Only {@link Direction#UP}, the one face the border draws; the winding is vanilla's. */
    public static void rect(Vec3 min, Vec3 max, Direction face, GizmoStyle style) {
        if (face != Direction.UP) {
            throw new IllegalArgumentException("Only the top face is implemented, not " + face);
        }
        rect(new Vec3(min.x, max.y, min.z), new Vec3(min.x, max.y, max.z),
                new Vec3(max.x, max.y, max.z), new Vec3(max.x, max.y, min.z), style);
    }

    private static void corner(Vec3 at, int argb) {
        quads.addVertex(pose, (float) (at.x - camera.x), (float) (at.y - camera.y),
                (float) (at.z - camera.z)).setColor(argb);
    }

    /** Draw what was collected, and put the render state back the way vanilla leaves it. */
    public static void end() {
        MeshData filled = quads.build();
        MeshData edges = lines.build();
        quads = null;
        lines = null;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        if (filled != null) {
            RenderSystem.enableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(filled);
        }
        if (edges != null) {
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
            RenderSystem.lineWidth(width);
            BufferUploader.drawWithShader(edges);
            RenderSystem.lineWidth(1.0F);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private Gizmos() {}
}
