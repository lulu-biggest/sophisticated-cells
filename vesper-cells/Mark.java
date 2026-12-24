import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** Vesper mark. 32 x 32 logical pixels, nearest-neighbour raster. */
public class Mark {
    static BufferedImage image=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
    static Graphics2D g=image.createGraphics();
    static void rect(int x,int y,int w,int h,int c){
        g.setColor(new Color(c));g.fillRect(x*8,y*8,w*8,h*8);
    }
    static void star(int x,int y,int c){
        rect(x-1,y,3,1,c);rect(x,y-1,1,3,c);
    }
    public static void main(String[] args)throws Exception{
        for(int y=0;y<32;y++){
            int x=switch(Math.min(y,31-y)){case 0->4;case 1->2;case 2,3->1;default->0;};
            rect(x,y,32-2*x,1,0x0c1027+0x010103*(31-y)/1);
        }
        star(5,6,0x7775c4);star(25,4,0xe5c9ff);star(27,25,0x856bd2);
        rect(4,23,1,1,0x75ecfc);rect(22,8,1,1,0x9d8dfd);
        // Twin stepped banks form a V around the evening star.
        for(int j=0;j<3;j++) for(int x=0;x<12;x++){
            int y=9+j*5+x/2;
            int h=4;
            int l=new int[]{0xbba2ff,0x9260ec,0x6738bf}[j];
            int r=new int[]{0x5af4ee,0x23bede,0x137eb9}[j];
            rect(4+x,y+1,1,h+1,0x080d25);rect(27-x,y+1,1,h+1,0x080d25);
            rect(4+x,y,1,h,l);rect(27-x,y,1,h,r);
            rect(4+x,y,1,1,new int[]{0xf2dfff,0xd5abff,0xa17aff}[j]);
            rect(27-x,y,1,1,new int[]{0xd4ffff,0x8cffff,0x43dfff}[j]);
        }
        rect(15,3,2,10,0xffb44c);rect(11,7,10,2,0xffbf4c);
        rect(14,5,4,6,0xffdc78);rect(13,6,6,4,0xffdf81);rect(15,5,2,6,0xfff9dc);rect(14,7,4,2,0xfffff4);
        ImageIO.write(image,"png",new File("resources/vesper.png"));
    }
}
