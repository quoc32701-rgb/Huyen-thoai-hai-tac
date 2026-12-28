package com.grace.huyenthoaihactac;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

/** Desktop software rasterizer using the exact same scene/mesh/animation code as Android GLES. */
public class RenderHarness implements MeshRenderer {
    BufferedImage img; float[] zbuf; int W,H;
    RenderHarness(int w,int h){W=w;H=h;img=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);zbuf=new float[w*h];}
    public void begin(float[] clear){
        int rgb=((int)(clear[0]*255)<<16)|((int)(clear[1]*255)<<8)|(int)(clear[2]*255);
        for(int y=0;y<H;y++){ // sky gradient
            float k=(float)y/H;
            int r=(int)(((rgb>>16)&255)*(1-k*.35)),g=(int)(((rgb>>8)&255)*(1-k*.3)),b=(int)((rgb&255)*(1-k*.15));
            for(int x=0;x<W;x++) img.setRGB(x,y,(r<<16)|(g<<8)|b);
        }
        Arrays.fill(zbuf,Float.MAX_VALUE);
    }
    public void draw(Mesh mesh,Mat4 model,Mat4 vp,float emissive,float alpha,int tint,float flash,boolean sea){
        Mat4 mvp=Mat4.mul(vp,model);
        int nv=mesh.vertexCount();
        float[][] sp=new float[nv][];
        float[][] wp=new float[nv][];
        for(int i=0;i<nv;i++){
            float x=mesh.pos[i*3],y=mesh.pos[i*3+1],z=mesh.pos[i*3+2];
            float[] c=mvp.transformPoint(x,y,z);
            wp[i]=model.transformPoint(x,y,z);
            if(c[3]<=0.01f){sp[i]=null;continue;}
            sp[i]=new float[]{(c[0]/c[3]*.5f+.5f)*W,(1-(c[1]/c[3]*.5f+.5f))*H,c[2]/c[3]};
        }
        float[] tintRgb=tint>=0?MeshBuilder.rgb(tint):null;
        for(int t=0;t<mesh.idx.length;t+=3){
            int[] id={mesh.idx[t],mesh.idx[t+1],mesh.idx[t+2]};
            if(sp[id[0]]==null||sp[id[1]]==null||sp[id[2]]==null)continue;
            // flat normal from world positions
            float[] a=wp[id[0]],b=wp[id[1]],c=wp[id[2]];
            float[] u={b[0]-a[0],b[1]-a[1],b[2]-a[2]},v={c[0]-a[0],c[1]-a[1],c[2]-a[2]};
            float[] n=Mat4.norm(u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]);
            float[] light=Mat4.norm(.45f,.8f,.55f);
            float diff=Math.max(0,n[0]*light[0]+n[1]*light[1]+n[2]*light[2]);
            float shade=.42f+.72f*diff+emissive*.55f;
            float[] base=new float[3];
            for(int k=0;k<3;k++){
                float vc=(mesh.col[id[0]*3+k]+mesh.col[id[1]*3+k]+mesh.col[id[2]*3+k])/3;
                base[k]=tintRgb!=null?tintRgb[k]:vc;
                base[k]=Math.min(1,base[k]*shade+flash*.7f);
            }
            int rgb=((int)(base[0]*255)<<16)|((int)(base[1]*255)<<8)|(int)(base[2]*255);
            raster(sp[id[0]],sp[id[1]],sp[id[2]],rgb,alpha);
        }
    }
    void raster(float[] a,float[] b,float[] c,int rgb,float alpha){
        int minX=Math.max(0,(int)Math.floor(Math.min(a[0],Math.min(b[0],c[0]))));
        int maxX=Math.min(W-1,(int)Math.ceil(Math.max(a[0],Math.max(b[0],c[0]))));
        int minY=Math.max(0,(int)Math.floor(Math.min(a[1],Math.min(b[1],c[1]))));
        int maxY=Math.min(H-1,(int)Math.ceil(Math.max(a[1],Math.max(b[1],c[1]))));
        float den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1]);
        if(Math.abs(den)<1e-6)return;
        for(int y=minY;y<=maxY;y++)for(int x=minX;x<=maxX;x++){
            float w0=((b[1]-c[1])*(x-c[0])+(c[0]-b[0])*(y-c[1]))/den;
            float w1=((c[1]-a[1])*(x-c[0])+(a[0]-c[0])*(y-c[1]))/den;
            float w2=1-w0-w1;
            if(w0<0||w1<0||w2<0)continue;
            float z=w0*a[2]+w1*b[2]+w2*c[2];
            int idx=y*W+x;
            if(z<zbuf[idx]&&z>-1&&z<1){
                if(alpha<.99f){
                    int old=img.getRGB(x,y);
                    int r=(int)(((rgb>>16)&255)*alpha+((old>>16)&255)*(1-alpha));
                    int g=(int)(((rgb>>8)&255)*alpha+((old>>8)&255)*(1-alpha));
                    int bb=(int)((rgb&255)*alpha+(old&255)*(1-alpha));
                    img.setRGB(x,y,(r<<16)|(g<<8)|bb);
                    if(alpha>.6f)zbuf[idx]=z;
                } else { zbuf[idx]=z; img.setRGB(x,y,rgb); }
            }
        }
    }
    public void end(){}
    void save(String path)throws Exception{ ImageIO.write(img,"png",new File(path)); System.out.println("wrote "+path); }

    static Scene3D lobbyScene(){
        Scene3D s=new Scene3D(); s.skyColor=0xf2a65e; s.fov=42;
        s.env=Models.lobbyEnv();
        s.camBaseX=s.camX=0;s.camBaseY=s.camY=3.1f;s.camBaseZ=s.camZ=10.2f;
        s.lookBaseX=s.lookX=-.7f;s.lookBaseY=s.lookY=1.15f;s.lookBaseZ=s.lookZ=0;
        String[] team=Game.S.team;
        float[][] spots={{-3.9f,-.9f},{-2.2f,-1.5f},{-.4f,-1.9f},{1.5f,-1.5f},{3.2f,-.9f},{-1.15f,.75f}};
        int n=0;
        for(String id:team){ if(id==null)continue;
            float[] p=spots[n%spots.length];
            Actor a=new Actor(Data.HERO.get(id),p[0],.02f,p[1],id.equals("quoc")?.12f:(n%2==1?.28f:-.22f),
                id.equals("quoc")?1.28f:1.14f);
            s.actors.add(a); n++; }
        return s;
    }
    static Scene3D battleScene(){
        Scene3D s=new Scene3D(); s.skyColor=0x87c5e8; s.fov=41;
        s.env=Models.battleEnv(0);
        s.camBaseX=s.camX=0;s.camBaseY=s.camY=4.35f;s.camBaseZ=s.camZ=10.4f;
        s.lookBaseX=s.lookX=0;s.lookBaseY=s.lookY=.9f;s.lookBaseZ=s.lookZ=0;
        List<Unit> left=Battle.playerTeamUnits(Game.S.team);
        List<Unit> right=Battle.enemyTeamFor(Data.stageInfo(0).power,false,77);
        float[][] slot={{-2.05f,-1.3f},{-2.05f,1.3f},{-4.05f,-2.75f},{-4.05f,-.92f},{-4.05f,.92f},{-4.05f,2.75f}};
        for(Unit u:left){ float[] p=slot[u.slot];
            Actor a=new Actor(Data.HERO.get(u.id),p[0],.14f,p[1],(float)(Math.PI/2-.36),1.16f);
            a.unit=u;s.actors.add(a); }
        for(Unit u:right){ float[] p=slot[u.slot];
            Actor a=new Actor(Data.HERO.get(u.id),-p[0],.14f,p[1],(float)(-Math.PI/2+.36),u.boss?1.5f:1.16f);
            a.unit=u;s.actors.add(a); }
        // mid-attack pose + effects for screenshot
        Actor atk=s.actors.get(3); atk.setState("attack"); atk.stateT=.17f;
        Actor cast=s.actors.get(4); cast.setState("cast"); cast.stateT=.25f;
        s.slash(2.05f,1.4f,-1.3f,0xfde68a,(float)(Math.PI/2-.36));
        s.burst(2.05f,1.4f,-1.3f,0xfde68a,22,2.6f,.07f,2.3f);
        s.projectile(-2.5f,2.6f,1.3f,2.4f,1.5f,.9f,0xff7a45,1.2f,null);
        s.shockwave(0,0,0x38bdf8,2.4f);
        return s;
    }
    static Scene3D detailScene(String id){
        Scene3D s=new Scene3D(); s.skyColor=0x6fb7e8; s.fov=40;
        Hero h=Data.HERO.get(id);
        s.env=Models.detailEnv(Data.EL_C[Data.elIdx(h.el)]);
        s.camBaseX=s.camX=0;s.camBaseY=s.camY=1.85f;s.camBaseZ=s.camZ=5.1f;
        s.lookBaseX=s.lookX=0;s.lookBaseY=s.lookY=1.05f;s.lookBaseZ=s.lookZ=0;
        s.actors.add(new Actor(h,0,0,0,.35f,1.06f));
        s.burst(0,1.2f,0,Data.EL_C[Data.elIdx(h.el)],20,1.6f,.06f,2.2f);
        return s;
    }
    public static void main(String[] args)throws Exception{
        String out=args.length>0?args[0]:"/tmp";
        Object[][] jobs={{"lobby3d_native.png",lobbyScene()},{"battle3d_native.png",battleScene()},
                         {"detail3d_native.png",detailScene("quoc")},{"detail_hongli.png",detailScene("hongli")}};
        for(Object[] j:jobs){
            Scene3D s=(Scene3D)j[1];
            for(int i=0;i<40;i++)s.update(1/60f);
            RenderHarness r=new RenderHarness(1080,480);
            s.render(r,1080f/480f);
            r.save(out+"/"+j[0]);
            // pixel stats
            Set<Integer> colors=new HashSet<>(); int nonSky=0;
            for(int y=0;y<480;y+=3)for(int x=0;x<1080;x+=3){
                int rgb=r.img.getRGB(x,y)&0xffffff; colors.add(rgb>>4);
                if(rgb!=0x87c5e8&&rgb!=0xf2a65e)nonSky++; }
            System.out.println(j[0]+" colors="+colors.size()+" nonSkySamples="+nonSky);
        }
        // model stats
        int tris=0; for(Part p:Models.heroParts(Data.HERO.get("quoc")))tris+=p.mesh.idx.length/3;
        System.out.println("quoc model triangles="+tris+" parts="+Models.heroParts(Data.HERO.get("quoc")).size());
        Set<String> looks=new HashSet<>();
        for(Hero h:Data.HEROES)looks.add(Models.look(h).key());
        System.out.println("distinct 3D looks="+looks.size()+"/216");
    }
}
