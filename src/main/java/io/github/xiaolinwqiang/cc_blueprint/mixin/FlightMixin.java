package io.github.xiaolinwqiang.cc_blueprint.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.xiaolinwqiang.cc_blueprint.compat.CannonJobs;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.schematics.cannon.LaunchedItem$ForBlockState", remap = false)
abstract class FlightMixin {
    @WrapMethod(method = "place")
    private void ccbp$place(Level level, Operation<Void> original) {
        CannonJobs.place(this, level, () -> original.call(level));
    }
}
