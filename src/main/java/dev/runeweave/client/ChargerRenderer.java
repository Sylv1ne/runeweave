package dev.runeweave.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.runeweave.game.ChargerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Талисман парит и вращается над алтарём. */
final class ChargerRenderer implements BlockEntityRenderer<ChargerBlockEntity> {
    private final ItemRenderer items;

    ChargerRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(ChargerBlockEntity charger, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        ItemStack stack = charger.talisman();
        if (stack.isEmpty() || charger.getLevel() == null) return;
        float time = charger.getLevel().getGameTime() % 24000 + partialTick;
        pose.pushPose();
        pose.translate(0.5, 1.0 + Math.sin(time / 12.0) * 0.04, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2));
        pose.scale(0.75f, 0.75f, 0.75f);
        items.renderStatic(stack, ItemDisplayContext.GROUND, light, overlay, pose, buffers, charger.getLevel(), 0);
        pose.popPose();
    }
}
