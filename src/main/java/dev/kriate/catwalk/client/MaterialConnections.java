package dev.kriate.catwalk.client;
import dev.kriate.catwalk.PlacementModes;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import java.util.*;

public final class MaterialConnections extends ConnectedTextureBehaviour.Base {
    // Pane surfaces sit inside the cell; their multipart quads need context even
    // when vanilla face culling marks the corresponding cell face as hidden.
    @Override public boolean buildContextForOccludedDirections(){return true;}
    @Override protected boolean reverseUVsHorizontally(BlockState state,Direction face){
        return dev.kriate.catwalk.VanillaConnections.PANES.contains(dev.kriate.catwalk.VanillaConnections.original(state.getBlock()))
            ?face.getAxisDirection()==Direction.AxisDirection.NEGATIVE:super.reverseUVsHorizontally(state,face);
    }
    private static final Map<String,CTSpriteShiftEntry> IRON=new HashMap<>();
    public static boolean applies(BlockState state){var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());return PlacementModes.supports(id.getNamespace(),id.getPath());}
    private static CTSpriteShiftEntry casing(String original,String target){return IRON.computeIfAbsent(original+"->"+target,n->CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,ResourceLocation.parse(original),ResourceLocation.parse(target)));}
    private static CTSpriteShiftEntry iron(String name){return IRON.computeIfAbsent(name,n->CTSpriteShifter.getCT(AllCTTypes.CROSS,ResourceLocation.fromNamespaceAndPath("create","block/"+n),ResourceLocation.fromNamespaceAndPath("morefix","block/"+n+"_connected")));}
    @Override public CTSpriteShiftEntry getShift(BlockState state,Direction face,TextureAtlasSprite sprite){var original=dev.kriate.catwalk.VanillaConnections.original(state.getBlock());if(dev.kriate.catwalk.VanillaConnections.IDS.containsKey(original)){
        String texture=dev.kriate.catwalk.VanillaConnections.texture(original);
        if(original.getPath().endsWith("froglight"))texture+=state.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)==face.getAxis()?"_top":"_side";
        if(sprite!=null&&!sprite.contents().name().equals(ResourceLocation.parse(texture)))return null;
        String source=texture;return IRON.computeIfAbsent(source,n->CTSpriteShifter.getCT(AllCTTypes.CROSS,ResourceLocation.parse(source),ResourceLocation.fromNamespaceAndPath("morefix","block/vanilla_"+source.substring(source.indexOf(':')+1).replace('/','_')+"_connected")));
    }return switch(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()){
        case "andesite_casing"->AllSpriteShifts.ANDESITE_CASING;
        case "copper_casing"->AllSpriteShifts.COPPER_CASING;
        case "brass_casing"->AllSpriteShifts.BRASS_CASING;
        case "railway_casing" -> railwayShift(face);
        case "shadow_steel_casing","refined_radiance_casing"->casing("create:block/"+BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(),"create:block/"+BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()+"_connected");
        case "zinc_casing"->casing("createcasing:block/casing/zinc","createcasing:block/casing/zinc_connected");
        case "creative_casing"->casing("create:block/creative_casing","createcasing:block/creative_casing_connected");
        case "industrial_iron_block","weathered_iron_block"->iron(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()+(face.getAxis()==Direction.Axis.Y?"_top":""));
        case "andesite_alloy_block"->iron("andesite_block");
        case "zinc_block","brass_block"->iron(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
        default->null;
    };}
    public static void prepare(){for(String name:List.of("industrial_iron_block","weathered_iron_block")){iron(name);iron(name+"_top");}for(String name:List.of("andesite_block","zinc_block","brass_block"))iron(name);for(var block:PlacementModes.blocks())for(Direction face:Direction.values())new MaterialConnections().getShift(block.defaultBlockState(),face,null);}
    private static boolean enabled(BlockAndTintGetter reader,BlockPos pos,BlockState fallback){
        return dev.kriate.catwalk.OptionalMods.copycats()?CopycatContext.enabled(reader,pos,fallback):fallback.getOptionalValue(PlacementModes.CONNECTED).orElse(false);
    }
    @Override public boolean connectsTo(BlockState state,BlockState other,BlockAndTintGetter reader,BlockPos pos,BlockPos otherPos,Direction face){
        var id=dev.kriate.catwalk.VanillaConnections.original(state.getBlock());
        if(dev.kriate.catwalk.VanillaConnections.PANES.contains(id))return enabled(reader,pos,state)&&enabled(reader,otherPos,other)&&id.equals(dev.kriate.catwalk.VanillaConnections.original(other.getBlock()));
        if (!enabled(reader,pos,state) || !enabled(reader,otherPos,other)) return false;
        if (state.getBlock() == other.getBlock() && !(state.getBlock() instanceof EncasedBlock))
            return super.connectsTo(state,other,reader,pos,otherPos,face);
        return sameCasing(state,other,face) && !isBeingBlocked(state,reader,pos,otherPos,face);
    }

    public static boolean connectsFromMechanism(BlockState state, BlockState other, Direction face,
                                                 BlockAndTintGetter world, BlockPos pos, BlockPos otherPos) {
        return enabled(world,pos,state) && enabled(world,otherPos,other) && sameCasing(state,other,face);
    }

    public static boolean railwayMechanism(net.minecraft.world.level.block.Block block) {
        return block instanceof EncasedBlock encased && encased.getCasing() == AllBlocks.RAILWAY_CASING.get();
    }

    private static CTSpriteShiftEntry railwayShift(Direction face) {
        return face.getAxis() == Direction.Axis.Y
            ? AllSpriteShifts.RAILWAY_CASING : AllSpriteShifts.RAILWAY_CASING_SIDE;
    }

    static boolean slotted(BlockState state, Direction face) {
        return state.getBlock() instanceof EncasedCogwheelBlock
            && state.getValue(BlockStateProperties.AXIS) != face.getAxis();
    }

    // Create Encased uses the railway cap sprite on every face. Resolve the
    // exposed surface by world direction for both matching and drawing.
    static CTSpriteShiftEntry surface(BlockState state, Direction face) {
        var entry = CreateClient.CASING_CONNECTIVITY.get(state);
        if (entry == null) return null;
        if (AllBlocks.RAILWAY_CASING.has(state)) return railwayShift(face);
        if (!slotted(state,face) && !entry.isSideValid(state,face)) return null;
        return railwayMechanism(state.getBlock()) ? railwayShift(face) : entry.getCasing();
    }

    private static boolean sameCasing(BlockState a, BlockState b, Direction face) {
        var first = surface(a,face);
        if (first == null) return false;
        var second = surface(b,face);
        return second != null && (first == second ||
            first.getOriginalResourceLocation().equals(second.getOriginalResourceLocation()));
    }
}
