package dev.kriate.catwalk.mixin;

import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import dev.kriate.catwalk.PlacementModes;
import dev.kriate.catwalk.client.MaterialConnections;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EncasedCTBehaviour.class, remap = false)
public abstract class EncasedCTMixin extends ConnectedTextureBehaviour.Base {
    @Inject(method = "connectsTo", at = @At("HEAD"), cancellable = true)
    private void morefix$controlledCasing(BlockState state, BlockState other, BlockAndTintGetter world,
                                     BlockPos pos, BlockPos otherPos, Direction face,
                                     CallbackInfoReturnable<Boolean> result) {
        if (!state.hasProperty(PlacementModes.CONNECTED)) return;
        result.setReturnValue(MaterialConnections.connectsFromMechanism(state,other,face,world,pos,otherPos)
            && !isBeingBlocked(state,world,pos,otherPos,face));
    }
}
