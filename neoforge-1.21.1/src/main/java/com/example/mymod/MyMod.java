package com.example.mymod;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.DistExecutor;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(MyMod.MODID)
public class MyMod {

    public static final String MODID = "mymod";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public MyMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, PgpConfig.SPEC, "mymod-common.toml");

        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        NeoForge.EVENT_BUS.register(this);
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> ClientHandlers::registerClientEvents);
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(PgpManager::initialize);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        PgpCommand.register(event.getDispatcher(), false);
    }

    public static final class ClientHandlers {
        private ClientHandlers() {
        }

        public static void registerClientEvents() {
            NeoForge.EVENT_BUS.addListener(ClientHandlers::onRegisterClientCommands);
        }

        public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
            PgpCommand.register(event.getDispatcher(), true);
        }
    }
}
