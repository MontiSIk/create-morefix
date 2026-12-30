package dev.kriate.catwalk.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.FallingBlock;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.*;

/** Place gravity blocks after the complete support structure, at the native rate. */
@Pseudo
@Mixin(targets="fi.dy.masa.litematica.scheduler.tasks.TaskProcessChunkMultiPhase",remap=false)
public abstract class ForgematicaPasteOrderMixin {
    @Shadow protected int maxCommandsPerTick;
    @Shadow protected int sentCommandsThisTick;
    @Shadow protected abstract void sendCommand(String command);
    @Unique private final PriorityQueue<Map.Entry<Integer,String>> morefix$gravity=new PriorityQueue<>(Map.Entry.comparingByKey());
    @Unique private boolean morefix$draining;

    @Inject(method="sendCommand(Ljava/lang/String;Lnet/minecraft/client/player/LocalPlayer;)V",at=@At("HEAD"),cancellable=true)
    private void morefix$defer(String command,LocalPlayer player,CallbackInfo ci){
        if(morefix$draining||!((Object)this instanceof fi.dy.masa.litematica.scheduler.tasks.TaskPasteSchematicPerChunkCommand))return;
        var parts=command.split("\\s+");int blockIndex;
        if(parts.length>=5&&parts[0].equals("setblock"))blockIndex=4;
        else if(parts.length>=8&&parts[0].equals("fill"))blockIndex=7;
        else return;
        String block=parts[blockIndex].split("[\\[{]",2)[0];var id=ResourceLocation.tryParse(block);
        if(id==null||!(BuiltInRegistries.BLOCK.get(id) instanceof FallingBlock))return;
        try{int y=Integer.parseInt(parts[2]);if(blockIndex==7)y=Math.min(y,Integer.parseInt(parts[5]));morefix$gravity.add(new AbstractMap.SimpleImmutableEntry<>(y,command));ci.cancel();}catch(NumberFormatException ignored){}
    }

    @Inject(method="executeMultiPhase",at=@At("RETURN"),cancellable=true)
    private void morefix$finishGravity(CallbackInfoReturnable<Boolean> ci){
        if(!ci.getReturnValue()||morefix$gravity.isEmpty())return;
        morefix$draining=true;
        try{while(!morefix$gravity.isEmpty()&&sentCommandsThisTick<maxCommandsPerTick)sendCommand(morefix$gravity.remove().getValue());}
        finally{morefix$draining=false;}
        if(!morefix$gravity.isEmpty())ci.setReturnValue(false);
    }
}
