package dev.kriate.catwalk.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import dev.kriate.catwalk.PlacementModes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = {EncasedPipeBlock.class}, remap = false)
public abstract class EncasePipeMixin {
    @ModifyArg(method = "handleEncasing", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private BlockState morefix$encase(BlockState placed, @Local(argsOnly = true) Player player) {
        return placed.trySetValue(PlacementModes.CONNECTED, PlacementModes.ctrl(player));
    }
}
