package dev.kriate.catwalk;
import com.github.talrey.createdeco.blocks.*;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
public final class CatwalkRailEntity extends SmartBlockEntity implements TransformableBlockEntity {
 public static com.tterrag.registrate.util.entry.BlockEntityEntry<CatwalkRailEntity> TYPE;
 private final EnumMap<Direction,Block> materials=new EnumMap<>(Direction.class);
 public CatwalkRailEntity(BlockEntityType<?> type,BlockPos p,BlockState s){super(type,p,s);}
 public static void register(net.neoforged.bus.api.IEventBus bus){bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST,(net.neoforged.neoforge.registries.RegisterEvent e)->{if(e.getRegistryKey()!=Registries.BLOCK_ENTITY_TYPE)return;var b=MoreFixRegistrate.REGISTER.blockEntity("catwalk_railings",CatwalkRailEntity::new);for(var block:BuiltInRegistries.BLOCK)if(block instanceof CatwalkBlock)b.validBlock(()->block);TYPE=b.register();});}
 public void addBehaviours(List<BlockEntityBehaviour> behaviours){}
 public Block material(Direction edge){return materials.getOrDefault(edge,EmbeddedRailings.railing(getBlockState()));}
 public void material(Direction edge,Block block){if(block==null)materials.remove(edge);else materials.put(edge,block);notifyUpdate();}
 private void writeMaterials(CompoundTag tag){var saved=new CompoundTag();for(var entry:materials.entrySet())saved.putString(entry.getKey().getName(),BuiltInRegistries.BLOCK.getKey(entry.getValue()).toString());tag.put("MoreFixRailMaterials",saved);}
 public void write(CompoundTag tag,HolderLookup.Provider lookup,boolean client){super.write(tag,lookup,client);writeMaterials(tag);}
 public void writeSafe(CompoundTag tag,HolderLookup.Provider lookup){super.writeSafe(tag,lookup);writeMaterials(tag);}
 public void read(CompoundTag tag,HolderLookup.Provider lookup,boolean client){super.read(tag,lookup,client);materials.clear();var saved=tag.getCompound("MoreFixRailMaterials");for(var edge:EmbeddedRailings.EDGES){var id=ResourceLocation.tryParse(saved.getString(edge.getName()));if(id!=null&&BuiltInRegistries.BLOCK.get(id) instanceof CatwalkRailingBlock)materials.put(edge,BuiltInRegistries.BLOCK.get(id));}if(client&&level!=null){((net.neoforged.neoforge.common.extensions.IBlockEntityExtension)(Object)this).requestModelDataUpdate();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}}
 public void transform(BlockEntity entity,com.simibubi.create.content.contraptions.StructureTransform transform){var old=getBlockState();var next=transform.apply(old);var copy=new EnumMap<Direction,Block>(materials);materials.clear();for(var entry:copy.entrySet()){var state=old;for(var edge:EmbeddedRailings.EDGES)state=state.setValue(EmbeddedRailings.property(edge),edge==entry.getKey());var moved=transform.apply(state);for(var edge:EmbeddedRailings.EDGES)if(moved.getValue(EmbeddedRailings.property(edge)))materials.put(edge,entry.getValue());}notifyUpdate();}
}
