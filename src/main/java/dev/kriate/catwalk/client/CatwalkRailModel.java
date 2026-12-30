package dev.kriate.catwalk.client;
import dev.kriate.catwalk.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.*;
import net.neoforged.neoforge.client.extensions.IBakedModelExtension;
import java.util.*;
public final class CatwalkRailModel extends BakedModelWrapper<BakedModel> {
 private static final ModelProperty<Map<Direction,Block>> MATERIALS=new ModelProperty<>();
 public CatwalkRailModel(BakedModel original){super(original);}
 public ModelData getModelData(BlockAndTintGetter world,BlockPos pos,BlockState state,ModelData data){var materials=new EnumMap<Direction,Block>(Direction.class);if(world.getBlockEntity(pos) instanceof CatwalkRailEntity e)for(var edge:EmbeddedRailings.EDGES)if(state.getValue(EmbeddedRailings.property(edge)))materials.put(edge,e.material(edge));return ((IBakedModelExtension)originalModel).getModelData(world,pos,state,data).derive().with(MATERIALS,materials).build();}
 public static ResourceLocation modelId(Block rail,Direction mount,Direction edge){String material=BuiltInRegistries.BLOCK.getKey(rail).getPath().replace("_catwalk_railing","");return ResourceLocation.fromNamespaceAndPath("morefix","block/"+material+"_"+mount.getName()+"_"+edge.getName());}
 public List<BakedQuad> getQuads(BlockState state,Direction face,RandomSource random,ModelData data,RenderType type){var materials=data.get(MATERIALS);if(state==null||materials==null||materials.isEmpty())return ((IBakedModelExtension)originalModel).getQuads(state,face,random,data,type);var base=state;for(var edge:EmbeddedRailings.EDGES)base=base.setValue(EmbeddedRailings.property(edge),false);var baked=Minecraft.getInstance().getBlockRenderer().getBlockModel(base);if(baked instanceof CatwalkRailModel wrapper)baked=wrapper.originalModel;var nativeModel=(IBakedModelExtension)baked;var output=new ArrayList<BakedQuad>();if(type==null||nativeModel.getRenderTypes(base,random,data).contains(type))output.addAll(nativeModel.getQuads(base,face,random,data,type));for(var entry:materials.entrySet()){var rail=(IBakedModelExtension)Minecraft.getInstance().getModelManager().getModel(new ModelResourceLocation(modelId(entry.getValue(),state.getValue(BlockStateProperties.FACING),entry.getKey()),"standalone"));if(type==null||rail.getRenderTypes(state,random,ModelData.EMPTY).contains(type))output.addAll(rail.getQuads(state,face,random,ModelData.EMPTY,type));}return output;}
}
