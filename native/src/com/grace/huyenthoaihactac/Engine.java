package com.grace.huyenthoaihactac;

import java.util.*;

/** Scene graph + segment animation + particles. Renderer-agnostic. */
interface MeshRenderer {
    void begin(float[] clearRgb);
    void draw(Mesh mesh, Mat4 model, Mat4 viewProj, float emissive, float alpha, int tintColor, float flash, boolean sea);
    void end();
}

final class Actor {
    Hero hero; Unit unit;
    List<Part> parts;
    float x,y,z,homeX,homeY,homeZ,faceY,homeFace,scale=1;
    String state="idle"; float stateT=0,phase=(float)(Math.random()*6.28);
    boolean dead=false; float deadT=0,flash=0;
    Actor(Hero h,float x,float y,float z,float faceY,float scale){
        hero=h;parts=Models.heroParts(h);
        this.x=homeX=x;this.y=homeY=y;this.z=homeZ=z;
        this.faceY=homeFace=faceY;this.scale=scale;
    }
    void setState(String s){ state=s;stateT=0; }
    /** Compute world matrices per part name for time t. */
    Map<String,Mat4> pose(float t){
        float tt=t+phase;
        float bob=0,bodyRx=0,bodyRy=0,bodyZ=0;
        float armLx=-.08f,armRx=-.35f,foreLx=-.25f,foreRx=-.55f,legLx=0,legRx=0;
        float armLz=.32f,armRz=-.32f,headRy=0,headRz=0,torsoSy=1;
        if(dead){
            bodyRx=(float)(-(Math.PI/2.15)*Math.min(1,deadT*2.2));
            armLx=-.6f;armRx=-.6f;
        } else if(state.equals("run")){
            float f=11;
            legLx=(float)Math.sin(tt*f)*.85f; legRx=(float)Math.sin(tt*f+Math.PI)*.85f;
            armLx=(float)Math.sin(tt*f+Math.PI)*.8f; armRx=(float)Math.sin(tt*f)*.8f;
            bob=Math.abs((float)Math.sin(tt*f))*.09f; bodyRx=.16f;
        } else if(state.equals("attack")){
            float k=Math.min(1,stateT/.34f), swing=(float)Math.sin(k*Math.PI);
            armRx=-2.5f*swing+.3f; foreRx=-.4f*swing; armLx=.7f*swing;
            bodyRy=-.55f*swing; bob=swing*.06f;
        } else if(state.equals("cast")){
            float k=Math.min(1,stateT/.5f), raise=(float)Math.sin(Math.min(1,k*1.15f)*Math.PI);
            armRx=-2.9f*raise; armLx=-1.4f*raise; bob=raise*.14f; bodyRy=.3f*raise;
        } else if(state.equals("hit")){
            float k=Math.min(1,stateT/.32f), s=(float)Math.sin(k*Math.PI);
            bodyRx=-.38f*s; bodyZ=-.12f*s; armLx=-1.2f*s; armRx=-1.2f*s;
        } else if(state.equals("celebrate")){
            bob=Math.abs((float)Math.sin(tt*7))*.22f;
            armLx=-2.9f;armRx=-2.9f;
            legLx=(float)Math.sin(tt*7)*.4f; legRx=-(float)Math.sin(tt*7)*.4f;
        } else { // idle
            bob=(float)Math.sin(tt*2.1)*.035f;
            torsoSy=1+(float)Math.sin(tt*2.1)*.018f;
            armLx=(float)Math.sin(tt*2.1)*.1f-.08f;
            armRx=(float)Math.cos(tt*2.1)*.1f-.35f;
            foreRx=-.55f+(float)Math.sin(tt*1.7)*.08f;
            headRy=(float)Math.sin(tt*.7)*.14f; headRz=(float)Math.sin(tt*1.3)*.04f;
        }
        Mat4 root=Mat4.trs(x,y+bob,z,bodyRx,faceY+bodyRy,0,scale,scale,scale);
        Map<String,Mat4> out=new HashMap<>();
        Mat4 torsoM=null,armLM=null,armRM=null;
        for(Part p:parts){
            Mat4 parent=root;
            if("torso".equals(p.parent)) parent=torsoM;
            else if("armL".equals(p.parent)) parent=armLM;
            else if("armR".equals(p.parent)) parent=armRM;
            float rx=0,ry=0,rz=0,sy=1;
            switch(p.name){
                case "legL": rx=legLx; break;
                case "legR": rx=legRx; break;
                case "torso": sy=torsoSy; break;
                case "armL": rx=armLx; rz=armLz; break;
                case "armR": rx=armRx; rz=armRz; break;
                case "foreL": rx=foreLx; break;
                case "foreR": rx=foreRx; break;
                case "head": ry=headRy; rz=headRz; break;
                default: break;
            }
            Mat4 local=Mat4.trs(p.px,p.py,p.pz+(p.name.equals("torso")?bodyZ:0),rx,ry,rz,1,sy,1);
            Mat4 world=Mat4.mul(parent,local);
            out.put(p.name,world);
            if(p.name.equals("torso"))torsoM=world;
            if(p.name.equals("armL"))armLM=world;
            if(p.name.equals("armR"))armRM=world;
        }
        return out;
    }
}

final class Particle {
    float x,y,z,vx,vy,vz,life,t,size; int color;
}
final class Projectile {
    float fx,fy,fz,tx,ty,tz,t=0,dur=.42f,arc=1.1f; int color; Runnable onHit;
    float[] pos(){ float k=Math.min(1,t/dur);
        return new float[]{fx+(tx-fx)*k, fy+(ty-fy)*k+(float)Math.sin(k*Math.PI)*arc, fz+(tz-fz)*k}; }
}
final class Tween { float t=0,dur; java.util.function.Consumer<Float> fn; Runnable done; }
final class Shockwave { float x,z,t=0,maxR; int color; }
final class Slash { float x,y,z,faceY,t=0; int color; }

final class Scene3D {
    List<Part> env=new ArrayList<>();
    List<Actor> actors=new ArrayList<>();
    List<Particle> particles=new ArrayList<>();
    List<Projectile> projectiles=new ArrayList<>();
    List<Tween> tweens=new ArrayList<>();
    List<Shockwave> waves=new ArrayList<>();
    List<Slash> slashes=new ArrayList<>();
    float time=0;
    float camX=0,camY=4.35f,camZ=10.4f,lookX=0,lookY=.9f,lookZ=0;
    float camBaseX=0,camBaseY=4.35f,camBaseZ=10.4f,lookBaseX=0,lookBaseY=.9f,lookBaseZ=0;
    float[] camTarget=null,lookTarget=null;
    float dragAz=0,dragTarget=0,fov=41;
    int skyColor=0x87c5e8;
    float particleScale=.7f;
    Runnable onFrame=null;

    void tween(float dur,java.util.function.Consumer<Float> fn,Runnable done){
        Tween tw=new Tween();tw.dur=dur;tw.fn=fn;tw.done=done;tweens.add(tw);
    }
    void burst(float x,float y,float z,int color,int n,float speed,float size,float up){
        n=Math.max(2,Math.round(n*particleScale));
        for(int i=0;i<n;i++){ Particle p=new Particle();
            double a=Math.random()*Math.PI*2, v=speed*(.35+Math.random()*.85);
            p.x=x;p.y=y;p.z=z; p.vx=(float)(Math.cos(a)*v); p.vz=(float)(Math.sin(a)*v);
            p.vy=(float)(up*(.4+Math.random())); p.life=.55f+(float)Math.random()*.45f;
            p.size=size*(.6f+(float)Math.random()*.9f); p.color=color;
            particles.add(p); }
    }
    void projectile(float fx,float fy,float fz,float tx,float ty,float tz,int color,float arc,Runnable onHit){
        Projectile p=new Projectile();p.fx=fx;p.fy=fy;p.fz=fz;p.tx=tx;p.ty=ty;p.tz=tz;
        p.color=color;p.arc=arc;p.onHit=onHit;projectiles.add(p);
    }
    void shockwave(float x,float z,int color,float maxR){
        Shockwave w=new Shockwave();w.x=x;w.z=z;w.color=color;w.maxR=maxR;waves.add(w);
    }
    void slash(float x,float y,float z,int color,float faceY){
        Slash s=new Slash();s.x=x;s.y=y;s.z=z;s.color=color;s.faceY=faceY;slashes.add(s);
    }
    void update(float dt){
        time+=dt;
        dragAz+=(dragTarget-dragAz)*Math.min(1,dt*7);
        float[] cg=camTarget!=null?camTarget:new float[]{camBaseX,camBaseY,camBaseZ};
        float[] lg=lookTarget!=null?lookTarget:new float[]{lookBaseX,lookBaseY,lookBaseZ};
        float k=Math.min(1,dt*4.5f);
        camX+=(cg[0]-camX)*k;camY+=(cg[1]-camY)*k;camZ+=(cg[2]-camZ)*k;
        lookX+=(lg[0]-lookX)*k;lookY+=(lg[1]-lookY)*k;lookZ+=(lg[2]-lookZ)*k;
        for(int i=tweens.size()-1;i>=0;i--){ Tween tw=tweens.get(i);tw.t+=dt;
            float kk=Math.min(1,tw.t/tw.dur); tw.fn.accept(kk);
            if(kk>=1){tweens.remove(i);if(tw.done!=null)tw.done.run();} }
        for(Actor a:actors){ a.stateT+=dt; if(a.flash>0)a.flash-=dt*4;
            if(a.dead)a.deadT+=dt;
            if(a.state.equals("attack")&&a.stateT>.36f)a.setState("idle");
            if(a.state.equals("cast")&&a.stateT>.52f)a.setState("idle");
            if(a.state.equals("hit")&&a.stateT>.34f)a.setState("idle");
        }
        for(int i=particles.size()-1;i>=0;i--){ Particle p=particles.get(i);p.t+=dt;
            p.vy-=6.5f*dt;p.x+=p.vx*dt;p.y+=p.vy*dt;p.z+=p.vz*dt;
            if(p.y<.05f){p.y=.05f;p.vy*=-.35f;}
            if(p.t>=p.life)particles.remove(i); }
        for(int i=projectiles.size()-1;i>=0;i--){ Projectile p=projectiles.get(i);p.t+=dt;
            float[] pos=p.pos();
            if(Math.random()<.85)burst(pos[0],pos[1],pos[2],p.color,1,.25f,.045f,.1f);
            if(p.t>=p.dur){projectiles.remove(i);if(p.onHit!=null)p.onHit.run();} }
        for(int i=waves.size()-1;i>=0;i--){ waves.get(i).t+=dt;
            if(waves.get(i).t>.65f)waves.remove(i); }
        for(int i=slashes.size()-1;i>=0;i--){ slashes.get(i).t+=dt;
            if(slashes.get(i).t>.34f)slashes.remove(i); }
        if(onFrame!=null)onFrame.run();
    }
    static Mesh sphereMeshCache=null,torusMeshCache=null,slashMeshCache=null;
    void render(MeshRenderer r,float aspect){
        float[] clear=MeshBuilder.rgb(skyColor);
        r.begin(clear);
        Mat4 vp=Mat4.mul(Mat4.perspective(fov,aspect,.1f,140),
                         Mat4.lookAt(camX,camY,camZ,lookX,lookY,lookZ));
        for(Part p:env) r.draw(p.mesh,Mat4.translate(p.px,p.py,p.pz),vp,0,1,-1,0,p.name.equals("sea"));
        for(Actor a:actors){
            Map<String,Mat4> pose=a.pose(time);
            for(Part p:a.parts){
                float em=p.name.equals("ring")?.55f:0;
                r.draw(p.mesh,pose.get(p.name),vp,em,1,-1,Math.max(0,a.flash),false);
            }
        }
        if(sphereMeshCache==null){
            MeshBuilder b=new MeshBuilder(); b.sphere(1,0xffffff,10,8); sphereMeshCache=b.build();
            MeshBuilder b2=new MeshBuilder(); b2.torus(1,.07f,0xffffff); torusMeshCache=b2.build();
            MeshBuilder b3=new MeshBuilder(); b3.torus(.85f,.09f,0xffffff,Math.PI*1.15); slashMeshCache=b3.build();
        }
        // projectiles (tinted via emissive+flash trick: color baked white, use flash color? renderer tints by emissive color param packed)
        for(Projectile p:projectiles){ float[] pos=p.pos();
            r.draw(sphereMeshCache,Mat4.trs(pos[0],pos[1],pos[2],0,0,0,.15f,.15f,.15f),vp,1.6f,1,p.color,0,false);
            r.draw(sphereMeshCache,Mat4.trs(pos[0],pos[1],pos[2],0,0,0,.27f,.27f,.27f),vp,1.2f,.32f,p.color,0,false);
        }
        for(Particle p:particles){
            float alpha=Math.max(0,1-p.t/p.life);
            r.draw(sphereMeshCache,Mat4.trs(p.x,p.y,p.z,0,0,0,p.size,p.size,p.size),vp,1.1f,alpha,p.color,0,false);
        }
        for(Shockwave w:waves){ float k=Math.min(1,w.t/.65f);
            float rad=.3f+(1-(float)Math.pow(1-k,3))*w.maxR;
            r.draw(torusMeshCache,Mat4.trs(w.x,.12f,w.z,(float)Math.PI/2,0,0,rad,rad,1),vp,1.1f,.95f*(1-k),w.color,0,false);
        }
        for(Slash s:slashes){ float k=Math.min(1,s.t/.34f);
            float sc=.75f+k*.65f;
            r.draw(slashMeshCache,Mat4.trs(s.x,s.y,s.z,0,s.faceY,-.7f-k*2.1f,sc,sc,sc),vp,1.3f,.95f*(1-k),s.color,0,false);
        }
        r.end();
    }
    float[] project(float x,float y,float z,float aspect,int w,int h){
        Mat4 vp=Mat4.mul(Mat4.perspective(fov,aspect,.1f,140),
                         Mat4.lookAt(camX,camY,camZ,lookX,lookY,lookZ));
        float[] c=vp.transformPoint(x,y,z);
        if(c[3]<=0)return null;
        return new float[]{(c[0]/c[3]*.5f+.5f)*w,(1-(c[1]/c[3]*.5f+.5f))*h};
    }
}
