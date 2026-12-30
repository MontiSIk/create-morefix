package dev.kriate.catwalk.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import java.util.*;

/** Removes overlapping coplanar surfaces without changing the dependency's textures. */
public final class RailingMesh {
    private static final float EPS=0.00001f;
    private RailingMesh() {}
    private record Rect(float a,float b,float c,float d) {}
    private record Plane(Direction direction,int coordinate) {}
    private static int axis(Direction.Axis a){return switch(a){case X->0;case Y->1;case Z->2;};}
    private static float coordinate(int[] vertices,int vertex,int axis){return Float.intBitsToFloat(vertices[vertex*8+axis]);}
    private static float min(int[] v,int axis){float n=Float.POSITIVE_INFINITY;for(int i=0;i<4;i++)n=Math.min(n,coordinate(v,i,axis));return n;}
    private static float max(int[] v,int axis){float n=Float.NEGATIVE_INFINITY;for(int i=0;i<4;i++)n=Math.max(n,coordinate(v,i,axis));return n;}
    private static int u(int normal){return normal==0?1:0;}
    private static int v(int normal){return normal==2?1:2;}
    private static Rect bounds(int[] vertices,int normal){return new Rect(min(vertices,u(normal)),min(vertices,v(normal)),max(vertices,u(normal)),max(vertices,v(normal)));}
    private static boolean close(float a,float b){return Math.abs(a-b)<EPS;}

    public static List<BakedQuad> posts(List<BakedQuad> input,boolean above,boolean below){
        if(!above&&!below)return input;
        var output=new ArrayList<BakedQuad>();
        for(var q:input){var vertices=q.getVertices();float lo=min(vertices,1),hi=max(vertices,1);
            // Deco's two posts end at y=12/16, below its handrail at y=14/16.
            boolean cap=max(vertices,0)-min(vertices,0)<=.125f+EPS&&max(vertices,2)-min(vertices,2)<=.125f+EPS;
            if(above&&q.getDirection()==Direction.UP&&close(lo,.75f)&&close(hi,.75f)&&cap)continue;
            if(below&&q.getDirection()==Direction.DOWN&&close(lo,0)&&close(hi,0)&&cap)continue;
            if(woodenMaterial(q))q=metalSeam(q);
            if(above&&close(lo,0)&&close(hi,.75f)&&q.getDirection().getAxis()!=Direction.Axis.Y){
                int normal=axis(q.getDirection().getAxis());var r=bounds(vertices,normal);
                r=u(normal)==1?new Rect(r.a,r.b,1,r.d):new Rect(r.a,r.b,r.c,1);
                output.add(resize(q,r));
            }else output.add(q);
        }
        return output;
    }
    private static boolean woodenMaterial(BakedQuad q){
        var path=q.getSprite().contents().name().getPath();var name=path.substring(path.lastIndexOf('/')+1);
        return Set.of("andesite_catwalk_rail","copper_catwalk_rail","brass_catwalk_rail","iron_catwalk_rail").contains(name);
    }
    /** Preserve texel density on a full opaque sprite, including the collars of joined posts. */
    private static BakedQuad metalSeam(BakedQuad q){
        var old=q.getVertices();var out=old.clone();var sprite=q.getSprite();
        var path=sprite.contents().name().getPath();var material=path.substring(path.lastIndexOf('/')+1).replace("_catwalk_rail","");
        var metal=net.minecraft.client.Minecraft.getInstance().getTextureAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS).apply(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("morefix","block/railing_metal_"+material));
        for(int i=0;i<4;i++){
            float a=(Float.intBitsToFloat(old[i*8+4])-sprite.getU0())/(sprite.getU1()-sprite.getU0());
            float b=(Float.intBitsToFloat(old[i*8+5])-sprite.getV0())/(sprite.getV1()-sprite.getV0());
            out[i*8+4]=Float.floatToRawIntBits(metal.getU0()+a*(metal.getU1()-metal.getU0()));
            out[i*8+5]=Float.floatToRawIntBits(metal.getV0()+b*(metal.getV1()-metal.getV0()));
        }
        return new BakedQuad(out,q.getTintIndex(),q.getDirection(),metal,q.isShade());
    }
    public static List<BakedQuad> join(List<BakedQuad> input){
        return clip(input,List.of());
    }
    /** Clip against geometry from other render layers without emitting that geometry. */
    public static List<BakedQuad> clip(List<BakedQuad> input,List<BakedQuad> blockers){
        var seen=new HashMap<Plane,List<Rect>>();var output=new ArrayList<BakedQuad>();
        for(var q:blockers){int normal=axis(q.getDirection().getAxis());var vertices=q.getVertices();if(close(min(vertices,normal),max(vertices,normal)))seen.computeIfAbsent(new Plane(q.getDirection(),Math.round(min(vertices,normal)*100000)),ignored->new ArrayList<>()).add(bounds(vertices,normal));}
        for(var q:input){int normal=axis(q.getDirection().getAxis());var vertices=q.getVertices();
            if(!close(min(vertices,normal),max(vertices,normal))){output.add(q);continue;}
            var original=bounds(vertices,normal);var key=new Plane(q.getDirection(),Math.round(min(vertices,normal)*100000));
            var cuts=seen.computeIfAbsent(key,ignored->new ArrayList<>());var pieces=new ArrayList<Rect>();pieces.add(original);
            for(var cut:cuts){var remaining=new ArrayList<Rect>();for(var piece:pieces)subtract(piece,cut,remaining);pieces=remaining;}
            for(var piece:pieces)output.add(piece.equals(original)?q:resize(q,piece));
            cuts.add(original);
        }
        return output;
    }
    private static void add(List<Rect> target,float a,float b,float c,float d){if(c-a>EPS&&d-b>EPS)target.add(new Rect(a,b,c,d));}
    private static void subtract(Rect r,Rect s,List<Rect> target){
        float a=Math.max(r.a,s.a),b=Math.max(r.b,s.b),c=Math.min(r.c,s.c),d=Math.min(r.d,s.d);
        if(c-a<=EPS||d-b<=EPS){target.add(r);return;}
        add(target,r.a,r.b,r.c,b);add(target,r.a,d,r.c,r.d);
        add(target,r.a,b,a,d);add(target,c,b,r.c,d);
    }
    private static BakedQuad resize(BakedQuad quad,Rect rectangle){
        int normal=axis(quad.getDirection().getAxis()),u=u(normal),v=v(normal);var src=quad.getVertices();var out=src.clone();var old=bounds(src,normal);
        float x0=coordinate(src,0,u),y0=coordinate(src,0,v);
        float dx1=coordinate(src,1,u)-x0,dy1=coordinate(src,1,v)-y0;
        float dx3=coordinate(src,3,u)-x0,dy3=coordinate(src,3,v)-y0,det=dx1*dy3-dx3*dy1;
        if(Math.abs(det)<EPS)return quad;
        for(int i=0;i<4;i++){
            float x=close(coordinate(src,i,u),old.a)?rectangle.a:rectangle.c;
            float y=close(coordinate(src,i,v),old.b)?rectangle.b:rectangle.d;
            float a=((x-x0)*dy3-(y-y0)*dx3)/det,b=(dx1*(y-y0)-dy1*(x-x0))/det;
            out[i*8+u]=Float.floatToRawIntBits(x);out[i*8+v]=Float.floatToRawIntBits(y);
            for(int k=4;k<=5;k++){
                float base=Float.intBitsToFloat(src[k]);float value=base+a*(Float.intBitsToFloat(src[8+k])-base)+b*(Float.intBitsToFloat(src[24+k])-base);
                var sprite=quad.getSprite();float low=k==4?sprite.getU0():sprite.getV0(),high=k==4?sprite.getU1():sprite.getV1();
                out[i*8+k]=Float.floatToRawIntBits(Math.max(low,Math.min(high,value)));
            }
        }
        return new BakedQuad(out,quad.getTintIndex(),quad.getDirection(),quad.getSprite(),quad.isShade());
    }
}
