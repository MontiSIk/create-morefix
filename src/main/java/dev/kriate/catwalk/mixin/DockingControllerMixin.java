package dev.kriate.catwalk.mixin;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Avoids rebuilding a stationary controller from a moving spawn position. */
@Mixin(value=ControlledContraptionEntity.class,remap=false)
public abstract class DockingControllerMixin {
    @Shadow protected BlockPos controllerPos;
    @Inject(method="writeAdditional",at=@At("RETURN"))
    private void morefix$sendController(CompoundTag tag,HolderLookup.Provider registries,boolean spawnData,CallbackInfo ci){
        if(!spawnData||controllerPos==null)return;
        var entity=(ControlledContraptionEntity)(Object)this;var contraption=entity.getContraption();
        if(contraption==null)return;
        for(var actor:contraption.getActors()){
            var id=BuiltInRegistries.BLOCK.getKey(actor.left.state().getBlock());
            if(id.getNamespace().equals("simulated")&&id.getPath().equals("docking_connector")){
                tag.put("MoreFixControllerPos",NbtUtils.writeBlockPos(controllerPos));return;
            }
        }
    }
    @Inject(method="readAdditional",at=@At("RETURN"))
    private void morefix$readController(CompoundTag tag,boolean spawnData,CallbackInfo ci){
        if(spawnData)NbtUtils.readBlockPos(tag,"MoreFixControllerPos").ifPresent(pos->controllerPos=pos);
    }
}