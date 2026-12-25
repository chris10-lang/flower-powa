package com.example.xrayhub;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Boxes and tracers for the selected blocks, drawn flat on top of the screen. */
public final class Esp {
    public static boolean enabled = false;
    public static boolean tracers = true;
    private static final int RADIUS = 4, LIMIT = 200;
    private static List<BlockPos> found = List.of();
    private static int ticks = 0;

    public static void tick(Minecraft client) {
        if (!enabled || client.level == null || client.player == null) {
            found = List.of();
            ticks = 0;
            return;
        }
        if (ticks++ % 20 != 0) return;
        List<BlockPos> next = new ArrayList<>();
        int cx = client.player.chunkPosition().x, cz = client.player.chunkPosition().z;
        for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
            for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                LevelChunk chunk = client.level.getChunk(x, z);
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section.hasOnlyAir() || !section.maybeHas(XrayState::isSelected)) continue;
                    int baseY = SectionPos.sectionToBlockCoord(client.level.getSectionYFromSectionIndex(i));
                    for (int bx = 0; bx < 16; bx++)
                        for (int by = 0; by < 16; by++)
                            for (int bz = 0; bz < 16; bz++)
                                if (XrayState.isSelected(section.getBlockState(bx, by, bz)))
                                    next.add(new BlockPos(x * 16 + bx, baseY + by, z * 16 + bz));
                }
            }
        }
        BlockPos here = client.player.blockPosition();
        next.sort(Comparator.comparingDouble(p -> p.distSqr(here)));
        found = next.size() > LIMIT ? new ArrayList<>(next.subList(0, LIMIT)) : next;
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (!enabled || client.player == null || client.screen != null) return;
        float part = delta.getGameTimeDeltaPartialTick(true);
        Vec3 eye = client.player.getEyePosition(part);
        double yaw = Math.toRadians(client.player.getViewYRot(part));
        double pitch = Math.toRadians(client.player.getViewXRot(part));
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double cx = g.guiWidth() / 2.0, cy = g.guiHeight() / 2.0;
        double focal = cy / Math.tan(Math.toRadians(client.options.fov().get()) / 2);

        for (BlockPos pos : found) {
            double[][] p = new double[8][];
            boolean allInFront = true;
            for (int i = 0; i < 8; i++) {
                Vec3 d = new Vec3(pos.getX() + (i & 1), pos.getY() + ((i >> 1) & 1), pos.getZ() + ((i >> 2) & 1)).subtract(eye);
                double depth = d.dot(forward);
                if (depth < 0.1) { allInFront = false; break; }
                p[i] = new double[]{cx + d.dot(right) / depth * focal, cy - d.dot(up) / depth * focal};
            }
            if (allInFront) {
                for (int i = 0; i < 8; i++)
                    for (int bit = 1; bit <= 4; bit <<= 1)
                        if ((i & bit) == 0) line(g, p[i][0], p[i][1], p[i | bit][0], p[i | bit][1], 0xFF00FFAA);
            }
            if (tracers) {
                Vec3 d = Vec3.atCenterOf(pos).subtract(eye);
                double depth = d.dot(forward), x = d.dot(right), y = -d.dot(up);
                if (depth >= 0.1) {
                    line(g, cx, cy, cx + x / depth * focal, cy + y / depth * focal, 0x99FFFF00);
                } else {
                    // Behind you: point toward the side to turn to.
                    double len = Math.max(0.001, Math.hypot(x, y));
                    line(g, cx, cy, cx + x / len * cx * 2, cy + y / len * cx * 2, 0x99FFFF00);
                }
            }
        }
    }

    private static void line(GuiGraphics g, double x1, double y1, double x2, double y2, int color) {
        int length = (int) Math.min(4000, Math.hypot(x2 - x1, y2 - y1));
        g.pose().pushMatrix();
        g.pose().translate((float) x1, (float) y1);
        g.pose().rotate((float) Math.atan2(y2 - y1, x2 - x1));
        g.fill(0, 0, length, 1, color);
        g.pose().popMatrix();
    }
}
