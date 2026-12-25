package io.github.xiaolinwqiang.cc_blueprint.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.xiaolinwqiang.cc_blueprint.compat.CannonJobs;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Predicate;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity", remap = false)
abstract class CannonMixin {
    @WrapMethod(method = "initializePrinter")
    private void ccbp$load(ItemStack stack, Operation<Void> original) {
        CannonJobs.loading(this, stack, () -> original.call(stack));
    }

    @ModifyArg(method = "grabItemsFromAttachedInventories", index = 1, require = 2,
        at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/item/ItemHelper;extract(Lnet/neoforged/neoforge/items/IItemHandler;Ljava/util/function/Predicate;Lcom/simibubi/create/foundation/item/ItemHelper$ExtractionCountMode;IZ)Lnet/minecraft/world/item/ItemStack;"))
    private Predicate<ItemStack> ccbp$unusedOnly(Predicate<ItemStack> predicate) {
        return CannonJobs.filter(this, predicate);
    }

    @Inject(method = "launchBlock", at = @At("RETURN"))
    private void ccbp$launched(CallbackInfo ci) { CannonJobs.launched(this); }

    @Inject(method = "finishedPrinting", at = @At("HEAD"))
    private void ccbp$finished(CallbackInfo ci) { CannonJobs.finished(this); }

    @Inject(method = "tick", at = @At("TAIL"))
    private void ccbp$tick(CallbackInfo ci) { CannonJobs.afterTick(this); }
}
