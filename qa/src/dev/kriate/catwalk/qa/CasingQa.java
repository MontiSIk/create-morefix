package dev.kriate.catwalk.qa;

import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import dev.kriate.catwalk.PlacementModes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.IBakedModelExtension;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;
import java.nio.file.*;
import java.util.*;

@Mod("casing_qa")
public class CasingQa {
    private final List<String> report = new ArrayList<>();
    private boolean done;
    private int checks, failures;

    public CasingQa() {
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::placed);
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (done || mc.getOverlay() != null || mc.screen == null) return;
        done = true;
        try {
            run();
            if (failures == 0) {
                mc.createWorldOpenFlows().createFreshLevel("casing-test",
                    new LevelSettings("Casing QA",GameType.CREATIVE,false,net.minecraft.world.Difficulty.PEACEFUL,
                        true,new GameRules(),WorldDataConfiguration.DEFAULT),
                    new net.minecraft.world.level.levelgen.WorldOptions(42L,false,false),
                    access -> access.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                        .getHolderOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT)
                        .value().createWorldDimensions(),new net.minecraft.client.gui.screens.TitleScreen());
                return;
            }
            report.add("FAIL " + checks + " checks, " + failures + " failures");
        } catch (Throwable t) {
            report.add("ERROR " + t);
            t.printStackTrace();
        }
        try { Files.write(Path.of("results.txt"), report); }
        catch (Exception e) { e.printStackTrace(); }
        mc.stop();
    }

    private boolean checkedPlacement;
    private void placed(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (checkedPlacement || event.getServer().getPlayerList().getPlayers().isEmpty()) return;
        var player=event.getServer().getPlayerList().getPlayers().getFirst();
        if (player.tickCount < 15) return;
        checkedPlacement=true;
        var world=event.getServer().overworld();
        try {
            int n=0;
            for (String id : List.of("shaft","cogwheel","large_cogwheel","fluid_pipe")) {
                for (String metal : List.of("andesite","copper")) {
                    boolean addon = id.equals("fluid_pipe") != metal.equals("copper");
                    if (addon && !net.neoforged.fml.ModList.get().isLoaded("createcasing")) continue;
                    for (boolean ctrl : new boolean[]{false,true}) {
                        var pos=new BlockPos((n%4)*4,-58,(n/4)*4);
                        n++;
                        var bare=state("create:"+id);
                        world.setBlockAndUpdate(pos,bare);
                        var cover=new net.minecraft.world.item.ItemStack(state("create:"+metal+"_casing").getBlock());
                        PlacementModes.CONTROL.put(player.getUUID(),ctrl);
                        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,cover);
                        var hit=new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),Direction.NORTH,pos,false);
                        var result=((com.simibubi.create.content.decoration.encasing.EncasableBlock)bare.getBlock())
                            .tryEncase(bare,world,pos,cover,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
                        var placed=world.getBlockState(pos);
                        checks++;
                        if (!placed.hasProperty(PlacementModes.CONNECTED) || placed.getValue(PlacementModes.CONNECTED)!=ctrl) {
                            failures++;
                            report.add("FAIL "+id+" "+metal+" ctrl="+ctrl+" "+result+" "+placed);
                        }
                    }
                }
            }
            report.add("Encasing in test world: "+n+" placements");
            report.add((failures == 0 ? "PASS " : "FAIL ") + checks + " checks, " + failures + " failures");
        } catch (Throwable t) {
            report.add("ERROR "+t);
            t.printStackTrace();
        } finally {
            PlacementModes.CONTROL.remove(player.getUUID());
            try { Files.write(Path.of("results.txt"), report); }
            catch (Exception e) { e.printStackTrace(); }
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().stop());
        }
    }

    private record Pair(BlockState center, BlockState neighbor, Direction offset) implements BlockAndTintGetter {
        public BlockState getBlockState(BlockPos p) {
            if (p.equals(BlockPos.ZERO)) return center;
            return p.equals(BlockPos.ZERO.relative(offset)) ? neighbor : Blocks.AIR.defaultBlockState();
        }
        public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
        public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        public int getHeight() { return 384; }
        public int getMinBuildHeight() { return -64; }
        public float getShade(Direction dir, boolean shade) { return 1; }
        public LevelLightEngine getLightEngine() { return null; }
        public int getBlockTint(BlockPos p, ColorResolver resolver) { return 0xffffff; }
    }

    // Sample the baked geometry, including the model wrappers used by installed addons.
    private static List<Integer> uv(BlockState center, BlockState neighbor, Direction face, Direction offset) {
        var model = (IBakedModelExtension) Minecraft.getInstance().getBlockRenderer().getBlockModel(center);
        var data = model.getModelData(new Pair(center,neighbor,offset), BlockPos.ZERO, center, ModelData.EMPTY);
        List<Integer> values = new ArrayList<>();
        for (Direction side : new Direction[]{face,null}) {
            for (var q : model.getQuads(center,side,RandomSource.create(42),data,null)) {
                if (q.getDirection() != face) continue;
                int[] v = q.getVertices();
                for (int i=0; i<v.length; i+=v.length/4) {
                    values.add(v[i+4]);
                    values.add(v[i+5]);
                }
            }
        }
        return values;
    }

    private void check(BlockState a, BlockState b, Direction face, boolean expected) {
        Direction offset = face.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        for (int i=0; i<2; i++) {
            var alone = uv(a,Blocks.AIR.defaultBlockState(),face,offset);
            boolean changed = !alone.equals(uv(a,b,face,offset));
            checks++;
            if (changed != expected || alone.isEmpty() && expected) {
                failures++;
                if (failures <= 30) report.add("FAIL " + a + " next to " + b + " face=" + face
                    + " expected=" + expected + " changed=" + changed + " samples=" + alone.size());
            }
            var swap=a; a=b; b=swap; offset=offset.getOpposite();
        }
    }

    private static BlockState state(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow().defaultBlockState();
    }

    // A changed UV alone is insufficient: the mechanism could still use the
    // riveted lid instead of the side sheet. Compare against a plain-to-plain join.
    private static Set<String> tiles(BlockState center, BlockState neighbor, Direction face, Direction offset) {
        var model = (IBakedModelExtension) Minecraft.getInstance().getBlockRenderer().getBlockModel(center);
        var data = model.getModelData(new Pair(center,neighbor,offset), BlockPos.ZERO, center, ModelData.EMPTY);
        Set<String> result = new HashSet<>();
        float plane = face.getAxisDirection()==Direction.AxisDirection.POSITIVE ? 1f : 0f;
        for (Direction side : new Direction[]{face,null}) {
            for (var q : model.getQuads(center,side,RandomSource.create(42),data,null)) {
                if (q.getDirection()!=face) continue;
                var v=q.getVertices();
                if (Math.abs(Float.intBitsToFloat(v[face.getAxis().ordinal()])-plane)>.001f) continue;
                // CTModel changes atlas coordinates but keeps the original sprite on the quad.
                // Decode the actual UVs against the expected connected sheet.
                var sprite = (face.getAxis()==Direction.Axis.Y
                    ? com.simibubi.create.AllSpriteShifts.RAILWAY_CASING
                    : com.simibubi.create.AllSpriteShifts.RAILWAY_CASING_SIDE).getTarget();
                float u=0, t=0;
                for(int i=0; i<v.length; i+=v.length/4) {
                    u+=Float.intBitsToFloat(v[i+4]);
                    t+=Float.intBitsToFloat(v[i+5]);
                }
                int x=(int)(8*(u/4-sprite.getU0())/(sprite.getU1()-sprite.getU0()));
                int y=(int)(8*(t/4-sprite.getV0())/(sprite.getV1()-sprite.getV0()));
                if (u/4 < sprite.getU0() || u/4 >= sprite.getU1() || t/4 < sprite.getV0() || t/4 >= sprite.getV1())
                    result.add("outside "+sprite.contents().name()+" on "+q.getSprite().contents().name());
                else result.add(sprite.contents().name()+"@"+x+","+y);
            }
        }
        return result;
    }

    private void checkRailway(BlockState plain,String prefix) {
        var pipe=state(prefix+"fluid_pipe").setValue(PlacementModes.CONNECTED,true);
        for (var face : Direction.values()) {
            check(plain,pipe,face,true);
            check(plain,pipe.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(face),true),face,false);
            check(plain,pipe.setValue(PlacementModes.CONNECTED,false),face,false);
            for (var offset : Direction.values()) {
                if (face.getAxis()==offset.getAxis()) continue;
                var ref=tiles(plain,plain,face,offset);
                var sheet=face.getAxis()==Direction.Axis.Y ? "create:block/railway_casing_connected@" :
                    "create:block/railway_casing_side_connected@";
                if (ref.size()!=1 || !ref.iterator().next().startsWith(sheet))
                    throw new AssertionError("Unexpected plain railway "+face+" "+ref);
                List<BlockState> parts=new ArrayList<>();
                parts.add(pipe);
                for (var axis : Direction.Axis.values()) {
                    if (axis!=face.getAxis()) parts.add(state(prefix+"shaft").setValue(BlockStateProperties.AXIS,axis));
                    for (String id : List.of("cogwheel","large_cogwheel"))
                        parts.add(state(prefix+id).setValue(BlockStateProperties.AXIS,axis));
                }
                for (var part : parts) {
                    var on=part.setValue(PlacementModes.CONNECTED,true);
                    var fromPart=tiles(on,plain,face,offset);
                    var fromPlain=tiles(plain,on,face,offset);
                    checks+=2;
                    if (!ref.equals(fromPart) || !ref.equals(fromPlain)) {
                        failures++;
                        if (failures<=12) report.add("FAIL railway "+on+" face="+face+" offset="+offset
                            +" expected="+ref+" got="+fromPart+"/"+fromPlain);
                    }
                }
            }
        }
    }

    private void run() {
        var copper = state("create:copper_casing").setValue(PlacementModes.CONNECTED,true);
        var barePipe = state("create:encased_fluid_pipe");
        var pipe = barePipe.setValue(PlacementModes.CONNECTED,true);
        var brass = state("create:brass_casing").setValue(PlacementModes.CONNECTED,true);
        for (Direction face : Direction.values()) {
            check(copper,pipe,face,true);
            check(copper.setValue(PlacementModes.CONNECTED,false),pipe,face,false);
            check(brass,pipe,face,false);
            check(copper,pipe.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(face),true),face,false);
            check(pipe,pipe,face,true);
            check(barePipe,barePipe,face,false);
            check(pipe,barePipe,face,false);
            check(copper,barePipe,face,false);
            check(copper,copper,face,true);
            check(copper,copper.setValue(PlacementModes.CONNECTED,false),face,false);
        }
        for (String material : List.of("andesite","brass","copper","railway","zinc","creative","shadow_steel","refined_radiance")) {
            boolean addon = !material.equals("andesite") && !material.equals("brass");
            if (addon && !net.neoforged.fml.ModList.get().isLoaded("createcasing")) continue;
            var casing = state((Set.of("zinc","creative").contains(material)?"createcasing:":"create:")+material+"_casing")
                .setValue(PlacementModes.CONNECTED,true);
            var separate = casing.setValue(PlacementModes.CONNECTED,false);
            String prefix = (addon?"createcasing:":"create:")+material+"_encased_";
            var shaft = state(prefix+"shaft").setValue(PlacementModes.CONNECTED,true);
            int before = failures;
            if (material.equals("railway")) checkRailway(casing,prefix);
            for (Direction face : Direction.values()) {
                for (Direction.Axis axis : Direction.Axis.values()) {
                    var rotated = shaft.setValue(BlockStateProperties.AXIS,axis);
                    check(casing,rotated,face,axis != face.getAxis());
                    check(separate,rotated,face,false);
                    check(casing,rotated.setValue(PlacementModes.CONNECTED,false),face,false);
                    check(rotated,rotated.setValue(PlacementModes.CONNECTED,false),face,false);
                    check(rotated,rotated,face,axis!=face.getAxis());
                }
                for (String name : List.of("cogwheel","large_cogwheel")) {
                    var opening = face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                        ? EncasedCogwheelBlock.TOP_SHAFT : EncasedCogwheelBlock.BOTTOM_SHAFT;
                    var original = state(prefix+name);
                    if (original.getValue(PlacementModes.CONNECTED)) throw new IllegalStateException("Default connected "+original);
                    var cog = original.setValue(PlacementModes.CONNECTED,true)
                        .setValue(BlockStateProperties.AXIS,face.getAxis()).setValue(opening,false);
                    for (Direction.Axis axis : Direction.Axis.values()) {
                        if (axis == face.getAxis()) continue;
                        var slot = cog.setValue(BlockStateProperties.AXIS,axis);
                        var off = slot.setValue(PlacementModes.CONNECTED,false);
                        check(casing,slot,face,true);
                        check(separate,slot,face,false);
                        check(casing,off,face,false);
                        check(slot,slot,face,true);
                        check(slot,off,face,false);
                        check(off,off,face,false);
                        check(slot,shaft.setValue(BlockStateProperties.AXIS,axis),face,true);
                    }
                    check(casing,cog,face,true);
                    check(separate,cog,face,false);
                    check(casing,cog.setValue(opening,true),face,false);
                }
            }
            report.add(material+": "+(failures-before)+" failures");
        }
    }
}
