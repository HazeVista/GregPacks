package com.astrogreg.gregpacks;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.data.chemical.material.event.MaterialEvent;
import com.gregtechceu.gtceu.api.data.chemical.material.event.MaterialRegistryEvent;
import com.gregtechceu.gtceu.api.data.chemical.material.event.PostMaterialEvent;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.api.sound.SoundEntry;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import com.astrogreg.gregpacks.client.OmniPackChestplate;
import com.astrogreg.gregpacks.client.config.ConfigScreenHook;
import com.astrogreg.gregpacks.client.config.GregPacksClientConfig;
import com.astrogreg.gregpacks.common.data.block.GregPacksBlocks;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackKeybind;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackScreen;
import com.astrogreg.gregpacks.common.data.item.GregPacksItems;
import com.astrogreg.gregpacks.common.data.item.GregPacksUpgrades;
import com.astrogreg.gregpacks.common.data.recipe.CopyNbtModifier;
import com.astrogreg.gregpacks.common.data.recipe.GregPacksRecipeConditions;
import com.astrogreg.gregpacks.common.registry.*;
import com.astrogreg.gregpacks.datagen.GregPacksDataGenerators;
import com.astrogreg.gregpacks.datagen.GregPacksDatagen;
import com.astrogreg.gregpacks.integration.curios.CuriosCompat;
import com.astrogreg.gregpacks.integration.curios.OmniPackCurioRenderer;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(GregPacks.MOD_ID)
@SuppressWarnings("removal")
public class GregPacks {

    public static final String MOD_ID = "gregpacks";
    public static final Logger LOGGER = LogManager.getLogger();
    public static final GTRegistrate REGISTRATE = GTRegistrate.create(MOD_ID);

    public GregPacks() {
        GregPacksConfig.init();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, GregPacksClientConfig.SPEC);
        GregPacksDatagen.init();
        GregPacksUpgrades.init();

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::loadComplete);

        modEventBus.addListener(this::addMaterialRegistries);
        modEventBus.addListener(this::addMaterials);
        modEventBus.addListener(this::modifyMaterials);

        modEventBus.addGenericListener(GTRecipeType.class, this::registerRecipeTypes);
        modEventBus.addGenericListener(MachineDefinition.class, this::registerMachines);
        modEventBus.addGenericListener(RecipeConditionType.class, this::registerConditions);
        modEventBus.addGenericListener(SoundEntry.class, this::registerSounds);

        GregPacksItems.init();
        GregPacksBlocks.init();
        GregPacksMenus.MENUS.register(modEventBus);
        GregPacksBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        GregPacksCreativeTabs.TABS.register(modEventBus);
        modEventBus.register(GregPacksDataGenerators.class);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(OmniPackKeybind::register);
            MinecraftForge.EVENT_BUS.register(OmniPackKeybind.class);
            ConfigScreenHook.register();
            modEventBus.addListener(
                    (net.minecraftforge.client.event.EntityRenderersEvent.AddLayers e) -> OmniPackChestplate
                            .onAddLayers(e));
        }

        MinecraftForge.EVENT_BUS.register(this);
        GregPacksBlockEntities.init();
        REGISTRATE.registerRegistrate();
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            GregPacksNetwork.init();
        });
        if (ModList.get().isLoaded("curios")) CuriosCompat.registerCurios();
    }

    private void loadComplete(final FMLLoadCompleteEvent event) {
        event.enqueueWork(CopyNbtModifier::install);
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(GregPacksMenus.OMNIPACK_MENU.get(), OmniPackScreen::new));
        if (ModList.get().isLoaded("curios")) OmniPackCurioRenderer.register();
    }

    public static void init() {
        GregPacksConfig.init();
        GregPacksDatagen.init();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    private void addMaterialRegistries(MaterialRegistryEvent event) {
        GTCEuAPI.materialManager.createRegistry(MOD_ID);
    }

    private void addMaterials(MaterialEvent event) {}

    private void modifyMaterials(PostMaterialEvent event) {}

    private void registerRecipeTypes(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeType> event) {}

    private void registerMachines(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {}

    private void registerConditions(GTCEuAPI.RegisterEvent<String, RecipeConditionType<?>> event) {
        GregPacksRecipeConditions.register(event);
    }

    public void registerSounds(GTCEuAPI.RegisterEvent<ResourceLocation, SoundEntry> event) {}
}
