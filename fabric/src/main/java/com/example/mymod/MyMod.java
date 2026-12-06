package com.example.mymod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MyMod implements ModInitializer {

    public static final String MODID = "mymod";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @Override
    public void onInitialize() {
        boolean client = FabricLoader.getInstance().getEnvironmentType()
                == net.fabricmc.api.EnvType.CLIENT;

        PgpManager.initialize();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                PgpCommand.register(dispatcher, client));

        LOGGER.info("MyMod OpenPGP 已初始化（client={}）", client);
    }
}
