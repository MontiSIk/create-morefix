package dev.kriate.catwalk.mixin;
import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import dev.kriate.catwalk.PlacementModes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=AbstractRegistrate.class,remap=false)
public abstract class ConnectedConstructionMixin {
    @ModifyVariable(method="block(Ljava/lang/Object;Ljava/lang/String;Lcom/tterrag/registrate/util/nullness/NonNullFunction;)Lcom/tterrag/registrate/builders/BlockBuilder;",at=@At("HEAD"),argsOnly=true)
    private NonNullFunction morefix$factory(NonNullFunction factory,Object parent,String name,NonNullFunction original){
        String mod = ((AbstractRegistrate)(Object)this).getModid();
        // Keep mechanism models out of PlacementModes.blocks(): Create supplies their own CT models.
        boolean mechanism = (mod.equals("create") || mod.equals("createcasing"))
            && (name.startsWith("encased_") || name.contains("_encased_"))
            && (name.endsWith("_fluid_pipe") || name.endsWith("_shaft") || name.endsWith("_cogwheel"))
            && !name.equals("metal_girder_encased_shaft");
        if (!mechanism && !PlacementModes.supports(mod,name)) return factory;
        return properties->{boolean old=PlacementModes.CONSTRUCTING.get();PlacementModes.CONSTRUCTING.set(true);try{return factory.apply(properties);}finally{PlacementModes.CONSTRUCTING.set(old);}};
    }
}
