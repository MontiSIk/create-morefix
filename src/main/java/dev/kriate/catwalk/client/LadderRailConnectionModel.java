package dev.kriate.catwalk.client;

import dev.kriate.catwalk.ladders.LadderAttachments;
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
import java.util.*;

/** Lets the native railing below a ladder join its matching embedded railing. */
public final class LadderRailConnectionModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Integer> ABOVE=new ModelProperty<>(),BELOW=new ModelProperty<>();
    public LadderRailConnectionModel(BakedModel original){super(original);}
    public ModelData getModelData(BlockAndTintGetter world,BlockPos pos,BlockState state,ModelData data){
        int above=0,below=0;
        for(var edge:Direction.Plane.HORIZONTAL)if(LadderAttachments.hasRail(state,edge)){
            if(LadderAttachments.connects(world,pos.above(),state.getBlock(),edge))above|=1<<edge.get2DDataValue();
            if(LadderAttachments.connects(world,pos.below(),state.getBlock(),edge))below|=1<<edge.get2DDataValue();
        }
        return ((IBakedModelExtension)originalModel).getModelData(world,pos,state,data).derive().with(ABOVE,above).with(BELOW,below).build();
    }
    public List<BakedQuad> getQuads(BlockState state,Direction face,RandomSource random,ModelData data,RenderType type){
        if(state==null)return ((IBakedModelExtension)originalModel).getQuads(state,face,random,data,type);
        int above=data.get(ABOVE)==null?0:data.get(ABOVE),below=data.get(BELOW)==null?0:data.get(BELOW);var output=new ArrayList<BakedQuad>();
        for(var edge:Direction.Plane.HORIZONTAL)if(LadderAttachments.hasRail(state,edge)){
            var single=state;for(var side:Direction.Plane.HORIZONTAL)single=single.setValue(LadderAttachments.railProperty(side),side==edge);
            var raw=((IBakedModelExtension)originalModel).getQuads(single,face,random,data,type);
            output.addAll(RailingMesh.posts(raw,(above&(1<<edge.get2DDataValue()))!=0,(below&(1<<edge.get2DDataValue()))!=0));
        }
        return RailingMesh.join(output);
    }
}
