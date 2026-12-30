package dev.kriate.catwalk.ladders;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.kriate.catwalk.OptionalMods;
import dev.kriate.catwalk.pipes.PipeSupports;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.registries.*;
public final class LadderAttachments {
    public static final com.simibubi.create.foundation.data.CreateRegistrate REGISTER=dev.kriate.catwalk.MoreFixRegistrate.REGISTER;
    public static com.tterrag.registrate.util.entry.BlockEntityEntry<LadderAttachmentEntity> ENTITY;
    public static void register(net.neoforged.bus.api.IEventBus bus){
        bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST,(RegisterEvent event)->{
            if(event.getRegistryKey()!=Registries.BLOCK_ENTITY_TYPE)return;
            var builder=REGISTER.blockEntity("ladder_attachments",LadderAttachmentEntity::new);
            for(var block:BuiltInRegistries.BLOCK)if(isLadder(block))builder.validBlock(()->block);
            ENTITY=builder.register();
        });
    }
    public static boolean isLadder(Block block){return block instanceof LadderBlock;}
    public static boolean isRailing(Block block){return OptionalMods.deco()&&block instanceof com.github.talrey.createdeco.blocks.CatwalkRailingBlock;}
    public static LadderAttachmentBehaviour behaviour(BlockGetter world,BlockPos pos){return BlockEntityBehaviour.get(world,pos,LadderAttachmentBehaviour.TYPE);}
    public static BooleanProperty railProperty(Direction edge){return switch(edge){
        case NORTH -> com.github.talrey.createdeco.blocks.CatwalkRailingBlock.NORTH_FENCE;
        case SOUTH -> com.github.talrey.createdeco.blocks.CatwalkRailingBlock.SOUTH_FENCE;
        case EAST -> com.github.talrey.createdeco.blocks.CatwalkRailingBlock.EAST_FENCE;
        case WEST -> com.github.talrey.createdeco.blocks.CatwalkRailingBlock.WEST_FENCE;
        default -> throw new IllegalArgumentException("Horizontal railing edge required");
    };}
    public static boolean hasRail(BlockState state,Direction edge){return isRailing(state.getBlock())&&state.getValue(railProperty(edge));}
    public static boolean connects(BlockGetter world,BlockPos pos,Block rail,Direction edge){
        var state=world.getBlockState(pos);
        if(state.getBlock()==rail&&hasRail(state,edge))return true;
        var b=behaviour(world,pos);return b!=null&&b.rails.stream().anyMatch(s->s.getBlock()==rail&&hasRail(s,edge));
    }
    public static InteractionResult remove(net.minecraft.world.item.ItemStack stack,UseOnContext ctx){
        if(!OptionalMods.deco()||!stack.is(com.simibubi.create.AllItems.WRENCH.get())||!isLadder(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock())||!dev.kriate.catwalk.PlacementModes.ctrl(ctx.getPlayer()))return null;
        var player=ctx.getPlayer();var world=ctx.getLevel();var pos=ctx.getClickedPos();
        if(player==null||!player.mayBuild()||!world.mayInteract(player,pos)||!player.canInteractWithBlock(pos,0))return InteractionResult.FAIL;
        var b=behaviour(world,pos);if(b==null||b.parts().isEmpty())return InteractionResult.FAIL;
        if(!world.isClientSide){var parts=b.parts();b.support=null;b.rails.clear();b.changed();
            if(!player.isCreative())for(var part:parts)player.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(part.getBlock()));
            com.simibubi.create.content.equipment.wrench.IWrenchable.playRemoveSound(world,pos);
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
    public static InteractionResult cover(BlockItem item,UseOnContext ctx){
        if(!OptionalMods.deco()||ctx.isSecondaryUseActive()||!isLadder(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock()))return null;
        boolean support=PipeSupports.isSupport(item.getBlock());if(!support&&!isRailing(item.getBlock()))return null;
        if(item.getBlock() instanceof com.github.talrey.createdeco.blocks.SupportWedgeBlock)return InteractionResult.FAIL;
        var b=behaviour(ctx.getLevel(),ctx.getClickedPos());if(b==null)return null;
        if(support?!b.rails.isEmpty():b.support!=null)return InteractionResult.FAIL;
        if(!support&&b.rails.stream().anyMatch(s->s.getBlock()!=item.getBlock()))return InteractionResult.FAIL;
        var player=ctx.getPlayer();if(player==null||!player.mayBuild()||!ctx.getLevel().mayInteract(player,ctx.getClickedPos()))return InteractionResult.FAIL;
        var state=item.getBlock().getStateForPlacement(PipeSupports.inside(ctx,ctx.getClickedPos()));if(state==null)return InteractionResult.FAIL;
        // Ladder supports are installed upright, independently of the clicked face.
        if(item.getBlock() instanceof com.github.talrey.createdeco.blocks.SupportBlock)
            state=state.setValue(DirectionalBlock.FACING,Direction.UP);
        if(!support){
            var delta=ctx.getClickLocation().subtract(ctx.getClickedPos().getCenter());
            var edge=Math.abs(delta.x)>Math.abs(delta.z)?(delta.x>0?Direction.EAST:Direction.WEST):(delta.z>0?Direction.SOUTH:Direction.NORTH);
            var ladder=ctx.getLevel().getBlockState(ctx.getClickedPos());
            // FACING points away from the wall; the ladder itself occupies the opposite edge.
            if(edge==ladder.getValue(LadderBlock.FACING).getOpposite()||b.rails.stream().anyMatch(s->hasRail(s,edge)))return InteractionResult.FAIL;
            for(var side:Direction.Plane.HORIZONTAL)state=state.setValue(railProperty(side),side==edge);
        }
        if(support?b.support!=null:b.rails.size()>=3)return InteractionResult.FAIL;
        if(!ctx.getLevel().isClientSide){if(support)b.support=state;else b.rails.add(state);b.changed();if(!player.isCreative())ctx.getItemInHand().shrink(1);}
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }
}
