package dev.kriate.catwalk.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.simpleRelays.encased.*;
import dev.kriate.catwalk.PlacementModes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = {EncasedCogwheelBlock.class, EncasedShaftBlock.class}, remap = false)
public abstract class EncaseKineticMixin {
    @ModifyArg(method = "handleEncasing", index = 2, at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;switchToBlockState(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private BlockState morefix$encase(BlockState placed, @Local(argsOnly = true) Player player) {
        return placed.trySetValue(PlacementModes.CONNECTED, PlacementModes.ctrl(player));
    }
}
