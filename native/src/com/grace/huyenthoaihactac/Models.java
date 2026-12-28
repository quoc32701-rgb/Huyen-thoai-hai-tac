package com.grace.huyenthoaihactac;

import java.util.*;

/** Original layered 3D hero models (segment-animated) + environments. No copied characters/assets. */
final class Look {
    int skin,hair,outfit,accent; String hat,weapon,body; boolean female,beard,core; int hairStyle,seed;
    String key(){ return body+"|"+female+"|"+hairStyle+"|"+hat+"|"+weapon+"|"+skin+"|"+hair+"|"+outfit+"|"+accent+"|"+beard; }
}
final class Part {
    String name,parent; Mesh mesh; float px,py,pz;
    Part(String n,String par,Mesh m,float x,float y,float z){name=n;parent=par;mesh=m;px=x;py=y;pz=z;}
}

final class Models {
    static final int[] SKINS={0xf2c79b,0xe8b088,0xd99a6c,0xb97a4e,0x8d5a33,0xf7d7b5,0xa8d8c8,0xc9b8e8};
    static final int[] HAIRC={0x1f2937,0x7c2d12,0xb45309,0xdc2626,0xf59e0b,0xe5e7eb,0x2563eb,0x7c3aed,0x059669,0xdb2777,0x0ea5e9,0x78350f};
    static final int[] OUTFITC={0x0f766e,0xb91c1c,0x1d4ed8,0x7c2d12,0x4d7c0f,0x86198f,0x0e7490,0x92400e,0x334155,0xbe123c,0x065f46,0x6d28d9};
    static final Map<String,Object[]> CORE_LOOK=new HashMap<>();
    static void cl(String id,int skin,int hair,int out,int acc,String hat,String wep,String body,boolean f){
        CORE_LOOK.put(id,new Object[]{skin,hair,out,acc,hat,wep,body,f}); }
    static {
        cl("quoc",0xf2c79b,0x1f2937,0x0f766e,0xf5c451,"captain","sword","man",false);
        cl("hongli",0xf7d7b5,0xdc2626,0x7f1d1d,0xf5c451,"none","dual","woman",true);
        cl("baotu",0xe8b088,0x78350f,0xf8fafc,0xb91c1c,"chef","anchor","giant",false);
        cl("tinhha",0xf7d7b5,0x2563eb,0x1e3a8a,0xfde68a,"star","staff","woman",true);
        cl("khaiba",0xd99a6c,0x111827,0x334155,0xb45309,"goggles","gun","man",false);
        cl("moclan",0xe8b088,0x7c2d12,0x92400e,0xf59e0b,"bandana","hammer","woman",true);
        cl("thanhduoc",0xf2c79b,0x059669,0x065f46,0xa7f3d0,"leaf","staff","woman",true);
        cl("camca",0xf2c79b,0xb45309,0x0e7490,0xf5c451,"none","lute","man",false);
        cl("laithien",0xe8b088,0xe5e7eb,0x312e81,0xfacc15,"none","staff","man",false);
        cl("banghau",0xf7d7b5,0xbae6fd,0xe0f2fe,0x38bdf8,"icecrown","staff","woman",true);
        cl("hoatam",0xb97a4e,0x111827,0xb91c1c,0xfb923c,"bandana","fist","man",false);
        cl("daquy",0xd99a6c,0x111827,0x1f2937,0xa855f7,"mask","dagger","man",false);
        cl("kimphung",0xf2c79b,0xf59e0b,0xf8fafc,0xf5c451,"admiral","sword","woman",true);
        cl("laongu",0xd99a6c,0xe5e7eb,0x0e7490,0xa5f3fc,"straw","staff","old",false);
        cl("satco",0xcbd5e1,0x64748b,0x475569,0x38bdf8,"antenna","fist","robot",false);
        cl("ngocnu",0xa8d8c8,0x0ea5e9,0x0f766e,0xf9a8d4,"pearl","staff","mermaid",true);
        cl("vutieu",0xf2c79b,0x059669,0x4d7c0f,0xfde68a,"feather","bow","woman",true);
        cl("kimbao",0xe8b088,0x78350f,0x713f12,0xf5c451,"tricorn","gun","man",false);
        cl("dienquang",0xf7d7b5,0xfacc15,0x1d4ed8,0xfef08a,"none","sword","man",false);
        cl("docco",0xf7d7b5,0x7c3aed,0x3b0764,0xc084fc,"hood","staff","woman",true);
        cl("thietson",0x8d5a33,0x111827,0x334155,0x94a3b8,"helm","shield","giant",false);
        cl("phongvu",0xf7d7b5,0xdb2777,0x831843,0xf9a8d4,"feather","fan","woman",true);
        cl("phaothu",0xb97a4e,0x7c2d12,0x7c2d12,0xfb923c,"goggles","cannon","man",false);
        cl("cotuong",0xe5e7eb,0x111827,0x111827,0xa855f7,"tricorn","sword","skeleton",false);
    }
    static Look look(Hero h){
        Look L=new Look();
        Object[] c=CORE_LOOK.get(h.id);
        if(c!=null){ L.skin=(int)c[0];L.hair=(int)c[1];L.outfit=(int)c[2];L.accent=(int)c[3];
            L.hat=(String)c[4];L.weapon=(String)c[5];L.body=(String)c[6];L.female=(boolean)c[7];
            L.hairStyle=h.core%8; L.core=true; L.seed=h.core;
            L.beard=h.id.equals("baotu")||h.id.equals("laongu")||h.id.equals("phaothu");
            return L; }
        Rng r=new Rng(h.seed);
        L.skin=SKINS[r.range(SKINS.length)]; L.hair=HAIRC[r.range(HAIRC.length)];
        L.outfit=OUTFITC[r.range(OUTFITC.length)]; L.accent=OUTFITC[r.range(OUTFITC.length)];
        L.female=r.next()<.42; L.hairStyle=r.range(8); int hatI=r.range(7);
        L.beard=!L.female&&r.next()<.3; L.seed=h.seed;
        String title=h.title;
        L.body=L.female?"woman":"man";
        if(title.contains("Khổng lồ"))L.body="giant";
        else if(title.contains("Người cá"))L.body="mermaid";
        else if(title.contains("Hiền giả"))L.body="old";
        else if(r.next()<.08)L.body="kid";
        String[][] wa={{"Kiếm sĩ","sword"},{"Xạ thủ","gun"},{"Pháo thủ","cannon"},{"Pháp sư biển","staff"},
            {"Bác sĩ","staff"},{"Dược sư","staff"},{"Sát thủ","dagger"},{"Võ sĩ","fist"},
            {"Thợ đóng tàu","hammer"},{"Đầu bếp","anchor"},{"Nhạc công","lute"},{"Thuần thú sư","bow"},
            {"Đô đốc","sword"},{"Thuyền trưởng","sword"},{"Hoa tiêu","staff"},{"Kỹ sư","cannon"},
            {"Thợ săn kho báu","gun"},{"Hiền giả","staff"},{"Người cá gốc","staff"},{"Khổng lồ gốc","shield"}};
        L.weapon="sword";
        for(String[] w:wa) if(title.startsWith(w[0])) L.weapon=w[1];
        if(h.role.equals("tank")&&L.weapon.equals("sword")) L.weapon="shield";
        L.hat=new String[]{"none","tricorn","bandana","straw","bandana","goggles","crown"}[hatI];
        return L;
    }

    /* transform helpers */
    static void at(MeshBuilder b,float x,float y,float z,Runnable r){
        Mat4 s=b.save(); b.push(Mat4.translate(x,y,z)); r.run(); b.pop(s); }
    static void trs(MeshBuilder b,float x,float y,float z,float rx,float ry,float rz,
                    float sx,float sy,float sz,Runnable r){
        Mat4 s=b.save(); b.push(Mat4.trs(x,y,z,rx,ry,rz,sx,sy,sz)); r.run(); b.pop(s); }

    static void weapon(MeshBuilder b,String kind,int accent,int elColor){
        int steel=0xdbe7f3,gold=0xf5c451,wood=0x7c4a21,dark=0x26303c;
        java.util.function.Consumer<Float> blade=len->{
            trs(b,0,0,0,0,0,-.25f,1,1,1,()->{
                at(b,0,len/2+.12f,0,()->b.box(.035f,len,.11f,steel));
                trs(b,0,len+.18f,0,0,(float)Math.PI/4,0,1,1,.45f,()->b.cone(.055f,.16f,steel,4));
                at(b,0,.1f,0,()->b.box(.05f,.045f,.3f,gold));
                at(b,0,0,0,()->b.cylinder(.032f,.032f,.2f,wood,10,true));
                at(b,0,-.12f,0,()->b.sphere(.05f,gold,10,8));
            }); };
        switch(kind){
            case "sword": blade.accept(.82f); break;
            case "dagger": blade.accept(.5f); break;
            case "dual": blade.accept(.8f); break;
            case "gun": trs(b,0,0,0,0,0,-1.25f,1,1,1,()->{
                at(b,0,.3f,0,()->b.cylinder(.045f,.055f,.55f,dark,12,true));
                at(b,0,-.02f,0,()->b.box(.09f,.22f,.13f,wood));
                at(b,0,.12f,0,()->b.cylinder(.07f,.07f,.14f,gold,12,true)); }); break;
            case "cannon": trs(b,0,0,0,0,0,-.9f,1,1,1,()->{
                at(b,0,.34f,0,()->b.cylinder(.13f,.17f,.78f,dark,18,true));
                trs(b,0,.72f,0,(float)Math.PI/2,0,0,1,1,1,()->b.torus(.14f,.035f,gold));
                at(b,0,-.08f,0,()->b.sphere(.11f,dark,12,10)); }); break;
            case "staff": trs(b,0,0,0,0,0,-.12f,1,1,1,()->{
                at(b,0,.45f,0,()->b.cylinder(.03f,.038f,1.35f,wood,10,true));
                at(b,0,1.22f,0,()->b.sphere(.13f,elColor,16,12));
                trs(b,0,1.22f,0,.5f,0,0,1,1,1,()->b.torus(.19f,.025f,gold)); }); break;
            case "shield": {
                trs(b,0,.25f,0,0,0,(float)Math.PI/2,1,1,1,()->b.cylinder(.42f,.42f,.07f,accent,24,true));
                trs(b,.06f,.25f,0,0,0,0,.6f,1,1,()->b.sphere(.13f,gold,14,10));
                trs(b,0,.25f,0,0,(float)Math.PI/2,0,1,1,1,()->b.torus(.42f,.035f,gold)); } break;
            case "anchor": {
                at(b,0,.3f,0,()->b.cylinder(.045f,.045f,.95f,dark,10,true));
                at(b,0,.86f,0,()->b.torus(.13f,.035f,dark));
                trs(b,0,.05f,0,0,0,(float)Math.PI,1,1,1,()->b.torus(.34f,.05f,dark,Math.PI));
                at(b,0,.68f,0,()->b.box(.5f,.07f,.07f,dark)); } break;
            case "hammer": trs(b,0,0,0,0,0,-.35f,1,1,1,()->{
                at(b,0,.3f,0,()->b.cylinder(.04f,.045f,.8f,wood,10,true));
                at(b,0,.78f,0,()->b.box(.34f,.24f,.24f,steel));
                at(b,0,.78f,0,()->b.box(.36f,.08f,.26f,gold)); }); break;
            case "bow": trs(b,0,.35f,0,0,0,(float)(Math.PI*.92),1,1,1,
                ()->b.torus(.5f,.035f,wood,Math.PI*1.15)); break;
            case "lute": trs(b,0,0,0,0,0,-.5f,1,1,1,()->{
                trs(b,0,.12f,0,0,0,0,.85f,1.15f,.45f,()->b.sphere(.26f,0xb45309,16,12));
                at(b,.16f,.55f,0,()->b.box(.07f,.55f,.05f,wood)); }); break;
            case "fan": for(int i=0;i<5;i++){ final int ii=i;
                trs(b,0,0,0,0,0,(ii-2)*.3f,1,1,1,()->at(b,0,.3f,0,()->b.box(.03f,.55f,.16f,accent))); } break;
            case "fist": trs(b,0,.05f,0,0,0,0,1,1.15f,1.1f,()->b.sphere(.17f,accent,14,10)); break;
            default: blade.accept(.8f);
        }
    }

    /** Segments: legL,legR,torso,armL,foreL,armR,foreR,head (+ring). Pivots in parent space. */
    static List<Part> heroParts(Hero h){
        Look L=look(h); int el=Data.EL_C[Data.elIdx(h.el)];
        int gold=0xf5c451,dark=0x26303c,white=0xf8fafc;
        boolean giant=L.body.equals("giant"),kid=L.body.equals("kid"),
                mermaid=L.body.equals("mermaid"),robot=L.body.equals("robot"),skel=L.body.equals("skeleton");
        float S=giant?1.32f:kid?.78f:1f, W=giant?1.35f:L.female?.88f:1.05f;
        List<Part> parts=new ArrayList<>();
        /* legs / tail (root space, scaled by S in actor matrix) */
        if(mermaid){
            MeshBuilder b=new MeshBuilder();
            trs(b,0,.34f,0,(float)Math.PI,0,0,1,1,1,()->b.cone(.3f,.85f,0x0e7490,18));
            trs(b,0,.02f,0,0,0,0,1.5f,.7f,.18f,()->b.cone(.34f,.42f,0x38bdf8,4));
            parts.add(new Part("tail",null,b.build(),0,0,0));
        } else for(int side=0;side<2;side++){
            float sx=side==0?-1:1; MeshBuilder b=new MeshBuilder();
            int pants=robot?0x64748b:(L.female?0x334155:L.outfit);
            at(b,0,-.26f,0,()->b.capsule(.105f*W,.34f,pants));
            at(b,0,-.52f,0,()->b.cylinder(.11f*W,.13f*W,.22f,dark,12,true));
            at(b,0,-.6f,.07f,()->b.box(.17f*W,.09f,.3f,dark));
            at(b,0,-.42f,0,()->b.cylinder(.135f*W,.135f*W,.09f,L.accent,12,true));
            parts.add(new Part(side==0?"legL":"legR",null,b.build(),sx*.14f*W,.62f,0));
        }
        /* torso */
        { MeshBuilder b=new MeshBuilder();
          trs(b,0,.3f,0,0,0,0,1,1,.78f,()->b.capsule(.27f*W,.34f,robot?0x94a3b8:L.outfit));
          if(h.role.equals("tank")||robot)
              trs(b,0,.36f,.05f,0,0,0,1,1.05f,.62f,()->b.sphere(.29f*W,0xaebfd2,18,12));
          trs(b,0,.28f,.1f,0,0,0,1,1,.55f,()->b.capsule(.19f*W,.3f,white));
          trs(b,0,-.02f,-.03f,0,0,0,1,1,.8f,()->b.cylinder(.3f*W,.46f*W,.52f,L.outfit,18,true));
          if(L.female&&!giant)
              trs(b,0,.02f,0,(float)Math.PI,0,0,1,1,.85f,()->b.cone(.42f,.42f,L.accent,18));
          trs(b,0,.08f,0,0,0,0,1,1,.8f,()->b.cylinder(.3f*W,.31f*W,.13f,dark,18,true));
          at(b,0,.08f,.26f,()->b.box(.14f,.11f,.04f,gold));
          trs(b,0,.32f,.24f,0,0,.65f,1,1,1,()->b.box(.13f,.62f,.03f,L.accent));
          for(int i=0;i<3;i++){ final int ii=i; at(b,.09f,.44f-ii*.15f,.25f,()->b.sphere(.032f,gold,8,6)); }
          trs(b,0,.58f,0,(float)(Math.PI/2.25),0,0,1,1,1,()->b.torus(.19f,.055f,L.accent));
          for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
              trs(b,sxx*.3f*W,.55f,0,0,0,0,1.15f,.45f,1,()->b.sphere(.13f,gold,12,8)); }
          if(L.core&&(h.rarity>=5||h.id.equals("quoc"))){
              trs(b,0,.12f,-.3f,.14f,0,0,1,1,1,()->b.box(.62f,.95f,.035f,L.outfit));
              trs(b,0,-.34f,-.37f,.14f,0,0,1,1,1,()->b.box(.64f,.07f,.04f,gold)); }
          if(robot) at(b,0,.38f,.26f,()->b.sphere(.11f,0x38bdf8,14,10));
          parts.add(new Part("torso",null,b.build(),0,.62f,0));
        }
        /* arms */
        for(int side=0;side<2;side++){
            float sx=side==0?-1:1;
            MeshBuilder up=new MeshBuilder();
            at(up,0,-.17f,0,()->up.capsule(.095f*W,.24f,L.outfit));
            parts.add(new Part(side==0?"armL":"armR","torso",up.build(),sx*.32f*W,.52f,0));
            MeshBuilder fo=new MeshBuilder();
            at(fo,0,-.14f,0,()->fo.capsule(.08f*W,.2f,L.skin));
            at(fo,0,-.32f,0,()->fo.sphere(.095f,L.skin,12,10));
            at(fo,0,-.24f,0,()->fo.cylinder(.105f,.105f,.1f,white,12,true));
            boolean mainHand=side==1;
            if(mainHand||L.weapon.equals("dual")||L.weapon.equals("fist")){
                String wk=mainHand?L.weapon:(L.weapon.equals("dual")?"sword":"fist");
                float wx=0,wy=-.34f,wz=.02f;
                if(wk.equals("shield")||wk.equals("anchor")){ wx=-.05f;wy=-.3f;wz=.12f; }
                final float fx=wx,fy=wy,fz=wz;
                at(fo,fx,fy,fz,()->weapon(fo,wk,L.accent,el));
            }
            parts.add(new Part(side==0?"foreL":"foreR",side==0?"armL":"armR",fo.build(),0,-.34f,0));
        }
        /* head */
        { MeshBuilder b=new MeshBuilder();
          int face=skel?white:L.skin;
          trs(b,0,.16f,0,0,0,0,.94f,1.02f,.92f,()->b.sphere(.315f,face,24,18));
          trs(b,0,-.02f,.06f,0,0,0,.9f,.75f,.85f,()->b.sphere(.2f,face,16,12));
          for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
              trs(b,sxx*.29f,.14f,0,0,0,0,.45f,.8f,.6f,()->b.sphere(.07f,L.skin,10,8));
              trs(b,sxx*.115f,.19f,.285f,0,0,0,.8f,1.35f,.45f,()->b.sphere(.052f,0x17202b,12,10));
              at(b,sxx*.1f,.225f,.32f,()->b.sphere(.018f,white,8,6));
              trs(b,sxx*.115f,.295f,.295f,0,0,sxx*-.18f,1,1,1,()->b.box(.11f,.022f,.02f,L.hair));
              if(L.female) trs(b,sxx*.19f,.06f,.24f,0,0,0,1,.55f,.35f,()->b.sphere(.05f,0xf9a8d4,10,8));
          }
          trs(b,0,.1f,.3f,(float)(Math.PI/2.3),0,0,1,1,1,()->b.cone(.03f,.07f,L.skin,8));
          trs(b,0,.015f,.285f,-.25f,0,(float)Math.PI,1,1,1,
              ()->b.torus(.055f,.014f,L.female?0xbe123c:0x9a3412,Math.PI));
          if(L.beard) trs(b,0,-.12f,.1f,(float)Math.PI,0,0,1,1,.72f,()->b.cone(.24f,.42f,L.hair,16));
          if(skel){ for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
                trs(b,sxx*.115f,.19f,.26f,0,0,0,1,1,.4f,()->b.sphere(.075f,0x111827,12,10));
                at(b,sxx*.115f,.19f,.3f,()->b.sphere(.025f,0xc084fc,8,6)); }
              for(int i=-2;i<=2;i++){ final int ii=i; at(b,ii*.055f,-.03f,.27f,()->b.box(.035f,.09f,.02f,white)); } }
          if(robot){ at(b,0,.2f,.26f,()->b.box(.42f,.13f,.06f,0x0f172a));
              for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
                  at(b,sxx*.11f,.2f,.3f,()->b.sphere(.035f,0x38bdf8,10,8)); } }
          /* hair */
          trs(b,0,.37f,-.045f,0,0,0,.98f,.88f,.98f,()->b.sphere(.335f,L.hair,22,16));
          int hs=L.hairStyle;
          if(hs==1||(L.female&&hs%2==0)){
              trs(b,0,-.08f,-.2f,0,0,0,1,1,.55f,()->b.capsule(.27f,.55f,L.hair));
              for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
                  at(b,sxx*.29f,-.05f,.02f,()->b.capsule(.09f,.4f,L.hair)); }
          } else if(hs==2){
              trs(b,0,.05f,-.36f,.5f,0,0,1,1,1,()->b.capsule(.1f,.5f,L.hair));
              at(b,0,.52f,-.24f,()->b.sphere(.09f,L.accent,10,8));
          } else if(hs==3){
              for(int i=0;i<7;i++){ double a=(i/6.0-.5)*1.7;
                  trs(b,(float)(Math.sin(a)*.24),.62f,(float)(Math.cos(a)*.1-.05),0,0,(float)(-a*.8),1,1,1,
                      ()->b.cone(.09f,.34f,L.hair,8)); }
          } else if(hs==4){
              at(b,0,.66f,-.08f,()->b.sphere(.14f,L.hair,12,10));
              trs(b,0,.66f,-.08f,0,0,(float)(Math.PI/2.3),1,1,1,()->b.cylinder(.018f,.018f,.5f,gold,8,true));
          } else if(hs==5){
              trs(b,0,.54f,.24f,-.3f,0,0,1,1,1,()->b.box(.5f,.16f,.08f,L.hair));
          } else if(hs==6){
              for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
                  at(b,sxx*.3f,.54f,0,()->b.sphere(.13f,L.hair,12,10)); }
          } else if(hs==7){
              at(b,0,.7f,-.02f,()->b.box(.14f,.42f,.5f,L.hair));
          }
          if(h.id.equals("laithien"))
              for(int i=0;i<9;i++){ double a=(i/8.0-.5)*2;
                  trs(b,(float)(Math.sin(a)*.27),.66f,-.02f,0,0,(float)(-a),1,1,1,
                      ()->b.cone(.08f,.4f,L.hair,7)); }
          /* hat */
          float hy=.42f;
          switch(L.hat){
              case "captain": case "tricorn": case "admiral": {
                  int hc=L.hat.equals("admiral")?white:dark;
                  trs(b,0,hy+.02f,0,0,0,0,1,1,.82f,()->b.cylinder(.46f,.48f,.05f,hc,24,true));
                  trs(b,0,hy+.14f,0,0,0,0,1,1,.85f,()->b.cylinder(.27f,.32f,.22f,hc,20,true));
                  trs(b,0,hy+.05f,0,(float)Math.PI/2,0,0,1,1,1,()->b.torus(.3f,.035f,gold));
                  trs(b,0,hy+.16f,.28f,0,0,0,1,1,.45f,()->b.sphere(.07f,gold,12,10));
                  if(L.hat.equals("admiral"))
                      trs(b,.24f,hy+.34f,0,0,0,-.5f,1,1,1,()->b.cone(.09f,.4f,white,8));
                  break; }
              case "bandana":
                  trs(b,0,hy+.08f,-.02f,0,0,0,1,.72f,1,()->b.sphere(.34f,L.accent,20,12));
                  trs(b,.3f,hy-.05f,-.1f,0,0,2.4f,1,1,1,()->b.cone(.09f,.3f,L.accent,8));
                  break;
              case "straw":
                  at(b,0,hy+.02f,0,()->b.cylinder(.5f,.52f,.035f,0xd9a441,24,true));
                  at(b,0,hy+.13f,0,()->b.cone(.3f,.24f,0xe5b95c,20));
                  break;
              case "chef":
                  at(b,0,hy+.1f,0,()->b.cylinder(.3f,.32f,.2f,white,18,true));
                  at(b,0,hy+.3f,0,()->b.sphere(.3f,white,16,12));
                  break;
              case "goggles":
                  for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
                      at(b,sxx*.13f,hy+.12f,.27f,()->b.torus(.1f,.03f,0xb45309));
                      trs(b,sxx*.13f,hy+.12f,.27f,(float)Math.PI/2,0,0,1,1,1,
                          ()->b.cylinder(.085f,.085f,.02f,0x7dd3fc,16,true)); }
                  at(b,0,hy+.12f,.27f,()->b.box(.14f,.04f,.03f,dark));
                  break;
              case "crown": case "icecrown": {
                  int cm=L.hat.equals("crown")?gold:0xbae6fd;
                  at(b,0,hy+.08f,0,()->b.cylinder(.3f,.32f,.14f,cm,18,true));
                  for(int i=0;i<6;i++){ double a=i/6.0*Math.PI*2;
                      at(b,(float)(Math.cos(a)*.27),hy+.26f,(float)(Math.sin(a)*.27),
                          ()->b.cone(.06f,.24f,cm,6)); }
                  at(b,0,hy+.1f,.31f,()->b.sphere(.06f,el,10,8));
                  break; }
              case "mask":
                  trs(b,.1f,.02f,.13f,0,0,0,.75f,1,.62f,()->b.sphere(.3f,white,18,12));
                  at(b,.16f,.08f,.36f,()->b.sphere(.04f,0xa855f7,10,8));
                  break;
              case "hood":
                  trs(b,0,hy+.18f,-.06f,0,0,0,1,1,.9f,()->b.cone(.44f,.72f,L.outfit,18));
                  break;
              case "helm":
                  trs(b,0,hy+.1f,-.02f,0,0,0,1,.85f,1,()->b.sphere(.36f,0x94a3b8,20,14));
                  for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
                      trs(b,sxx*.38f,hy+.2f,0,0,0,sxx*-1.15f,1,1,1,()->b.cone(.07f,.34f,white,8)); }
                  break;
              case "antenna":
                  at(b,0,hy+.3f,0,()->b.cylinder(.015f,.015f,.4f,dark,6,true));
                  at(b,0,hy+.52f,0,()->b.sphere(.055f,0xf87171,10,8));
                  break;
              case "pearl": case "star": case "feather": case "leaf":
                  trs(b,.28f,hy+.24f,0,0,0,-.65f,1,1,1,
                      ()->b.cone(.07f,.36f,L.hat.equals("leaf")?0x22c55e:L.accent,7));
                  at(b,.24f,hy+.06f,.18f,()->b.sphere(.055f,gold,10,8));
                  break;
              default: break;
          }
          parts.add(new Part("head","torso",b.build(),0,.66f,0));
        }
        /* aura ring + base disc (root) */
        { MeshBuilder b=new MeshBuilder();
          trs(b,0,.03f,0,(float)Math.PI/2,0,0,1,1,1,()->b.torus(.52f,.035f,el));
          at(b,0,.015f,0,()->b.cylinder(.5f,.54f,.035f,0x0b2a44,28,true));
          parts.add(new Part("ring",null,b.build(),0,0,0));
        }
        for(Part p:parts){ p.px*=S;p.py*=S;p.pz*=S; }
        return parts;
    }
    static float heroScale(Hero h){ Look L=look(h);
        return L.body.equals("giant")?1.32f:L.body.equals("kid")?.78f:1f; }

    /* ===== environments (merged static meshes) ===== */
    static Mesh seaMesh(){
        MeshBuilder b=new MeshBuilder();
        // segmented plane for vertex waves (shader animates by world xz)
        int seg=28; float size=130;
        // build manually via boxes grid would be heavy; use sail-like grid through disc trick:
        // simple: big thin cylinder disc
        at(b,0,-.55f,0,()->b.cylinder(46,46,.2f,0x146b9e,40,true));
        return b.build();
    }
    static void palm(MeshBuilder b,float x,float z,float s,float lean){
        trs(b,x,0,z,0,0,lean,s,s,s,()->{
            for(int i=0;i<5;i++){ final int ii=i;
                trs(b,ii*ii*.055f,.36f+ii*.68f,0,0,0,-ii*.07f,1,1,1,
                    ()->b.cylinder(.14f-ii*.012f,.16f-ii*.012f,.72f,0x8a613c,10,true)); }
            for(int i=0;i<8;i++){ double a=i/8.0*Math.PI*2; final int ii=i;
                trs(b,1.15f+(float)(Math.cos(a)*.95),3.73f,(float)(Math.sin(a)*.95),
                    0,(float)(-a),(float)(Math.PI/2.25),1,1,.22f,
                    ()->b.cone(.3f,2.15f,ii%2==0?0x2e9e4f:0x3cb85c,6)); }
            for(int i=0;i<3;i++){ final int ii=i;
                at(b,1.02f+ii*.24f,3.28f,(ii-1)*.2f,()->b.sphere(.17f,0x6b4423,10,8)); }
        });
    }
    static void barrel(MeshBuilder b,float x,float z,float s){
        trs(b,x,0,z,0,0,0,s,s,s,()->{
            at(b,0,.41f,0,()->b.cylinder(.34f,.3f,.82f,0x96662f,16,true));
            for(float y:new float[]{.14f,.68f})
                trs(b,0,y,0,(float)Math.PI/2,0,0,1,1,1,()->b.torus(.335f,.028f,0x3a4654));
        });
    }
    static void crate(MeshBuilder b,float x,float z,float ry){
        trs(b,x,0,z,0,ry,0,1,1,1,()->{
            at(b,0,.39f,0,()->b.box(.78f,.78f,.78f,0x96662f));
            at(b,0,.78f,0,()->b.box(.84f,.09f,.84f,0x6e4520));
        });
    }
    static void mast(MeshBuilder b,float x,float z,float h,int sailColor){
        trs(b,x,0,z,0,0,0,1,1,1,()->{
            at(b,0,h/2,0,()->b.cylinder(.13f,.19f,h,0x6e4520,12,true));
            trs(b,0,h-1.1f,0,0,0,(float)Math.PI/2,1,1,1,()->b.cylinder(.05f,.05f,4.6f,0x6e4520,8,true));
            at(b,0,h-2.95f,.12f,()->b.sail(4.2f,3.4f,.55f,sailColor,0xe6d3ac));
            trs(b,.62f,h-.25f,0,0,0,-(float)Math.PI/2,1,1,.16f,()->b.cone(.42f,1.25f,0x14202e,4));
            at(b,0,h-1.75f,0,()->b.cylinder(.42f,.3f,.42f,0x8a5a2e,12,true));
        });
    }
    static void clouds(MeshBuilder b,boolean sunset){
        int cm=sunset?0xffd9c2:0xffffff;
        Rng r=new Rng(777);
        for(int i=0;i<9;i++){ float cx=-30+i*7.5f+(float)r.next()*3, cy=9+(float)r.next()*5, cz=-30-(float)r.next()*12;
            for(int j=0;j<4;j++){ final int jj=j;
                trs(b,cx+jj*1.15f-1.7f,cy+(float)r.next()*.4f,cz,0,0,0,1,.48f,1,
                    ()->b.sphere(1.1f+(float)r.next(),cm,14,10)); } }
    }
    static List<Part> battleEnv(int islandIdx){
        List<Part> out=new ArrayList<>();
        MeshBuilder b=new MeshBuilder();
        boolean sunset=islandIdx%2==1;
        clouds(b,sunset);
        at(b,sunset?-22:20,sunset?6.5f:15,-38,()->b.sphere(2.6f,sunset?0xffb35c:0xfff3b0,20,14));
        // island sand + deck
        trs(b,0,-.55f,0,0,0,0,1,1,.62f,()->b.cylinder(9.6f,11.5f,1.1f,0xe3c184,40,true));
        at(b,0,.02f,0,()->b.box(13.6f,.22f,7.6f,0x96662f));
        for(int i=0;i<9;i++){ final int ii=i; // plank grooves
            at(b,0,.14f,-3.4f+ii*.85f,()->b.box(13.6f,.02f,.06f,0x6e4520)); }
        for(int sx=-1;sx<=1;sx+=2){ final int sxx=sx;
            at(b,sxx*6.85f,.28f,0,()->b.box(.28f,.5f,7.6f,0x6e4520)); }
        mast(b,-7.6f,-3.4f,8.2f,0xf6ead2); mast(b,7.6f,-3.6f,7.4f,0xe8dcc2);
        palm(b,-8.6f,1.8f,1.05f,.14f); palm(b,8.8f,1.4f,.95f,-.15f);
        palm(b,-6.4f,-4.6f,.8f,.2f); palm(b,6.2f,-4.8f,.85f,-.18f);
        barrel(b,-6.1f,3.1f,1); barrel(b,-5.35f,3.25f,.85f); barrel(b,6.15f,3.05f,1);
        crate(b,5.4f,3.2f,.4f); crate(b,-6.3f,-3.2f,-.3f);
        Rng r=new Rng(42);
        for(int i=0;i<7;i++){ final int ii=i;
            trs(b,-11+ii*3.7f,-.25f,-7.5f-(float)r.next()*2.5f,
                (float)r.next()*3,(float)r.next()*3,0,1,.75f,1,
                ()->b.sphere(.5f+(float)r.next()*.7f,0x7d8a96,7,6)); }
        // distant islands
        at(b,13,2.4f,-26,()->b.cone(7,6.5f,islandIdx==3?0x5b4038:0x3f7d5a,20));
        if(islandIdx==3) at(b,13,5.2f,-26,()->b.cone(1.7f,2.2f,0xff6a2a,14));
        at(b,-17,1.8f,-30,()->b.cone(9,5,0x4a8a68,18));
        out.add(new Part("env",null,b.build(),0,0,0));
        out.add(new Part("sea",null,seaMesh(),0,0,0));
        return out;
    }
    static List<Part> lobbyEnv(){
        List<Part> out=new ArrayList<>();
        MeshBuilder b=new MeshBuilder();
        clouds(b,true);
        at(b,-22,6.5f,-38,()->b.sphere(2.6f,0xffb35c,20,14));
        at(b,0,-.15f,0,()->b.box(17,.3f,9.5f,0x96662f));
        for(int i=0;i<11;i++){ final int ii=i;
            at(b,0,.01f,-4.2f+ii*.85f,()->b.box(17,.02f,.06f,0x6e4520)); }
        trs(b,0,-1.7f,0,0,0,0,1.05f,1,.58f,()->b.cylinder(8.8f,6.4f,2.6f,0x5d3a1c,28,true));
        for(int i=0;i<13;i++){ final float x=-7.8f+i*1.3f;
            at(b,x,.48f,4.55f,()->b.cylinder(.05f,.05f,.95f,0x6e4520,8,true));
            at(b,x,.48f,-4.55f,()->b.cylinder(.05f,.05f,.95f,0x6e4520,8,true)); }
        for(float z:new float[]{4.55f,-4.55f})
            trs(b,0,.98f,z,0,0,(float)Math.PI/2,1,1,1,()->b.cylinder(.06f,.06f,16.4f,0x8a5a2e,8,true));
        mast(b,-4.6f,-2.9f,9.6f,0xf6ead2); mast(b,4.9f,-3.1f,8.4f,0xefe0c4);
        barrel(b,-7.2f,3.4f,1); barrel(b,-6.45f,3.55f,.85f); barrel(b,7.3f,3.3f,1);
        crate(b,6.5f,3.5f,-.35f); crate(b,-7.4f,-3.4f,.3f);
        // ship wheel
        trs(b,7.6f,.95f,-2.2f,0,-.5f,0,1,1,1,()->{
            b.torus(.55f,.06f,0x8a5a2e);
            for(int i=0;i<6;i++){ final int ii=i;
                trs(b,0,0,0,0,0,ii*(float)Math.PI/3,1,1,1,
                    ()->b.cylinder(.035f,.035f,1.35f,0x8a5a2e,6,true)); }
        });
        at(b,-19,2,-30,()->b.cone(9,5.5f,0x3f7d5a,18));
        at(b,21,2.6f,-34,()->b.cone(11,7,0x356e50,18));
        out.add(new Part("env",null,b.build(),0,0,0));
        out.add(new Part("sea",null,seaMesh(),0,0,0));
        return out;
    }
    static List<Part> detailEnv(int elColor){
        List<Part> out=new ArrayList<>();
        MeshBuilder b=new MeshBuilder();
        clouds(b,false);
        at(b,0,-.17f,0,()->b.cylinder(1.15f,1.35f,.34f,0x8a5a2e,32,true));
        trs(b,0,0,0,(float)Math.PI/2,0,0,1,1,1,()->b.torus(1.18f,.045f,0xf5c451));
        at(b,0,-.5f,0,()->b.cylinder(3.4f,3.8f,.3f,0x96662f,32,true));
        barrel(b,-2.1f,-1.2f,.9f); crate(b,2.15f,-1.3f,.4f);
        at(b,-9,1.6f,-24,()->b.cone(7,4.5f,0x4a8a68,18));
        at(b,10,2,-28,()->b.cone(8,5.5f,0x3f7d5a,18));
        out.add(new Part("env",null,b.build(),0,0,0));
        out.add(new Part("sea",null,seaMesh(),0,0,0));
        return out;
    }
}
