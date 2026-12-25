package io.github.xiaolinwqiang.cc_blueprint.mixin;

import io.github.xiaolinwqiang.cc_blueprint.compat.CannonJobs;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.schematics.SchematicItem", remap = false)
abstract class TemplateMixin {
    @ModifyArg(method = "loadSchematic", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;load(Lnet/minecraft/core/HolderGetter;Lnet/minecraft/nbt/CompoundTag;)V"))
    private static CompoundTag ccbp$verify(CompoundTag tag) {
        return CannonJobs.beforeTemplateLoad(tag);
    }
}
