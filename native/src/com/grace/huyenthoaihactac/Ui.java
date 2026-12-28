package com.grace.huyenthoaihactac;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Native UI helpers: panels, buttons, hero icons, floating labels. */
final class Ui {
    static float density=2f;
    static int dp(float v){ return Math.round(v*density); }
    static final int GOLD=0xFFF5C451, INK=0xFF0B2A44, PANEL=0xE6122E47, PANEL2=0xE61B3A56,
        TEXT=0xFFF2F7FC, MUTED=0xFFB9CBD9, RED=0xFFE5484D, GREEN=0xFF3FB96B, BLUE=0xFF2E7FC2;

    static GradientDrawable bg(int color,int radius,int stroke){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radius));
        if(stroke!=0) g.setStroke(Math.max(1,dp(1)),stroke);
        return g;
    }
    static GradientDrawable grad(int c1,int c2,int radius,int stroke){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{c1,c2});
        g.setCornerRadius(dp(radius));
        if(stroke!=0) g.setStroke(Math.max(1,dp(1)),stroke);
        return g;
    }
    static TextView text(Context c,String s,float size,int color,boolean bold){
        TextView t=new TextView(c); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }
    static Button btn(Context c,String s,boolean primary){
        Button b=new Button(c); b.setText(s); b.setTextSize(13);
        b.setTextColor(primary?0xFF201503:TEXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setBackground(primary?grad(0xFFFFD979,0xFFF0A92E,10,0xFFB97B12)
                                :grad(0xFF24507A,0xFF173A5C,10,0xFF3D6B99));
        b.setPadding(dp(10),dp(5),dp(10),dp(5));
        b.setMinHeight(dp(36)); b.setMinimumHeight(dp(36));
        return b;
    }
    static LinearLayout row(Context c){ LinearLayout l=new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    static LinearLayout col(Context c){ LinearLayout l=new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL); return l; }
    static FrameLayout.LayoutParams fl(int w,int h,int grav,int l,int t,int r,int b){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(w,h,grav);
        p.setMargins(dp(l),dp(t),dp(r),dp(b)); return p;
    }
    static LinearLayout.LayoutParams ll(int w,int h,float weight){
        return new LinearLayout.LayoutParams(w,h,weight);
    }
    static void space(LinearLayout parent,int w,int h){
        View v=new View(parent.getContext());
        parent.addView(v,ll(w<0?w:dp(w),h<0?h:dp(h),0));
    }
    static String stars(int n){ StringBuilder sb=new StringBuilder();
        for(int i=0;i<n;i++)sb.append('★'); return sb.toString(); }

    /** Grid icon: element-tinted medallion with initial + rarity ring (list icon only; battle/lobby use 3D models). */
    static final class HeroIcon extends View {
        Hero hero; boolean owned=true,selected=false;
        HeroIcon(Context c,Hero h){ super(c); hero=h; }
        protected void onDraw(Canvas cv){
            int w=getWidth(),h=getHeight(); float cx=w/2f,cy=h/2f,r=Math.min(w,h)/2f-3;
            Look L=Models.look(hero);
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new RadialGradient(cx,cy-r*.4f,r*1.5f,
                new int[]{0xFF2E5E86,0xFF122E47},null,Shader.TileMode.CLAMP));
            cv.drawCircle(cx,cy,r,p);
            // shoulders + head silhouette in outfit/hair colors
            p.setShader(null);
            p.setColor(0xFF000000|L.outfit);
            cv.drawArc(new RectF(cx-r*.72f,cy+r*.05f,cx+r*.72f,cy+r*1.15f),180,180,true,p);
            p.setColor(0xFF000000|L.skin);
            cv.drawCircle(cx,cy-r*.18f,r*.42f,p);
            p.setColor(0xFF000000|L.hair);
            cv.drawArc(new RectF(cx-r*.44f,cy-r*.66f,cx+r*.44f,cy+r*.05f),180,180,true,p);
            p.setColor(0xFF17202B);
            cv.drawCircle(cx-r*.15f,cy-r*.16f,r*.05f,p);
            cv.drawCircle(cx+r*.15f,cy-r*.16f,r*.05f,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2.2f));
            p.setColor(selected?0xFFFFFFFF:(0xFF000000|Data.RAR_C[hero.rarity]));
            cv.drawCircle(cx,cy,r,p);
            if(!owned){ p.setStyle(Paint.Style.FILL); p.setColor(0x99000000);
                cv.drawCircle(cx,cy,r,p);
                p.setColor(0xFFFFFFFF); p.setTextSize(dp(15)); p.setTextAlign(Paint.Align.CENTER);
                cv.drawText("🔒",cx,cy+dp(5),p); }
        }
    }

    /** Floating name + HP + rage label above a 3D model. */
    static final class UnitLabel extends View {
        Unit unit;
        UnitLabel(Context c,Unit u){ super(c); unit=u; setClickable(true); }
        protected void onDraw(Canvas cv){
            if(unit==null)return;
            int w=getWidth();
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            boolean ultReady=unit.side.equals("L")&&unit.rage>=100&&unit.alive;
            // name pill
            p.setColor(ultReady?0xE6F5C451:0xB30B2238);
            cv.drawRoundRect(new RectF(2,0,w-2,dp(15)),dp(7),dp(7),p);
            p.setColor(ultReady?0xFF201503:0xFFFFFFFF);
            p.setTextSize(dp(9.5f)); p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            String nm=unit.name.length()>16?unit.name.substring(0,16)+"…":unit.name;
            cv.drawText((unit.boss?"👑 ":"")+nm,w/2f,dp(11.5f),p);
            // hp bar
            float bw=w-dp(10),x=dp(5),y=dp(17);
            p.setColor(0xCC0B2238); cv.drawRoundRect(new RectF(x-1,y-1,x+bw+1,y+dp(6)+1),dp(3),dp(3),p);
            float hpK=unit.maxhp>0?Math.max(0,(float)unit.hp/unit.maxhp):0;
            p.setColor(hpK>.5?GREEN:hpK>.25?0xFFF0A92E:RED);
            if(hpK>0)cv.drawRoundRect(new RectF(x,y,x+bw*hpK,y+dp(6)),dp(3),dp(3),p);
            if(unit.shield>0){ p.setColor(0xFFBFE3FF);
                float sk=Math.min(1,(float)unit.shield/unit.maxhp);
                cv.drawRoundRect(new RectF(x,y,x+bw*sk,y+dp(3)),dp(2),dp(2),p); }
            // rage bar
            y=dp(25);
            p.setColor(0xCC0B2238); cv.drawRoundRect(new RectF(x-1,y-1,x+bw+1,y+dp(4.5f)+1),dp(2),dp(2),p);
            p.setColor(ultReady?0xFFFFD979:0xFF3D8BFF);
            float rk=Math.min(1,unit.rage/100f);
            if(rk>0)cv.drawRoundRect(new RectF(x,y,x+bw*rk,y+dp(4.5f)),dp(2),dp(2),p);
            // status
            StringBuilder st=new StringBuilder();
            if(unit.status.getOrDefault("burn",0)>0)st.append("🔥");
            if(unit.status.getOrDefault("poison",0)>0)st.append("☠️");
            if(unit.status.getOrDefault("freeze",0)>0)st.append("❄️");
            if(unit.status.getOrDefault("stun",0)>0)st.append("💫");
            if(st.length()>0){ p.setTextSize(dp(10)); cv.drawText(st.toString(),w/2f,dp(40),p); }
            if(ultReady){ p.setColor(0xFFFFD979); p.setTextSize(dp(9));
                cv.drawText("⚡ CHẠM TUNG TUYỆT KỸ",w/2f,dp(40),p); }
        }
    }
    static void toast(Activity a,String msg){
        Toast.makeText(a,msg,Toast.LENGTH_SHORT).show();
    }
}
