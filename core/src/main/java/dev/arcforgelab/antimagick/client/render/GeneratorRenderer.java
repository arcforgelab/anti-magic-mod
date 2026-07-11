package dev.arcforgelab.antimagick.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.arcforgelab.antimagick.world.GeneratorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Renders the visible core at the centre of the shell, rather than inside the controller. */
public final class GeneratorRenderer implements BlockEntityRenderer<GeneratorBlockEntity> {
    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public GeneratorRenderer(BlockEntityRendererProvider.Context context) { itemRenderer = context.getItemRenderer(); }

    @Override
    public void render(GeneratorBlockEntity controller, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        if (!controller.isDomeActive()) return;
        double dx = controller.structureCenter().getX() - controller.getBlockPos().getX() + 0.5;
        double dy = controller.structureCenter().getY() - controller.getBlockPos().getY() + 0.5;
        double dz = controller.structureCenter().getZ() - controller.getBlockPos().getZ() + 0.5;
        float rotation = ((controller.getLevel().getGameTime() + partialTick) * 8.0F) % 360.0F;
        poseStack.pushPose();
        poseStack.translate(dx, dy, dz);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.mulPose(Axis.XP.rotationDegrees(25.0F));
        poseStack.scale(1.25F, 1.25F, 1.25F);
        itemRenderer.renderStatic(new ItemStack(Items.AMETHYST_CLUSTER), ItemDisplayContext.FIXED, light, overlay, poseStack, buffers, controller.getLevel(), 0);
        poseStack.popPose();
    }
}
