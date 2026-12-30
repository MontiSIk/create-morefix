package dev.kriate.catwalk.mixin;

import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import dev.kriate.catwalk.PlacementModes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EncasedCogCTBehaviour.class, remap = false)
public abstract class CogSideCTMixin {
    // The stock cog side joins adjacent cogs independently of the placement mode.
    // EncasedSurfaceModel handles these slotted faces, including cross-block joins.
    @Inject(method = "connectsTo", at = @At("HEAD"), cancellable = true)
    private void morefix$slot(BlockState state, BlockState other, BlockAndTintGetter world,
                              BlockPos pos, BlockPos otherPos, Direction face,
                              CallbackInfoReturnable<Boolean> result) {
        if (state.hasProperty(PlacementModes.CONNECTED) && face.getAxis() != state.getValue(BlockStateProperties.AXIS))
            result.setReturnValue(false);
    }
}
