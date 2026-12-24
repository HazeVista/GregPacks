package com.astrogreg.gregpacks.integration.curios;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.client.OmniPackBackRenderer;
import com.astrogreg.gregpacks.common.data.block.GregPacksBlocks;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.mojang.blaze3d.vertex.PoseStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public class OmniPackCurioRenderer implements ICurioRenderer {

    private static final OmniPackCurioRenderer INSTANCE = new OmniPackCurioRenderer();

    public static void register() {
        for (OmniPackTier tier : OmniPackTier.values()) {
            CuriosRendererRegistry.register(GregPacksBlocks.getItemForTier(tier), () -> INSTANCE);
        }
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
                                                                          ItemStack stack, SlotContext slotContext,
                                                                          PoseStack poseStack,
                                                                          RenderLayerParent<T, M> renderLayerParent,
                                                                          MultiBufferSource bufferSource,
                                                                          int light, float limbSwing,
                                                                          float limbSwingAmount,
                                                                          float partialTicks, float ageInTicks,
                                                                          float netHeadYaw, float headPitch) {
        OmniPackBackRenderer.renderPackOnBack(stack, poseStack, bufferSource, light, limbSwing, limbSwingAmount);
    }
}
