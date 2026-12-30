package dev.kriate.catwalk.client;

import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.extensions.IBakedModelExtension;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Map the casing sheet onto the existing shell, keeping the moving gear visible. */
public final class EncasedSurfaceModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<int[]> SIDES = new ModelProperty<>();
    private static final MaterialConnections CONNECTIONS = new MaterialConnections();

    public EncasedSurfaceModel(BakedModel original) { super(original); }

    @Override public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData input) {
        var base = ((IBakedModelExtension)originalModel).getModelData(world,pos,state,input);
        boolean railway = MaterialConnections.railwayMechanism(state.getBlock());
        int[] tiles = new int[6];
        Arrays.fill(tiles,-1);
        for (Direction face : Direction.values()) {
            if (!railway && !MaterialConnections.slotted(state,face)) continue;
            var shift = MaterialConnections.surface(state,face);
            if (shift == null) continue;
            var type = shift.getType();
            var ctx = CONNECTIONS.buildContext(world,pos,state,face,type.getContextRequirement());
            if (ctx.left || ctx.right || ctx.up || ctx.down)
                tiles[face.ordinal()] = type.getTextureIndex(ctx);
        }
        return base.derive().with(SIDES,tiles).build();
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                                               ModelData data, RenderType type) {
        var base = ((IBakedModelExtension)originalModel).getQuads(state,side,random,data,type);
        int[] tiles = data.get(SIDES);
        if (tiles == null || state == null || base.isEmpty()) return base;
        var out = new ArrayList<BakedQuad>(base.size());
        for (var q : base) {
            var face = q.getDirection();
            int tile = tiles[face.ordinal()];
            if (tile < 0 || !outer(q)) {
                out.add(q);
                continue;
            }
            var shift = MaterialConnections.surface(state,face);
            if (!MaterialConnections.slotted(state,face)) {
                // A shaft or pipe may have support and opening quads in the same model.
                var sprite = q.getSprite().contents().name();
                if (sprite.equals(com.simibubi.create.AllSpriteShifts.RAILWAY_CASING.getOriginalResourceLocation())
                    || sprite.equals(com.simibubi.create.AllSpriteShifts.RAILWAY_CASING.getTargetResourceLocation()))
                    out.add(project(q,shift,tile,null,0));
                else out.add(q);
                continue;
            }
            Axis axis = state.getValue(BlockStateProperties.AXIS);
            // Small cogs have a cutout quad in the middle four pixels. Keep only
            // the two side posts. Large cogs already have a geometric opening.
            var vertices = q.getVertices();
            int stride = vertices.length / 4;
            boolean middle = true;
            for (int i=0; i<vertices.length; i+=stride)
                middle &= Math.abs(coord(vertices,i,axis) - .5f) <= .126f;
            if (middle) {
                Axis across = Axis.values()[3-axis.ordinal()-face.getAxis().ordinal()];
                out.add(project(q,shift,tile,across,0));
                out.add(project(q,shift,tile,across,.875f));
            } else out.add(project(q,shift,tile,null,0));
        }
        return out;
    }

    private static float coord(int[] v, int i, Axis axis) {
        return Float.intBitsToFloat(v[i+axis.ordinal()]);
    }

    private static boolean outer(BakedQuad q) {
        var face = q.getDirection();
        float plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
        return Math.abs(coord(q.getVertices(),0,face.getAxis())-plane) < .001f;
    }

    private static BakedQuad project(BakedQuad q, CTSpriteShiftEntry shift, int tile, Axis across, float start) {
        int[] v = q.getVertices().clone();
        Direction face = q.getDirection();
        for (int i=0; i<v.length; i+=v.length/4) {
            if (across != null) v[i+across.ordinal()] = Float.floatToRawIntBits(start+coord(v,i,across)*.125f);
            float x=coord(v,i,Axis.X), y=coord(v,i,Axis.Y), z=coord(v,i,Axis.Z);
            float u = switch (face) {
                case NORTH -> 1-x;
                case EAST -> 1-z;
                case WEST -> z;
                default -> x;
            };
            float t = switch (face) {
                case UP -> z;
                case DOWN -> 1-z;
                default -> 1-y;
            };
            // Slight atlas inset at outer edges prevents bleeding between tiles.
            v[i+4] = Float.floatToRawIntBits(shift.getTargetU(shift.getOriginal().getU(.0005f+.999f*u),tile));
            v[i+5] = Float.floatToRawIntBits(shift.getTargetV(shift.getOriginal().getV(.0005f+.999f*t),tile));
        }
        return new BakedQuad(v,q.getTintIndex(),face,shift.getTarget(),q.isShade());
    }
}
