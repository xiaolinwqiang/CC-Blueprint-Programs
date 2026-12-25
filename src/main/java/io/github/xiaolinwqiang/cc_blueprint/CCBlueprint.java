package io.github.xiaolinwqiang.cc_blueprint;

import io.github.xiaolinwqiang.cc_blueprint.compat.CannonJobs;
import io.github.xiaolinwqiang.cc_blueprint.compat.PhotomancyBridge;
import io.github.xiaolinwqiang.cc_blueprint.game.BlueprintCommands;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(CCBlueprint.ID)
public final class CCBlueprint {
    public static final String ID = "cc_blueprint";

    public CCBlueprint(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(BlueprintCommands::register);
        modBus.addListener(this::setup);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (ModList.get().isLoaded("sable_schematic_api")) PhotomancyBridge.register();
            if (ModList.get().isLoaded("create")) {
                NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post ignored) -> CannonJobs.sweep());
                NeoForge.EVENT_BUS.addListener((ServerStoppedEvent ignored) -> CannonJobs.clear());
            }
        });
    }
}
