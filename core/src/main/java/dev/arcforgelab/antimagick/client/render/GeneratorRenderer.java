package dev.arcforgelab.antimagick.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.arcforgelab.antimagick.registry.ModBlocks;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An unlit, depth-tested containment core, rendered in the shell's air cell. */
public final class GeneratorRenderer implements BlockEntityRenderer<GeneratorBlockEntity> {
    private static final int RING_SEGMENTS = 48;
    private static final int TUBE_SIDES = 6;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    public GeneratorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(GeneratorBlockEntity controller, float partialTick, PoseStack poses,
            MultiBufferSource buffers, int light, int overlay) {
        if (!controller.isDomeActive() || controller.getLevel() == null) return;

        double time = controller.getLevel().getGameTime() + (double) partialTick;
        float pulse = (float) Math.sin(time * 0.12);
        poses.pushPose();
        poses.translate(controller.structureCenter().getX() - controller.getBlockPos().getX() + 0.5,
                controller.structureCenter().getY() - controller.getBlockPos().getY() + 0.5,
                controller.structureCenter().getZ() - controller.getBlockPos().getZ() + 0.5);

        // Vanilla's lightning shader uses position/color only: these vertices stay fullbright
        // without a lightmap, but the shell still occludes them through normal depth testing.
        VertexConsumer vertices = buffers.getBuffer(RenderType.lightning());
        for (Direction direction : Direction.values()) {
            if (!controller.getLevel().getBlockState(controller.structureCenter().relative(direction))
                    .is(ModBlocks.FLUX_EMITTER.get())) continue;
            Vec3 axis = Vec3.atLowerCornerOf(direction.getNormal());
            beam(poses, vertices, axis.scale(0.37), axis.scale(0.07), 0.024F, 56, 168, 255, 40);
            beam(poses, vertices, axis.scale(0.37), axis.scale(0.07), 0.007F, 185, 245, 255, 230);
            for (int spark = 0; spark < 2; spark++) {
                double progress = Mth.frac(time * 0.045 + direction.ordinal() * 0.137 + spark * 0.5);
                Vec3 point = axis.scale(0.37 - progress * 0.27);
                spark(poses, vertices, point, 0.013F, 190, 245, 255, 230);
            }
        }

        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees((float) ((time * 3.0) % 360.0)));
        poses.mulPose(Axis.XP.rotationDegrees((float) ((time * 2.0) % 360.0)));
        sphere(poses, vertices, 0.155F + pulse * 0.007F, 94, 205, 255, 115);
        sphere(poses, vertices, 0.205F + pulse * 0.009F, 56, 133, 255, 25);
        ring(poses, vertices, 0.25F, 0.009F, 125, 225, 255, 200);
        poses.popPose();

        poses.pushPose();
        poses.mulPose(Axis.XP.rotationDegrees((float) ((time * -2.5) % 360.0)));
        poses.mulPose(Axis.YP.rotationDegrees((float) ((time * 1.5) % 360.0)));
        ring(poses, vertices, 0.305F, 0.008F, 175, 125, 255, 180);
        poses.mulPose(Axis.YP.rotationDegrees(90.0F));
        ring(poses, vertices, 0.335F, 0.006F, 85, 195, 255, 140);
        poses.popPose();

        // Animated glints are geometry rather than particles spawned from a render callback.
        // Their number and speed stay fixed at every frame rate, and stop immediately with the core.
        for (int index = 0; index < 10; index++) {
            double angle = time * 0.04 + index * Math.PI * 2.0 / 10.0;
            double latitude = Math.sin(time * 0.025 + index * 2.4) * 0.8;
            double horizontal = Math.cos(latitude) * 0.28;
            spark(poses, vertices, new Vec3(Math.cos(angle) * horizontal,
                    Math.sin(latitude) * 0.28, Math.sin(angle) * horizontal), 0.008F,
                    175, 225, 255, 200);
        }
        poses.popPose();
    }

    private static void beam(PoseStack poses, VertexConsumer vertices, Vec3 from, Vec3 to,
            float radius, int red, int green, int blue, int alpha) {
        Vec3 direction = to.subtract(from).normalize();
        Vec3 reference = Math.abs(direction.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side = direction.cross(reference).normalize().scale(radius);
        Vec3 up = direction.cross(side).normalize().scale(radius);
        for (int index = 0; index < TUBE_SIDES; index++) {
            float angle = index * TWO_PI / TUBE_SIDES;
            float nextAngle = (index + 1) * TWO_PI / TUBE_SIDES;
            Vec3 first = side.scale(Mth.cos(angle)).add(up.scale(Mth.sin(angle)));
            Vec3 next = side.scale(Mth.cos(nextAngle)).add(up.scale(Mth.sin(nextAngle)));
            quad(poses, vertices, from.add(first), from.add(next), to.add(next), to.add(first), red, green, blue, alpha);
        }
    }

    private static void ring(PoseStack poses, VertexConsumer vertices, float radius, float thickness,
            int red, int green, int blue, int alpha) {
        for (int segment = 0; segment < RING_SEGMENTS; segment++) {
            float angle = segment * TWO_PI / RING_SEGMENTS;
            float nextAngle = (segment + 1) * TWO_PI / RING_SEGMENTS;
            for (int side = 0; side < TUBE_SIDES; side++) {
                float around = side * TWO_PI / TUBE_SIDES;
                float nextAround = (side + 1) * TWO_PI / TUBE_SIDES;
                quad(poses, vertices, ringPoint(angle, around, radius, thickness),
                        ringPoint(nextAngle, around, radius, thickness), ringPoint(nextAngle, nextAround, radius, thickness),
                        ringPoint(angle, nextAround, radius, thickness), red, green, blue, alpha);
            }
        }
    }

    private static Vec3 ringPoint(float angle, float around, float radius, float thickness) {
        float radial = radius + thickness * Mth.cos(around);
        return new Vec3(radial * Mth.cos(angle), radial * Mth.sin(angle), thickness * Mth.sin(around));
    }

    private static void sphere(PoseStack poses, VertexConsumer vertices, float radius,
            int red, int green, int blue, int alpha) {
        final int latitudes = 10;
        final int longitudes = 20;
        for (int latitude = 0; latitude < latitudes; latitude++) {
            float low = latitude * Mth.PI / latitudes - Mth.HALF_PI;
            float high = (latitude + 1) * Mth.PI / latitudes - Mth.HALF_PI;
            for (int longitude = 0; longitude < longitudes; longitude++) {
                float angle = longitude * TWO_PI / longitudes;
                float nextAngle = (longitude + 1) * TWO_PI / longitudes;
                float brightness = 0.72F + 0.28F * Mth.cos(angle + low);
                quad(poses, vertices, spherePoint(low, angle, radius), spherePoint(high, angle, radius),
                        spherePoint(high, nextAngle, radius), spherePoint(low, nextAngle, radius),
                        (int) (red * brightness), (int) (green * brightness), blue, alpha);
            }
        }
    }

    private static Vec3 spherePoint(float latitude, float angle, float radius) {
        float horizontal = radius * Mth.cos(latitude);
        return new Vec3(horizontal * Mth.cos(angle), radius * Mth.sin(latitude), horizontal * Mth.sin(angle));
    }

    private static void spark(PoseStack poses, VertexConsumer vertices, Vec3 center, float radius,
            int red, int green, int blue, int alpha) {
        Vec3 top = center.add(0, radius, 0);
        Vec3 bottom = center.add(0, -radius, 0);
        for (int side = 0; side < 4; side++) {
            float angle = side * Mth.HALF_PI;
            float nextAngle = (side + 1) * Mth.HALF_PI;
            Vec3 first = center.add(radius * Mth.cos(angle), 0, radius * Mth.sin(angle));
            Vec3 next = center.add(radius * Mth.cos(nextAngle), 0, radius * Mth.sin(nextAngle));
            // A repeated last vertex represents a triangle in the shared QUADS buffer.
            quad(poses, vertices, top, next, first, first, red, green, blue, alpha);
            quad(poses, vertices, bottom, first, next, next, red, green, blue, alpha);
        }
    }

    private static void quad(PoseStack poses, VertexConsumer vertices, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
            int red, int green, int blue, int alpha) {
        vertex(poses, vertices, a, red, green, blue, alpha);
        vertex(poses, vertices, b, red, green, blue, alpha);
        vertex(poses, vertices, c, red, green, blue, alpha);
        vertex(poses, vertices, d, red, green, blue, alpha);
    }

    private static void vertex(PoseStack poses, VertexConsumer vertices, Vec3 point,
            int red, int green, int blue, int alpha) {
        vertices.addVertex(poses.last(), (float) point.x, (float) point.y, (float) point.z)
                .setColor(red, green, blue, alpha);
    }

    @Override
    public AABB getRenderBoundingBox(GeneratorBlockEntity controller) {
        // The visible centre is offset from the controller, so its unit cube is too small.
        return new AABB(controller.structureCenter()).inflate(1.0);
    }
}
