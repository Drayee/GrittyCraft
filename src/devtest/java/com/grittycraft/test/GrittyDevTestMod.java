package com.grittycraft.test;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(GrittyDevTestMod.MODID)
public class GrittyDevTestMod {
    public static final String MODID = "grittycraft_devtest";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GrittyDevTestMod(IEventBus modEventBus) {
        LOGGER.info("GrittyCraft DevTest harness initialized (round={}, standalone={}, seed={})",
                System.getProperty("grittycraft.playtestRound", "dev"),
                System.getProperty("grittycraft.playtestStandalone", "false"),
                System.getProperty("grittycraft.playtestSeed", "1001"));
        modEventBus.addListener(FullProgressionGameTests::onRegisterGameTests);

        if (FMLEnvironment.dist.isClient() && Boolean.getBoolean("grittycraft.devBridge")) {
            GrittyPlaytestBridge.start();
        }
    }
}
