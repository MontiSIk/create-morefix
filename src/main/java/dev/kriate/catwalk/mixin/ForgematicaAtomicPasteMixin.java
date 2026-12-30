package dev.kriate.catwalk.mixin;

import dev.kriate.catwalk.SchematicPasteData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.Consumer;

@Pseudo
@Mixin(targets="fi.dy.masa.litematica.scheduler.tasks.TaskPasteSchematicPerChunkCommand",remap=false)
public abstract class ForgematicaAtomicPasteMixin {
    @Shadow @Final protected boolean useWorldEdit;
    @Shadow protected abstract void queueSetBlockCommand(int x,int y,int z,BlockState state,Consumer<String> output);
    @Inject(method={"placeBlockViaClone","setDataViaDataModify"},at=@At("HEAD"),cancellable=true)
    private void morefix$directNbt(BlockPos pos,BlockState state,BlockEntity entity,Level schematic,ClientLevel client,Consumer<String> output,CallbackInfo ci){
        if(useWorldEdit||entity==null)return;
        var data=SchematicPasteData.prepare(entity,schematic.registryAccess(),fi.dy.masa.litematica.config.Configs.Generic.PASTE_IGNORE_INVENTORY.getBooleanValue());
        if(entity instanceof com.simibubi.create.content.kinetics.belt.BeltBlockEntity){
            var cursor=entity.getBlockPos();
            for(int i=0;i<1000;i++){
                var segment=schematic.getBlockState(cursor);
                if(!segment.is(com.simibubi.create.AllBlocks.BELT.get()))break;
                var next=com.simibubi.create.content.kinetics.belt.BeltBlock.nextSegmentPosition(segment,cursor,false);
                if(next==null){
                    var controller=pos.offset(cursor.subtract(entity.getBlockPos()));
                    data.put("Controller",net.minecraft.nbt.NbtUtils.writeBlockPos(controller));
                    data.putBoolean("IsController",pos.equals(controller));
                    String serialized=net.minecraft.commands.arguments.blocks.BlockStateParser.serialize(state);
                    String atomic="setblock "+pos.getX()+" "+pos.getY()+" "+pos.getZ()+" "+serialized+data;
                    if(atomic.length()+16<=32767){
                        queueSetBlockCommand(pos.getX(),pos.getY(),pos.getZ(),state,command->{int end=command.indexOf(serialized)+serialized.length();output.accept(command.substring(0,end)+data+command.substring(end));});
                        ci.cancel();return;
                    }
                    break;
                }
                cursor=next;
            }
        }
        String command="data merge block "+pos.getX()+" "+pos.getY()+" "+pos.getZ()+" "+data;
        // Vanilla command packets permit 32767 characters. Keep the native path
        // for exceptionally large inventories rather than truncating their NBT.
        if(command.length()>32767)return;
        queueSetBlockCommand(pos.getX(),pos.getY(),pos.getZ(),state,output);
        output.accept(command);
        ci.cancel();
    }
}
