package dev.kriate.catwalk.client;

import java.awt.image.BufferedImage;
import java.util.*;

/** Recolors the installed industrial railing without rescaling its pixel pattern. */
public final class RailingMetalTexture {
    private static int light(int rgb) { return ((rgb>>16&255)*299+(rgb>>8&255)*587+(rgb&255)*114)/1000; }
    public static BufferedImage recolor(BufferedImage pattern, BufferedImage material, String metal) {
        List<Integer> palette=new ArrayList<>();
        // The first three rows of these four native sprites contain the wooden cap.
        for(int y=3;y<material.getHeight();y++)for(int x=0;x<material.getWidth();x++){
            int rgb=material.getRGB(x,y);
            if((rgb>>>24)==255)palette.add(rgb);
        }
        if(palette.isEmpty())throw new IllegalArgumentException("Missing railing metal palette: "+metal);
        palette.sort(Comparator.comparingInt(RailingMetalTexture::light));
        int low=palette.getFirst(), high=palette.getLast(),min=255,max=0;
        for(int y=0;y<pattern.getHeight();y++)for(int x=0;x<pattern.getWidth();x++)if((pattern.getRGB(x,y)>>>24)==255){int l=light(pattern.getRGB(x,y));min=Math.min(min,l);max=Math.max(max,l);}
        BufferedImage out=new BufferedImage(pattern.getWidth(),pattern.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++){
            // Keep the original metal posts and shadows. The brass seam also includes
            // the cap's underside (row 3), so no pale strip remains below its sides.
            boolean brassSeam=metal.equals("brass")&&y<4;
            if(y>=3 && !brassSeam && (material.getRGB(x,y)>>>24)==255){out.setRGB(x,y,material.getRGB(x,y));continue;}
            int pixel=pattern.getRGB(x,y);
            if((pixel>>>24)!=255){
                // Opaque padding prevents distant mipmaps from erasing the thin handrail.
                int nearest=Integer.MAX_VALUE;
                for(int sy=0;sy<pattern.getHeight();sy++)for(int sx=0;sx<pattern.getWidth();sx++)if((pattern.getRGB(sx,sy)>>>24)==255){int d=(sx-x)*(sx-x)+(sy-y)*(sy-y);if(d<nearest){nearest=d;pixel=pattern.getRGB(sx,sy);}}
            }
            double t=(light(pixel)-min)/(double)Math.max(1,max-min);int rgb=0xff000000;
            for(int shift:new int[]{16,8,0}){
                double value=brassSeam?(palette.get(palette.size()/2)>>shift&255)*(.55+.15*t):(low>>shift&255)*(1-t)+(high>>shift&255)*t;
                rgb|=(int)Math.round(value)<<shift;
            }
            out.setRGB(x,y,rgb);
        }
        return out;
    }
}
