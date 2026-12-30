package dev.kriate.catwalk;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Whole compound updates keep material and consumed-item pairs consistent. */
public final class SchematicPasteData {
    public static CompoundTag prepare(BlockEntity entity,HolderLookup.Provider registries,boolean ignoreInventories){
        var data=entity.saveWithoutMetadata(registries);
        for(String key:java.util.List.of("id","x","y","z"))data.remove(key);
        if(ignoreInventories){
            if(data.contains("Items"))data.put("Items",new ListTag());
            if(data.contains("Inventory",Tag.TAG_LIST))data.put("Inventory",new ListTag());
            data.remove("LootTable");data.remove("LootTableSeed");
        }
        if(OptionalMods.deco()){
            if(com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour.get(entity,dev.kriate.catwalk.pipes.PipeSupportBehaviour.TYPE)!=null&&!data.contains("MoreFixPipeSupport"))data.put("MoreFixPipeSupport",new CompoundTag());
            if(com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour.get(entity,dev.kriate.catwalk.ladders.LadderAttachmentBehaviour.TYPE)!=null){
                if(!data.contains("MoreFixLadderSupport"))data.put("MoreFixLadderSupport",new CompoundTag());
                if(!data.contains("MoreFixLadderRails"))data.put("MoreFixLadderRails",new ListTag());
            }
        }
        return data;
    }
}
