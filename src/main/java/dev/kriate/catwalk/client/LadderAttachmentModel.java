package dev.kriate.catwalk.client;
import dev.kriate.catwalk.ladders.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.*;
import net.neoforged.neoforge.client.extensions.IBakedModelExtension;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import java.util.*;
public final class LadderAttachmentModel extends BakedModelWrapper<BakedModel> {
    private static final float SUPPORT_INSET=1f/1024;
    private static List<BakedQuad> inset(List<BakedQuad> input,BlockState state){
        var inward=state.getValue(net.minecraft.world.level.block.LadderBlock.FACING).getOpposite();var result=new ArrayList<BakedQuad>(input.size());
        for(var q:input){var vertices=q.getVertices().clone();for(int i=0;i<4;i++){vertices[i*8]=Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i*8])+inward.getStepX()*SUPPORT_INSET);vertices[i*8+2]=Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i*8+2])+inward.getStepZ()*SUPPORT_INSET);}result.add(new BakedQuad(vertices,q.getTintIndex(),q.getDirection(),q.getSprite(),q.isShade()));}return result;
    }
    private record Part(BlockState state,boolean above,boolean below,boolean railing) {}
    private static final ModelProperty<List<Part>> PARTS=new ModelProperty<>();
    public LadderAttachmentModel(BakedModel model){super(model);}
    public ModelData getModelData(BlockAndTintGetter world,BlockPos pos,BlockState state,ModelData data){
        var b=LadderAttachments.behaviour(world,pos);var parts=new ArrayList<Part>();
        if(b!=null){
            if(b.support!=null)parts.add(new Part(b.support,false,false,false));
            for(var rail:b.rails)for(var edge:Direction.Plane.HORIZONTAL)if(LadderAttachments.hasRail(rail,edge)){
                var single=rail;for(var side:Direction.Plane.HORIZONTAL)single=single.setValue(LadderAttachments.railProperty(side),side==edge);
                parts.add(new Part(single,LadderAttachments.connects(world,pos.above(),rail.getBlock(),edge),LadderAttachments.connects(world,pos.below(),rail.getBlock(),edge),true));
            }
        }
        return ((IBakedModelExtension)originalModel).getModelData(world,pos,state,data).derive().with(PARTS,parts).build();
    }
    public List<BakedQuad> getQuads(BlockState state,Direction face,RandomSource random,ModelData data,RenderType type){
        var parts=data.get(PARTS);boolean supported=parts!=null&&parts.stream().anyMatch(p->!p.railing);
        // Merge all culling buckets when a support is embedded: overlapping surfaces
        // can come from different buckets in the native and Copycat ladder models.
        if(supported&&face!=null)return List.of();
        var nativeModel=(IBakedModelExtension)originalModel;
        boolean nativeLayer=!supported||type==null||nativeModel.getRenderTypes(state,random,data).contains(type);
        var quads=new ArrayList<BakedQuad>();
        if(nativeLayer){quads.addAll(nativeModel.getQuads(state,face,random,data,type));if(supported)for(var side:Direction.values())quads.addAll(nativeModel.getQuads(state,side,random,data,type));}
        var ladderSurfaces=new ArrayList<BakedQuad>();
        if(supported){quads=new ArrayList<>(inset(quads,state));ladderSurfaces.addAll(nativeModel.getQuads(state,null,random,data,null));for(var side:Direction.values())ladderSurfaces.addAll(nativeModel.getQuads(state,side,random,data,null));ladderSurfaces=new ArrayList<>(inset(ladderSurfaces,state));}
        var rails=new ArrayList<BakedQuad>();
        if(parts!=null)for(var part:parts){var model=(IBakedModelExtension)Minecraft.getInstance().getBlockRenderer().getBlockModel(part.state);
            if(type==null||model.getRenderTypes(part.state,random,ModelData.EMPTY).contains(type)){
                var added=model.getQuads(part.state,face,random,ModelData.EMPTY,type);
                if(supported){added=new ArrayList<>(added);for(var side:Direction.values())added.addAll(model.getQuads(part.state,side,random,ModelData.EMPTY,type));}
                if(part.railing)rails.addAll(RailingMesh.posts(added,part.above,part.below));else quads.addAll(RailingMesh.clip(added,ladderSurfaces));
            }
        }
        quads.addAll(RailingMesh.join(rails));return supported?RailingMesh.join(quads):quads;
    }
    public ChunkRenderTypeSet getRenderTypes(BlockState state,RandomSource random,ModelData data){var types=((IBakedModelExtension)originalModel).getRenderTypes(state,random,data);var parts=data.get(PARTS);if(parts!=null)for(var part:parts)types=ChunkRenderTypeSet.union(types,((IBakedModelExtension)Minecraft.getInstance().getBlockRenderer().getBlockModel(part.state)).getRenderTypes(part.state,random,ModelData.EMPTY));return types;}
}
