package com.astrogreg.gregpacks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

// Renderer for Curios Slot Back
public class OmniPackCurioRenderer implements ICurioRenderer {

    public static final OmniPackCurioRenderer INSTANCE = new OmniPackCurioRenderer();

    private static final float[][] TOOL_ANCHORS = {
            { -0.15f, 0.35f, 0.48f },
            { 0.15f, 0.35f, 0.48f },
    };
    private static final float TOOL_SCALE = 0.35f;
    private static final float TOOL_SWAY_DEG = 5f;

    private static final LoadingCache<CompoundTag, ItemStack> BELT_STACKS = CacheBuilder.newBuilder()
            .weakKeys()
            .build(CacheLoader.from(ItemStack::of));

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
        renderPackOnBack(stack, poseStack, bufferSource, light, limbSwing, limbSwingAmount);
    }

    public static void renderPackOnBack(ItemStack stack, PoseStack poseStack,
                                        MultiBufferSource bufferSource, int light,
                                        float limbSwing, float limbSwingAmount) {
        if (!(stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem)) return;

        poseStack.pushPose();

        poseStack.translate(0.0, 0.30, 0.25);
        poseStack.mulPose(Axis.XP.rotationDegrees(180f));
        poseStack.scale(0.7f, 0.7f, 0.7f);
        poseStack.translate(-0.5, -0.5, -0.5);

        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.level.block.state.BlockState state = blockItem.getBlock().defaultBlockState();
        mc.getBlockRenderer().renderSingleBlock(state, poseStack, bufferSource, light,
                OverlayTexture.NO_OVERLAY);

        poseStack.popPose();

        renderToolsOnBackOfPack(stack, poseStack, bufferSource, light, limbSwing, limbSwingAmount);
    }

    private static void renderToolsOnBackOfPack(ItemStack pack, PoseStack poseStack, MultiBufferSource bufferSource,
                                                int light, float limbSwing, float limbSwingAmount) {
        ListTag belt = OmniPackInventory.peekToolbelt(pack);
        if (belt == null) return;
        byte[] recent = ToolbeltHelper.recentSlots(pack);

        Minecraft mc = Minecraft.getInstance();
        float sway = Mth.sin(limbSwing * 0.6662f) * limbSwingAmount * TOOL_SWAY_DEG;
        int shown = Math.min(recent.length, TOOL_ANCHORS.length);
        for (int i = 0; i < shown; i++) {
            ItemStack tool = beltStack(belt, recent[i] & 0xFF);
            if (tool.isEmpty()) continue;

            float[] anchor = TOOL_ANCHORS[i];

            poseStack.pushPose();
            poseStack.translate(anchor[0], anchor[1], anchor[2]);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180f + sway));
            poseStack.scale(TOOL_SCALE, TOOL_SCALE, TOOL_SCALE);
            mc.getItemRenderer().renderStatic(tool, ItemDisplayContext.GUI, light, OverlayTexture.NO_OVERLAY,
                    poseStack, bufferSource, mc.level, 0);
            poseStack.popPose();
        }
    }

    private static ItemStack beltStack(ListTag belt, int slot) {
        for (int i = 0; i < belt.size(); i++) {
            CompoundTag entry = belt.getCompound(i);
            if ((entry.getByte(OmniPackInventory.TAG_SLOT) & 0xFF) == slot) return BELT_STACKS.getUnchecked(entry);
        }
        return ItemStack.EMPTY;
    }
}
