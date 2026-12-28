package com.grace.huyenthoaihactac;

import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import java.nio.*;
import java.util.*;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** OpenGL ES 3.0 renderer for the native engine. Lambert + specular + fog, vertex colors. */
final class GlRenderer implements GLSurfaceView.Renderer, MeshRenderer {
    Scene3D scene;
    int width=2,height=2;
    private int program;
    private int aPos,aNor,aCol,uMVP,uModel,uEmissive,uAlpha,uTint,uFlash,uTime,uSea;
    private final Map<Mesh,int[]> vbos=new IdentityHashMap<>(); // mesh -> {vbo,ibo,count}
    private long lastNs=0;
    volatile boolean running=true;
    Runnable frameCallback=null;

    private static final String VS=
        "#version 300 es\n"+
        "layout(location=0) in vec3 aPos;\n"+
        "layout(location=1) in vec3 aNor;\n"+
        "layout(location=2) in vec3 aCol;\n"+
        "uniform mat4 uMVP; uniform mat4 uModel; uniform float uTime; uniform float uSea;\n"+
        "out vec3 vCol; out vec3 vNor; out vec3 vWorld;\n"+
        "void main(){\n"+
        " vec3 p=aPos;\n"+
        " vec4 wp=uModel*vec4(p,1.0);\n"+
        " if(uSea>0.5){ wp.y += sin(wp.x*0.55+uTime*1.6)*0.07 + cos(wp.z*0.7+uTime*1.25)*0.06; }\n"+
        " vWorld=wp.xyz;\n"+
        " vNor=normalize(mat3(uModel)*aNor);\n"+
        " vCol=aCol;\n"+
        " gl_Position=uMVP*vec4(p,1.0);\n"+
        " if(uSea>0.5){ gl_Position=uMVP*inverse(uModel)*wp; }\n"+
        "}\n";
    private static final String FS=
        "#version 300 es\n"+
        "precision mediump float;\n"+
        "in vec3 vCol; in vec3 vNor; in vec3 vWorld;\n"+
        "uniform float uEmissive; uniform float uAlpha; uniform vec3 uTint; uniform float uFlash;\n"+
        "uniform vec3 uCam; uniform vec3 uFogColor;\n"+
        "out vec4 fragColor;\n"+
        "void main(){\n"+
        " vec3 base = uTint.x>=0.0 ? uTint : vCol;\n"+
        " vec3 N=normalize(vNor);\n"+
        " vec3 L=normalize(vec3(0.45,0.8,0.55));\n"+
        " float diff=max(dot(N,L),0.0);\n"+
        " vec3 V=normalize(uCam-vWorld);\n"+
        " vec3 H=normalize(L+V);\n"+
        " float spec=pow(max(dot(N,H),0.0),42.0)*0.35;\n"+
        " float hemi=0.5+0.5*N.y;\n"+
        " vec3 col=base*(0.34+0.30*hemi+0.62*diff)+spec+base*uEmissive+vec3(uFlash*0.75);\n"+
        " float dist=length(uCam-vWorld);\n"+
        " float fog=smoothstep(26.0,68.0,dist);\n"+
        " col=mix(col,uFogColor,fog*0.75);\n"+
        " fragColor=vec4(col,uAlpha);\n"+
        "}\n";

    public void onSurfaceCreated(GL10 gl,EGLConfig cfg){
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        GLES30.glEnable(GLES30.GL_BLEND);
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA,GLES30.GL_ONE_MINUS_SRC_ALPHA);
        program=buildProgram(VS,FS);
        aPos=GLES30.glGetAttribLocation(program,"aPos");
        aNor=GLES30.glGetAttribLocation(program,"aNor");
        aCol=GLES30.glGetAttribLocation(program,"aCol");
        uMVP=GLES30.glGetUniformLocation(program,"uMVP");
        uModel=GLES30.glGetUniformLocation(program,"uModel");
        uEmissive=GLES30.glGetUniformLocation(program,"uEmissive");
        uAlpha=GLES30.glGetUniformLocation(program,"uAlpha");
        uTint=GLES30.glGetUniformLocation(program,"uTint");
        uFlash=GLES30.glGetUniformLocation(program,"uFlash");
        uTime=GLES30.glGetUniformLocation(program,"uTime");
        uSea=GLES30.glGetUniformLocation(program,"uSea");
        vbos.clear();
        lastNs=System.nanoTime();
    }
    public void onSurfaceChanged(GL10 gl,int w,int h){
        width=Math.max(2,w);height=Math.max(2,h);
        GLES30.glViewport(0,0,width,height);
    }
    public void onDrawFrame(GL10 gl){
        long now=System.nanoTime();
        float dt=Math.min(.05f,(now-lastNs)/1e9f); lastNs=now;
        Scene3D s=scene;
        if(s==null){ GLES30.glClearColor(.04f,.15f,.24f,1); GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT|GLES30.GL_DEPTH_BUFFER_BIT); return; }
        s.update(dt);
        s.render(this,(float)width/height);
        if(frameCallback!=null) frameCallback.run();
    }
    public void begin(float[] clear){
        // sky gradient via clear color (fog blends horizon)
        GLES30.glClearColor(clear[0],clear[1],clear[2],1);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT|GLES30.GL_DEPTH_BUFFER_BIT);
        GLES30.glUseProgram(program);
        Scene3D s=scene;
        if(s!=null){
            int uCam=GLES30.glGetUniformLocation(program,"uCam");
            GLES30.glUniform3f(uCam,s.camX,s.camY,s.camZ);
            int uFog=GLES30.glGetUniformLocation(program,"uFogColor");
            float[] fc=MeshBuilder.rgb(s.skyColor);
            GLES30.glUniform3f(uFog,fc[0],fc[1],fc[2]);
            GLES30.glUniform1f(uTime,s.time);
        }
    }
    public void draw(Mesh mesh,Mat4 model,Mat4 vp,float emissive,float alpha,int tint,float flash,boolean sea){
        int[] buf=vbos.get(mesh);
        if(buf==null){
            int[] ids=new int[2];
            GLES30.glGenBuffers(2,ids,0);
            // interleaved pos+nor+col
            int nv=mesh.vertexCount();
            FloatBuffer fb=ByteBuffer.allocateDirect(nv*9*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            for(int i=0;i<nv;i++){
                fb.put(mesh.pos[i*3]);fb.put(mesh.pos[i*3+1]);fb.put(mesh.pos[i*3+2]);
                fb.put(mesh.nor[i*3]);fb.put(mesh.nor[i*3+1]);fb.put(mesh.nor[i*3+2]);
                fb.put(mesh.col[i*3]);fb.put(mesh.col[i*3+1]);fb.put(mesh.col[i*3+2]);
            }
            fb.position(0);
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER,ids[0]);
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER,nv*9*4,fb,GLES30.GL_STATIC_DRAW);
            IntBuffer ib=ByteBuffer.allocateDirect(mesh.idx.length*4).order(ByteOrder.nativeOrder()).asIntBuffer();
            ib.put(mesh.idx); ib.position(0);
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER,ids[1]);
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER,mesh.idx.length*4,ib,GLES30.GL_STATIC_DRAW);
            buf=new int[]{ids[0],ids[1],mesh.idx.length};
            vbos.put(mesh,buf);
        }
        Mat4 mvp=Mat4.mul(vp,model);
        GLES30.glUniformMatrix4fv(uMVP,1,false,mvp.m,0);
        GLES30.glUniformMatrix4fv(uModel,1,false,model.m,0);
        GLES30.glUniform1f(uEmissive,emissive);
        GLES30.glUniform1f(uAlpha,alpha);
        GLES30.glUniform1f(uFlash,flash);
        if(tint>=0){ float[] t=MeshBuilder.rgb(tint); GLES30.glUniform3f(uTint,t[0],t[1],t[2]); }
        else GLES30.glUniform3f(uTint,-1,0,0);
        GLES30.glUniform1f(uSea,sea?1:0);
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER,buf[0]);
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER,buf[1]);
        GLES30.glEnableVertexAttribArray(aPos);
        GLES30.glEnableVertexAttribArray(aNor);
        GLES30.glEnableVertexAttribArray(aCol);
        GLES30.glVertexAttribPointer(aPos,3,GLES30.GL_FLOAT,false,36,0);
        GLES30.glVertexAttribPointer(aNor,3,GLES30.GL_FLOAT,false,36,12);
        GLES30.glVertexAttribPointer(aCol,3,GLES30.GL_FLOAT,false,36,24);
        if(alpha<.99f) GLES30.glDepthMask(false);
        GLES30.glDrawElements(GLES30.GL_TRIANGLES,buf[2],GLES30.GL_UNSIGNED_INT,0);
        if(alpha<.99f) GLES30.glDepthMask(true);
        GLES30.glDisableVertexAttribArray(aPos);
        GLES30.glDisableVertexAttribArray(aNor);
        GLES30.glDisableVertexAttribArray(aCol);
    }
    public void end(){}
    private int buildProgram(String vs,String fs){
        int v=compile(GLES30.GL_VERTEX_SHADER,vs), f=compile(GLES30.GL_FRAGMENT_SHADER,fs);
        int p=GLES30.glCreateProgram();
        GLES30.glAttachShader(p,v);GLES30.glAttachShader(p,f);
        GLES30.glLinkProgram(p);
        int[] ok=new int[1];GLES30.glGetProgramiv(p,GLES30.GL_LINK_STATUS,ok,0);
        if(ok[0]==0) throw new RuntimeException("GL link: "+GLES30.glGetProgramInfoLog(p));
        return p;
    }
    private int compile(int type,String src){
        int s=GLES30.glCreateShader(type);
        GLES30.glShaderSource(s,src);GLES30.glCompileShader(s);
        int[] ok=new int[1];GLES30.glGetShaderiv(s,GLES30.GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0) throw new RuntimeException("GL shader: "+GLES30.glGetShaderInfoLog(s));
        return s;
    }
}
