package com.grittycraft;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(GrittyCraft.MODID)
public class GrittyCraft {
    public static final String MODID = "grittycraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GrittyCraft(FMLJavaModLoadingContext context) {
        LOGGER.info("GrittyCraft initialized");
    }
}
