package com.grace.huyenthoaihactac;

import java.util.ArrayList;
import java.util.List;

/** Platform-independent 3D math + colored mesh builder (shared by Android GLES renderer and desktop render harness). */
final class Mat4 {
    final float[] m = new float[16];
    Mat4() { identity(); }
    Mat4 identity() { for (int i=0;i<16;i++) m[i]=(i%5==0)?1:0; return this; }
    Mat4 copy(Mat4 o) { System.arraycopy(o.m,0,m,0,16); return this; }
    Mat4 multiply(Mat4 o) {
        float[] a=m.clone(), b=o.m;
        for (int c=0;c<4;c++) for (int r=0;r<4;r++) {
            float s=0; for (int k=0;k<4;k++) s+=a[k*4+r]*b[c*4+k];
            m[c*4+r]=s;
        }
        return this;
    }
    static Mat4 mul(Mat4 a, Mat4 b) { return new Mat4().copy(a).multiply(b); }
    static Mat4 translate(float x,float y,float z){ Mat4 r=new Mat4(); r.m[12]=x;r.m[13]=y;r.m[14]=z; return r; }
    static Mat4 scale(float x,float y,float z){ Mat4 r=new Mat4(); r.m[0]=x;r.m[5]=y;r.m[10]=z; return r; }
    static Mat4 rotX(float a){ Mat4 r=new Mat4(); float c=(float)Math.cos(a),s=(float)Math.sin(a);
        r.m[5]=c;r.m[6]=s;r.m[9]=-s;r.m[10]=c; return r; }
    static Mat4 rotY(float a){ Mat4 r=new Mat4(); float c=(float)Math.cos(a),s=(float)Math.sin(a);
        r.m[0]=c;r.m[2]=-s;r.m[8]=s;r.m[10]=c; return r; }
    static Mat4 rotZ(float a){ Mat4 r=new Mat4(); float c=(float)Math.cos(a),s=(float)Math.sin(a);
        r.m[0]=c;r.m[1]=s;r.m[4]=-s;r.m[5]=c; return r; }
    static Mat4 trs(float x,float y,float z,float rx,float ry,float rz,float sx,float sy,float sz){
        return translate(x,y,z).multiply(rotY(ry)).multiply(rotX(rx)).multiply(rotZ(rz)).multiply(scale(sx,sy,sz));
    }
    static Mat4 perspective(float fovDeg,float aspect,float near,float far){
        Mat4 r=new Mat4(); float f=(float)(1/Math.tan(Math.toRadians(fovDeg)/2));
        r.m[0]=f/aspect; r.m[5]=f; r.m[10]=(far+near)/(near-far); r.m[11]=-1;
        r.m[14]=2*far*near/(near-far); r.m[15]=0; return r;
    }
    static Mat4 lookAt(float ex,float ey,float ez,float cx,float cy,float cz){
        float[] f=norm(cx-ex,cy-ey,cz-ez); float[] rc=cross(f,new float[]{0,1,0}); float[] r=norm(rc[0],rc[1],rc[2]); float[] u=cross(r,f);
        Mat4 m=new Mat4();
        m.m[0]=r[0];m.m[4]=r[1];m.m[8]=r[2];
        m.m[1]=u[0];m.m[5]=u[1];m.m[9]=u[2];
        m.m[2]=-f[0];m.m[6]=-f[1];m.m[10]=-f[2];
        m.m[12]=-(r[0]*ex+r[1]*ey+r[2]*ez);
        m.m[13]=-(u[0]*ex+u[1]*ey+u[2]*ez);
        m.m[14]=(f[0]*ex+f[1]*ey+f[2]*ez);
        return m;
    }
    static float[] cross(float[] a,float[] b){return new float[]{a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]};}
    static float[] norm(float x,float y,float z){float l=(float)Math.sqrt(x*x+y*y+z*z);if(l==0)l=1;return new float[]{x/l,y/l,z/l};}
    float[] transformPoint(float x,float y,float z){
        return new float[]{m[0]*x+m[4]*y+m[8]*z+m[12], m[1]*x+m[5]*y+m[9]*z+m[13],
                           m[2]*x+m[6]*y+m[10]*z+m[14], m[3]*x+m[7]*y+m[11]*z+m[15]};
    }
    float[] transformDir(float x,float y,float z){
        float[] r={m[0]*x+m[4]*y+m[8]*z, m[1]*x+m[5]*y+m[9]*z, m[2]*x+m[6]*y+m[10]*z};
        return norm(r[0],r[1],r[2]);
    }
}

final class Mesh {
    float[] pos, nor, col; int[] idx;
    Mesh(List<Float> p,List<Float> n,List<Float> c,List<Integer> i){
        pos=new float[p.size()]; nor=new float[n.size()]; col=new float[c.size()]; idx=new int[i.size()];
        for(int k=0;k<p.size();k++)pos[k]=p.get(k);
        for(int k=0;k<n.size();k++)nor[k]=n.get(k);
        for(int k=0;k<c.size();k++)col[k]=c.get(k);
        for(int k=0;k<i.size();k++)idx[k]=i.get(k);
    }
    int vertexCount(){return pos.length/3;}
}

final class MeshBuilder {
    final List<Float> p=new ArrayList<>(), n=new ArrayList<>(), c=new ArrayList<>();
    final List<Integer> idx=new ArrayList<>();
    private Mat4 cur=new Mat4();
    MeshBuilder push(Mat4 m){ cur=Mat4.mul(cur,m); return this; }
    MeshBuilder pop(Mat4 saved){ cur=saved; return this; }
    Mat4 save(){ return new Mat4().copy(cur); }
    static float[] rgb(int color){ return new float[]{((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f}; }
    static int hex(String s){ return Integer.parseInt(s.substring(1),16); }
    private int vert(float x,float y,float z,float nx,float ny,float nz,int color){
        float[] tp=cur.transformPoint(x,y,z), tn=cur.transformDir(nx,ny,nz), cc=rgb(color);
        p.add(tp[0]);p.add(tp[1]);p.add(tp[2]); n.add(tn[0]);n.add(tn[1]);n.add(tn[2]);
        c.add(cc[0]);c.add(cc[1]);c.add(cc[2]);
        return p.size()/3-1;
    }
    private void tri(int a,int b,int d){ idx.add(a);idx.add(b);idx.add(d); }
    private void quad(int a,int b,int d,int e){ tri(a,b,d); tri(a,d,e); }

    MeshBuilder sphere(float r,int color){ return sphere(r,color,18,13); }
    MeshBuilder sphere(float r,int color,int w,int h){
        int base=p.size()/3;
        for(int j=0;j<=h;j++){ double phi=Math.PI*j/h;
            for(int i=0;i<=w;i++){ double th=2*Math.PI*i/w;
                float x=(float)(r*Math.sin(phi)*Math.cos(th)), y=(float)(r*Math.cos(phi)),
                      z=(float)(r*Math.sin(phi)*Math.sin(th));
                vert(x,y,z,x/r,y/r,z/r,color);
            } }
        for(int j=0;j<h;j++) for(int i=0;i<w;i++){
            int a=base+j*(w+1)+i,b=a+1,d=a+w+1,e=d+1; quad(a,d,e,b); }
        return this;
    }
    MeshBuilder cylinder(float rt,float rb,float h,int color){ return cylinder(rt,rb,h,color,16,true); }
    MeshBuilder cylinder(float rt,float rb,float h,int color,int seg,boolean caps){
        int base=p.size()/3;
        for(int j=0;j<=1;j++){ float y=j==0?-h/2:h/2, r=j==0?rb:rt;
            for(int i=0;i<=seg;i++){ double th=2*Math.PI*i/seg;
                float x=(float)(r*Math.cos(th)), z=(float)(r*Math.sin(th));
                float ny=(rb-rt)/h; float[] nn=Mat4.norm((float)Math.cos(th),ny,(float)Math.sin(th));
                vert(x,y,z,nn[0],nn[1],nn[2],color); } }
        for(int i=0;i<seg;i++){ int a=base+i,b=a+1,d=a+seg+1,e=d+1; quad(a,b,e,d); }
        if(caps){
            int ct=vert(0,h/2,0,0,1,0,color), cb=vert(0,-h/2,0,0,-1,0,color);
            for(int i=0;i<seg;i++){ tri(ct,base+seg+1+i+1,base+seg+1+i); tri(cb,base+i,base+i+1); }
        }
        return this;
    }
    MeshBuilder cone(float r,float h,int color){ return cylinder(0.001f,r,h,color,16,true); }
    MeshBuilder cone(float r,float h,int color,int seg){ return cylinder(0.001f,r,h,color,seg,true); }
    MeshBuilder capsule(float r,float len,int color){
        Mat4 s=save();
        push(Mat4.translate(0,len/2,0)); sphere(r,color,16,11); pop(s); s=save();
        push(Mat4.translate(0,-len/2,0)); sphere(r,color,16,11); pop(s);
        cylinder(r,r,len,color,16,false);
        return this;
    }
    MeshBuilder box(float x,float y,float z,int color){
        float hx=x/2,hy=y/2,hz=z/2;
        float[][] faces={ // nx,ny,nz, 4 corners
            {0,0,1,-hx,-hy,hz, hx,-hy,hz, hx,hy,hz, -hx,hy,hz},
            {0,0,-1,hx,-hy,-hz, -hx,-hy,-hz, -hx,hy,-hz, hx,hy,-hz},
            {1,0,0,hx,-hy,hz, hx,-hy,-hz, hx,hy,-hz, hx,hy,hz},
            {-1,0,0,-hx,-hy,-hz, -hx,-hy,hz, -hx,hy,hz, -hx,hy,-hz},
            {0,1,0,-hx,hy,hz, hx,hy,hz, hx,hy,-hz, -hx,hy,-hz},
            {0,-1,0,-hx,-hy,-hz, hx,-hy,-hz, hx,-hy,hz, -hx,-hy,hz}};
        for(float[] f:faces){ int[] v=new int[4];
            for(int i=0;i<4;i++) v[i]=vert(f[3+i*3],f[4+i*3],f[5+i*3],f[0],f[1],f[2],color);
            quad(v[0],v[1],v[2],v[3]); }
        return this;
    }
    MeshBuilder torus(float r,float t,int color){ return torus(r,t,color,Math.PI*2); }
    MeshBuilder torus(float r,float t,int color,double arc){
        int w=26,h=10,base=p.size()/3;
        for(int j=0;j<=w;j++){ double u=arc*j/w;
            for(int i=0;i<=h;i++){ double v=2*Math.PI*i/h;
                float cx=(float)(r*Math.cos(u)), cy=(float)(r*Math.sin(u));
                float x=(float)((r+t*Math.cos(v))*Math.cos(u)), y=(float)((r+t*Math.cos(v))*Math.sin(u)),
                      z=(float)(t*Math.sin(v));
                float[] nn=Mat4.norm(x-cx,y-cy,z);
                vert(x,y,z,nn[0],nn[1],nn[2],color); } }
        for(int j=0;j<w;j++) for(int i=0;i<h;i++){
            int a=base+j*(h+1)+i,b=a+h+1,d=a+1,e=b+1; quad(a,b,e,d); }
        return this;
    }
    /** Flat bent sail/flag plane in XY, bulging +Z. */
    MeshBuilder sail(float w,float h,float bulge,int color,int stripe){
        int segX=10,segY=7,base=p.size()/3;
        for(int j=0;j<=segY;j++) for(int i=0;i<=segX;i++){
            float x=-w/2+w*i/segX, y=-h/2+h*j/segY;
            float z=(float)(Math.sin(Math.PI*i/segX)*bulge*(1-Math.abs(y)/(h*.75)));
            int col=(j%2==0)?color:stripe;
            vert(x,y,z,0,0,1,col); }
        for(int j=0;j<segY;j++) for(int i=0;i<segX;i++){
            int a=base+j*(segX+1)+i,b=a+1,d=a+segX+1,e=d+1; quad(a,b,e,d); quad(a,e,b,d); }
        return this;
    }
    MeshBuilder disc(float r,int color){ return cylinder(r,r,.03f,color,28,true); }
    Mesh build(){ return new Mesh(p,n,c,idx); }
    boolean empty(){ return idx.isEmpty(); }
}
