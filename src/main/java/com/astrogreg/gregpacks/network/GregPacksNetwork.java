package com.astrogreg.gregpacks.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.network.config.CPacketFeedingConfig;
import com.astrogreg.gregpacks.network.config.CPacketJetpackConfig;
import com.astrogreg.gregpacks.network.config.CPacketMagnetConfig;
import com.astrogreg.gregpacks.network.config.CPacketToolbeltConfig;
import com.astrogreg.gregpacks.network.config.CPacketVoidConfig;
import com.astrogreg.gregpacks.network.inventory.*;
import com.astrogreg.gregpacks.network.jetpack.CPacketJetpackControl;
import com.astrogreg.gregpacks.network.server.SPacketFluidSync;
import com.astrogreg.gregpacks.network.server.SPacketJetpackState;
import com.astrogreg.gregpacks.network.server.SPacketJetpackThrust;
import com.astrogreg.gregpacks.network.server.SPacketPackTopUp;
import com.astrogreg.gregpacks.network.server.SPacketSlotLocks;
import com.astrogreg.gregpacks.network.stonecutter.CPacketStoneCutter;
import com.astrogreg.gregpacks.network.toolbelt.CPacketBeltReturn;
import com.astrogreg.gregpacks.network.toolbelt.CPacketToolbeltSwap;

@SuppressWarnings("all")
public class GregPacksNetwork {

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GregPacks.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    public static void init() {
        CHANNEL.messageBuilder(CPacketOpenOmniPack.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketOpenOmniPack::encode)
                .decoder(CPacketOpenOmniPack::decode)
                .consumerMainThread(CPacketOpenOmniPack::handle)
                .add();

        CHANNEL.messageBuilder(CPacketFluidInteract.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketFluidInteract::encode)
                .decoder(CPacketFluidInteract::decode)
                .consumerMainThread(CPacketFluidInteract::handle)
                .add();

        CHANNEL.messageBuilder(SPacketFluidSync.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SPacketFluidSync::encode)
                .decoder(SPacketFluidSync::decode)
                .consumerMainThread(SPacketFluidSync::handle)
                .add();

        CHANNEL.messageBuilder(SPacketJetpackThrust.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SPacketJetpackThrust::encode)
                .decoder(SPacketJetpackThrust::decode)
                .consumerMainThread(SPacketJetpackThrust::handle)
                .add();

        CHANNEL.messageBuilder(CPacketKeyState.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketKeyState::encode)
                .decoder(CPacketKeyState::decode)
                .consumerMainThread(CPacketKeyState::handle)
                .add();

        CHANNEL.messageBuilder(CPacketJetpackConfig.class, 5, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketJetpackConfig::encode)
                .decoder(CPacketJetpackConfig::decode)
                .consumerMainThread(CPacketJetpackConfig::handle)
                .add();

        CHANNEL.messageBuilder(CPacketMagnetConfig.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketMagnetConfig::encode)
                .decoder(CPacketMagnetConfig::decode)
                .consumerMainThread(CPacketMagnetConfig::handle)
                .add();

        CHANNEL.messageBuilder(CPacketVoidConfig.class, 7, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketVoidConfig::encode)
                .decoder(CPacketVoidConfig::decode)
                .consumerMainThread(CPacketVoidConfig::handle)
                .add();

        CHANNEL.messageBuilder(CPacketToolbeltSwap.class, 8, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketToolbeltSwap::encode)
                .decoder(CPacketToolbeltSwap::decode)
                .consumerMainThread(CPacketToolbeltSwap::handle)
                .add();

        CHANNEL.messageBuilder(CPacketToolbeltConfig.class, 9, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketToolbeltConfig::encode)
                .decoder(CPacketToolbeltConfig::decode)
                .consumerMainThread(CPacketToolbeltConfig::handle)
                .add();

        CHANNEL.messageBuilder(CPacketJetpackControl.class, 10, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketJetpackControl::encode)
                .decoder(CPacketJetpackControl::decode)
                .consumerMainThread(CPacketJetpackControl::handle)
                .add();

        CHANNEL.messageBuilder(CPacketFeedingConfig.class, 11, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketFeedingConfig::encode)
                .decoder(CPacketFeedingConfig::decode)
                .consumerMainThread(CPacketFeedingConfig::handle)
                .add();

        CHANNEL.messageBuilder(CPacketPackTopUp.class, 12, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketPackTopUp::encode)
                .decoder(CPacketPackTopUp::decode)
                .consumerMainThread(CPacketPackTopUp::handle)
                .add();

        CHANNEL.messageBuilder(SPacketPackTopUp.class, 13, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SPacketPackTopUp::encode)
                .decoder(SPacketPackTopUp::decode)
                .consumerMainThread(SPacketPackTopUp::handle)
                .add();

        CHANNEL.messageBuilder(CPacketStoneCutter.class, 14, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketStoneCutter::encode)
                .decoder(CPacketStoneCutter::decode)
                .consumerMainThread(CPacketStoneCutter::handle)
                .add();

        CHANNEL.messageBuilder(CPacketPackFill.class, 15, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketPackFill::encode)
                .decoder(CPacketPackFill::decode)
                .consumerMainThread(CPacketPackFill::handle)
                .add();

        CHANNEL.messageBuilder(CPacketBeltReturn.class, 16, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketBeltReturn::encode)
                .decoder(CPacketBeltReturn::decode)
                .consumerMainThread(CPacketBeltReturn::handle)
                .add();

        CHANNEL.messageBuilder(SPacketJetpackState.class, 17, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SPacketJetpackState::encode)
                .decoder(SPacketJetpackState::decode)
                .consumerMainThread(SPacketJetpackState::handle)
                .add();

        CHANNEL.messageBuilder(CPacketSortPack.class, 18, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketSortPack::encode)
                .decoder(CPacketSortPack::decode)
                .consumerMainThread(CPacketSortPack::handle)
                .add();

        CHANNEL.messageBuilder(CPacketSlotLock.class, 19, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CPacketSlotLock::encode)
                .decoder(CPacketSlotLock::decode)
                .consumerMainThread(CPacketSlotLock::handle)
                .add();

        CHANNEL.messageBuilder(SPacketSlotLocks.class, 20, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SPacketSlotLocks::encode)
                .decoder(SPacketSlotLocks::decode)
                .consumerMainThread(SPacketSlotLocks::handle)
                .add();
    }
}
