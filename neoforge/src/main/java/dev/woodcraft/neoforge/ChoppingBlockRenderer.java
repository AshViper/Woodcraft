package dev.woodcraft.neoforge;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws each piece as a box. Bark / ring textures are sliced out of the log's own texture
 * (never scaled), cut faces use the cut_face texture.
 */
public class ChoppingBlockRenderer implements BlockEntityRenderer<ChoppingBlockEntity> {
    private static final float TOP = 10f / 16f;
    private static final float GAP = 0.6f / 16f;
    private static final float E = 0.002f;
    /** Average colour of cut_face.png; the cut face is tinted by (log top colour / this). */
    private static final int[] CUT_AVG = {236, 187, 115};
    private static final Map<TextureAtlasSprite, int[]> AVG = new HashMap<>();
    private static boolean bottomFace;
    private static int tintR = 255, tintG = 255, tintB = 255;
    private static final ResourceLocation CUT_TEX = ResourceLocation.fromNamespaceAndPath(WoodcraftNeoForge.MODID, "textures/block/cut_face.png");

    public ChoppingBlockRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static TextureAtlasSprite spriteOf(BakedModel model, BlockState state, Direction dir) {
        var quads = model.getQuads(state, dir, RandomSource.create(42L));
        return quads.isEmpty() ? model.getParticleIcon() : quads.get(0).getSprite();
    }

    private static void setTint(TextureAtlasSprite top) {
        int[] avg = average(top);
        tintR = (255 + Math.min(255, avg[0] * 255 / CUT_AVG[0])) / 2;
        tintG = (255 + Math.min(255, avg[1] * 255 / CUT_AVG[1])) / 2;
        tintB = (255 + Math.min(255, avg[2] * 255 / CUT_AVG[2])) / 2;
    }

    /** Draws one standalone piece (item / placed firewood) with its corner at the origin of a unit cell. */
    public static void renderStandalone(PoseStack ps, MultiBufferSource buf, BlockState log,
                                        ChoppingBlockEntity.Piece p, int light, int overlay) {
        renderStandalone(ps, buf, log, p, light, overlay, false);
    }

    /** @param bottom also draw the underside (needed when the piece lies on its side) */
    public static void renderStandalone(PoseStack ps, MultiBufferSource buf, BlockState log,
                                        ChoppingBlockEntity.Piece p, int light, int overlay, boolean bottom) {
        bottomFace = bottom;
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(log);
        TextureAtlasSprite side = spriteOf(model, log, Direction.NORTH);
        TextureAtlasSprite top = spriteOf(model, log, Direction.UP);
        setTint(top);
        ps.pushPose();
        ps.translate(0.5 - p.w() / 32.0, 0, 0.5 - p.d() / 32.0);
        ps.scale(p.w() / 16f, 0.5f, p.d() / 16f);
        drawPiece(buf.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), false, ps, p, side, top, light, overlay);
        if (p.cuts != 0) {
            drawPiece(buf.getBuffer(RenderType.entityCutoutNoCull(CUT_TEX)), true, ps, p, side, top, light, overlay);
        }
        ps.popPose();
        bottomFace = false;
    }

    private static int[] average(TextureAtlasSprite sp) {
        return AVG.computeIfAbsent(sp, k -> {
            NativeImage img = k.contents().getOriginalImage();
            int w = img.getWidth(), h = Math.min(img.getHeight(), w);
            long r = 0, g = 0, b = 0;
            int n = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = img.getPixelRGBA(x, y);
                    if (((c >>> 24) & 255) < 128) continue;
                    r += c & 255; g += (c >> 8) & 255; b += (c >> 16) & 255;
                    n++;
                }
            }
            return n == 0 ? new int[]{255, 255, 255} : new int[]{(int) (r / n), (int) (g / n), (int) (b / n)};
        });
    }

    @Override
    public void render(ChoppingBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null) return;
        BlockState log = be.getLogState();
        if (log == null) return;
        float now = be.getLevel().getGameTime() + pt;

        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(log);
        TextureAtlasSprite side = spriteOf(model, log, Direction.NORTH);
        TextureAtlasSprite top = spriteOf(model, log, Direction.UP);

        setTint(top);

        float t = now - be.getLastHitTime();
        float wobble = 0, sink = 0;
        if (t >= 0 && t < 24) {
            wobble = (float) (Math.sin(t * 1.7) * Math.exp(-t * 0.3) * 4.0);
            sink = (float) (Math.exp(-t * 0.7) * 0.02);
        }

        // Two passes: a MultiBufferSource only keeps one RenderType building at a time,
        // so finish every piece's bark/ring faces before touching the cut-face buffer.
        for (int pass = 0; pass < 2; pass++) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(pass == 0 ? TextureAtlas.LOCATION_BLOCKS : CUT_TEX));
        for (ChoppingBlockEntity.Piece p : be.getPieces()) {
            if (pass == 1 && p.cuts == 0) continue;
            float w = p.w(), d = p.d();
            float cx = (4f + (p.x0 + p.x1) / 2f) / 16f;
            float cz = (4f + (p.z0 + p.z1) / 2f) / 16f;

            float k = Math.min(1f, (now - p.born) / 7f);
            float ease = 1f - (float) Math.pow(1f - k, 3);
            float lean = p.side == 0 ? 0f : 2.5f * ease + 2f * (float) Math.sin(Math.PI * k);
            float gap = p.side * GAP * ease;

            ps.pushPose();
            ps.translate(0.5, TOP - sink, 0.5);
            ps.mulPose(Axis.XP.rotationDegrees(wobble));
            ps.mulPose(Axis.ZP.rotationDegrees(wobble * 0.6f));
            // pivot on the outer bottom edge, so the foot stays on the stump and the inner side lifts
            float ox = p.axis == 0 ? p.side * w / 32f : 0f, oz = p.axis == 1 ? p.side * d / 32f : 0f;
            ps.translate(cx - 0.5 + ox + (p.axis == 0 ? gap : 0), 0, cz - 0.5 + oz + (p.axis == 1 ? gap : 0));
            if (p.axis == 0) ps.mulPose(Axis.ZP.rotationDegrees(-p.side * lean));
            else ps.mulPose(Axis.XP.rotationDegrees(p.side * lean));
            ps.translate(-ox - w / 32f, 0, -oz - d / 32f);
            ps.scale(w / 16f, 0.5f, d / 16f);
            drawPiece(vc, pass == 1, ps, p, side, top, light, overlay);
            ps.popPose();
        }
        }
    }

    /** Unit cube (scaled by the pose). uFrac/vFrac are positions on the whole 8x8 log, so slices line up. */
    private static void drawPiece(VertexConsumer vc, boolean cutPass, PoseStack ps, ChoppingBlockEntity.Piece p,
                                  TextureAtlasSprite side, TextureAtlasSprite top, int light, int overlay) {
        var pose = ps.last();
        // top (y = 1): u along x, v along z
        if (!cutPass) quad(vc, pose, top, 0, 1 + E, 0, 1, 1 + E, 0, 1, 1 + E, 1, 0, 1 + E, 1,
                p.x0 / 8f, p.z0 / 8f, p.x1 / 8f, p.z1 / 8f, 0, 1, 0, light, overlay);
        if (!cutPass && bottomFace) quad(vc, pose, top, 0, -E, 0, 1, -E, 0, 1, -E, 1, 0, -E, 1,
                p.x0 / 8f, p.z0 / 8f, p.x1 / 8f, p.z1 / 8f, 0, -1, 0, light, overlay);
        for (int f = 0; f < 4; f++) {
            boolean xFace = f < 2;
            boolean high = (f & 1) == 1;
            float fixed = high ? 1f + E : -E;
            float u0 = (xFace ? p.z0 : p.x0) / 8f, u1 = (xFace ? p.z1 : p.x1) / 8f;
            float nx = xFace ? (high ? 1 : -1) : 0, nz = xFace ? 0 : (high ? 1 : -1);
            boolean isCut = (p.cuts & (1 << f)) != 0;
            if (isCut != cutPass) continue;
            TextureAtlasSprite sp = isCut ? null : side;
            float ax0 = xFace ? fixed : 0, az0 = xFace ? 0 : fixed;
            float ax1 = xFace ? fixed : 1, az1 = xFace ? 1 : fixed;
            // bottom-left, bottom-right, top-right, top-left
            quad(vc, pose, sp, ax0, 0, az0, ax1, 0, az1, ax1, 1, az1, ax0, 1, az0,
                    u0, 0f, u1, 1f, nx, 0, nz, light, overlay);
        }
    }

    /**
     * Emits one quad. UVs: u from uA..uB across the first edge, v from vA..vB downwards (top edge = vA).
     * sprite == null means the texture is a standalone image with uv 0..1.
     */
    private static void quad(VertexConsumer vc, PoseStack.Pose pose, TextureAtlasSprite sp,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float uA, float vA, float uB, float vB, float nx, float ny, float nz,
                             int light, int overlay) {
        boolean isTop = ny != 0;
        if (sp == null) { nx = 0; ny = 1; nz = 0; }
        float[][] pts = {{x0, y0, z0}, {x1, y1, z1}, {x2, y2, z2}, {x3, y3, z3}};
        // uv per corner
        float[][] uv = isTop
                ? new float[][]{{uA, vA}, {uB, vA}, {uB, vB}, {uA, vB}}
                : new float[][]{{uA, vB}, {uB, vB}, {uB, vA}, {uA, vA}};
        for (int i = 0; i < 4; i++) {
            float u = uv[i][0], v = uv[i][1];
            if (sp != null) {
                u = Mth.lerp(u, sp.getU0(), sp.getU1());
                v = Mth.lerp(v, sp.getV0(), sp.getV1());
            }
            boolean tint = sp == null;
            vtx(vc, pose, pts[i][0], pts[i][1], pts[i][2], u, v, nx, ny, nz,
                    tint ? tintR : 255, tint ? tintG : 255, tint ? tintB : 255, light, overlay);
        }
    }

    private static void vtx(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                            float nx, float ny, float nz, int r, int g, int b, int light, int overlay) {
        vc.addVertex(pose, x, y, z).setColor(r, g, b, 255).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    @Override
    public boolean shouldRenderOffScreen(ChoppingBlockEntity be) { return false; }
}
