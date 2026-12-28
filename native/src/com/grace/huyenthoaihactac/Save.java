package com.grace.huyenthoaihactac;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Native save (files/save_v2.json) + best-effort migration from v1 WebView localStorage. */
final class Save {
    static File file(Context ctx){ return new File(ctx.getFilesDir(),"save_v2.json"); }
    static File bak(Context ctx){ return new File(ctx.getFilesDir(),"save_v2.bak.json"); }

    static JSONObject toJson(State s) throws Exception {
        JSONObject o=new JSONObject();
        o.put("v",2); o.put("gold",s.gold);o.put("gem",s.gem);o.put("ticket",s.ticket);
        o.put("exp",s.exp);o.put("shardAll",s.shardAll);o.put("stam",s.stam);
        JSONObject hs=new JSONObject();
        for(Map.Entry<String,Owned> e:s.heroes.entrySet()){ Owned x=e.getValue();
            JSONObject h=new JSONObject();
            h.put("lv",x.lv);h.put("star",x.star);h.put("shards",x.shards);h.put("skill",x.skill);
            h.put("awaken",x.awaken);h.put("fruit",x.fruit==null?JSONObject.NULL:x.fruit);
            JSONArray g=new JSONArray(); for(int v:x.gear)g.put(v); h.put("gear",g);
            hs.put(e.getKey(),h); }
        o.put("heroes",hs);
        JSONArray team=new JSONArray();
        for(String id:s.team) team.put(id==null?JSONObject.NULL:id);
        o.put("team",team);
        o.put("stage",s.stage);o.put("rel",s.rel);o.put("perm",s.perm);o.put("tower",s.tower);
        o.put("arena",s.arena);o.put("arenaWins",s.arenaWins);o.put("treasureLeft",s.treasureLeft);
        JSONArray cl=new JSONArray(); for(int i:s.cleared)cl.put(i); o.put("cleared",cl);
        JSONObject ch=new JSONObject(); for(Map.Entry<Integer,Integer> e:s.choices.entrySet())ch.put(""+e.getKey(),e.getValue());
        o.put("choices",ch);
        o.put("quests",new JSONObject(s.quests)); o.put("ach",new JSONObject(s.ach));
        o.put("fruits",new JSONObject(s.fruits));
        o.put("day",s.day);o.put("treasureDay",s.treasureDay);
        o.put("pity",s.pity);o.put("totalPulls",s.totalPulls);o.put("battles",s.battles);o.put("wins",s.wins);
        o.put("mod",new JSONObject().put("god",s.god));
        JSONObject st=new JSONObject();
        st.put("music",s.music);st.put("sfx",s.sfx);st.put("gfx",s.gfx);st.put("speed",s.speed);st.put("auto",s.auto);
        o.put("settings",st);
        o.put("lastSeen",s.lastSeen);o.put("idleClaimed",s.idleClaimed);
        return o;
    }
    static long num(JSONObject o,String k,long def,long min,long max){
        double v=o.optDouble(k,def); if(Double.isNaN(v)||Double.isInfinite(v))v=def;
        return (long)Game.clamp(v,min,max);
    }
    static State fromJson(JSONObject o){
        State s=new State();
        if(o==null) return s;
        s.gold=num(o,"gold",s.gold,0,1000000000000L); s.gem=num(o,"gem",s.gem,0,1000000000000L);
        s.ticket=num(o,"ticket",s.ticket,0,1000000000L); s.exp=num(o,"exp",s.exp,0,1000000000000L);
        s.shardAll=num(o,"shardAll",s.shardAll,0,1000000000L); s.stam=num(o,"stam",s.stam,0,9999);
        s.rel=(int)num(o,"rel",0,-999,999); s.perm=(int)num(o,"perm",0,0,9999);
        s.stage=(int)num(o,"stage",0,0,80); s.tower=(int)num(o,"tower",1,1,9999);
        s.arena=(int)num(o,"arena",1000,0,99999); s.arenaWins=(int)num(o,"arenaWins",0,0,999999);
        s.treasureLeft=(int)num(o,"treasureLeft",3,0,3);
        s.pity=(int)num(o,"pity",0,0,999); s.totalPulls=(int)num(o,"totalPulls",0,0,9999999);
        s.battles=(int)num(o,"battles",0,0,9999999); s.wins=(int)num(o,"wins",0,0,9999999);
        JSONObject hs=o.optJSONObject("heroes");
        if(hs!=null){ s.heroes.clear();
            Iterator<String> it=hs.keys();
            while(it.hasNext()){ String id=it.next(); if(!Data.HERO.containsKey(id))continue;
                JSONObject x=hs.optJSONObject(id); if(x==null)continue;
                Owned ow=new Owned();
                ow.lv=(int)num(x,"lv",1,1,100); ow.star=(int)num(x,"star",3,1,7);
                ow.shards=(int)num(x,"shards",0,0,999999); ow.skill=(int)num(x,"skill",1,1,10);
                ow.awaken=(int)num(x,"awaken",0,0,3);
                String fr=x.isNull("fruit")?null:x.optString("fruit",null);
                ow.fruit=Data.fruitById(fr)!=null?fr:null;
                JSONArray g=x.optJSONArray("gear");
                for(int i=0;i<4;i++) ow.gear[i]=g!=null?(int)Game.clamp(g.optInt(i,0),0,30):0;
                s.heroes.put(id,ow); }
            if(s.heroes.isEmpty()) s.heroes.putAll(new State().heroes);
        }
        JSONArray team=o.optJSONArray("team");
        if(team!=null){ s.team=new String[6];
            for(int i=0;i<6;i++){ String id=team.isNull(i)?null:team.optString(i,null);
                s.team[i]=(id!=null&&s.heroes.containsKey(id))?id:null; }
            boolean any=false; for(String id:s.team) if(id!=null)any=true;
            if(!any){ int i=0; for(String id:s.heroes.keySet()){ if(i<6)s.team[i++]=id; } }
        }
        Object cl=o.opt("cleared");
        if(cl instanceof JSONArray){ JSONArray a=(JSONArray)cl;
            for(int i=0;i<a.length();i++) s.cleared.add(a.optInt(i)); }
        else if(cl instanceof JSONObject){ JSONObject c=(JSONObject)cl;
            Iterator<String> it=c.keys();
            while(it.hasNext()){ String k=it.next(); try{s.cleared.add(Integer.parseInt(k));}catch(Exception ignored){} } }
        JSONObject ch=o.optJSONObject("choices");
        if(ch!=null){ Iterator<String> it=ch.keys();
            while(it.hasNext()){ String k=it.next();
                try{s.choices.put(Integer.parseInt(k),ch.optInt(k));}catch(Exception ignored){} } }
        for(String key:new String[]{"quests","ach","fruits"}){
            JSONObject m=o.optJSONObject(key); if(m==null)continue;
            Map<String,Integer> dst=key.equals("quests")?s.quests:key.equals("ach")?s.ach:s.fruits;
            Iterator<String> it=m.keys();
            while(it.hasNext()){ String k=it.next(); dst.put(k,m.optInt(k,0)); }
        }
        s.day=o.optString("day",""); s.treasureDay=o.optString("treasureDay","");
        JSONObject mod=o.optJSONObject("mod"); if(mod!=null)s.god=mod.optBoolean("god",false);
        JSONObject st=o.optJSONObject("settings");
        if(st!=null){ s.music=st.optBoolean("music",true); s.sfx=st.optBoolean("sfx",true);
            String g=st.optString("gfx","med");
            s.gfx=(g.equals("low")||g.equals("high"))?g:"med";
            int sp=st.optInt("speed",1); s.speed=(sp==2||sp==3)?sp:1;
            s.auto=st.optBoolean("auto",true); }
        s.lastSeen=num(o,"lastSeen",System.currentTimeMillis(),0,Long.MAX_VALUE/2);
        s.idleClaimed=num(o,"idleClaimed",System.currentTimeMillis(),0,Long.MAX_VALUE/2);
        return s;
    }
    static synchronized void save(Context ctx){
        try{
            Game.S.lastSeen=System.currentTimeMillis();
            File f=file(ctx);
            if(f.exists()){ try(FileInputStream in=new FileInputStream(f);
                    FileOutputStream out=new FileOutputStream(bak(ctx))){
                byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n); } }
            try(FileOutputStream out=new FileOutputStream(f)){
                out.write(toJson(Game.S).toString().getBytes(StandardCharsets.UTF_8)); }
        }catch(Exception ignored){}
    }
    static String readFile(File f){
        try(FileInputStream in=new FileInputStream(f)){
            ByteArrayOutputStream bos=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)bos.write(buf,0,n);
            return new String(bos.toByteArray(),StandardCharsets.UTF_8);
        }catch(Exception e){ return null; }
    }
    /** Returns migrated-from-v1 flag. */
    static boolean load(Context ctx){
        String raw=readFile(file(ctx));
        if(raw!=null){ try{ Game.S=fromJson(new JSONObject(raw)); return false; }
            catch(Exception ignored){} }
        String bakRaw=readFile(bak(ctx));
        if(bakRaw!=null){ try{ Game.S=fromJson(new JSONObject(bakRaw)); return false; }
            catch(Exception ignored){} }
        JSONObject v1=scanWebViewSave(ctx);
        if(v1!=null){ Game.S=fromJson(v1); save(ctx); return true; }
        Game.S=new State(); return false;
    }
    /** Best effort: v1 stored JSON in WebView localStorage (LevelDB). Scan app data for the JSON payload. */
    static JSONObject scanWebViewSave(Context ctx){
        try{
            File base=new File(ctx.getApplicationInfo().dataDir,"app_webview");
            List<File> files=new ArrayList<>(); collect(base,files,0);
            JSONObject best=null; int bestScore=-1;
            for(File f:files){
                if(f.length()>8*1024*1024) continue;
                byte[] data;
                try(FileInputStream in=new FileInputStream(f)){
                    ByteArrayOutputStream bos=new ByteArrayOutputStream();
                    byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)bos.write(buf,0,n);
                    data=bos.toByteArray();
                }catch(Exception e){ continue; }
                String text=new String(data,StandardCharsets.UTF_8);
                int idx=0;
                while(true){
                    int at=text.indexOf("\"heroes\"",idx); if(at<0)break; idx=at+8;
                    int start=text.lastIndexOf('{',Math.max(0,at-400));
                    // walk back to a plausible JSON start containing "gold"
                    for(int s=Math.max(0,at-2000);s<at;s++){
                        if(text.charAt(s)!='{')continue;
                        String sub=text.substring(s);
                        int end=matchingBrace(sub); if(end<0)continue;
                        try{ JSONObject o=new JSONObject(sub.substring(0,end+1));
                            if(o.has("heroes")&&o.has("gold")){
                                int score=o.optInt("stage",0)*10+o.optJSONObject("heroes").length();
                                if(score>bestScore){bestScore=score;best=o;}
                            }
                        }catch(Exception ignored){}
                        break;
                    }
                    if(start<0)break;
                }
            }
            return best;
        }catch(Exception e){ return null; }
    }
    static int matchingBrace(String s){
        int depth=0; boolean inStr=false,esc=false;
        for(int i=0;i<s.length();i++){ char c=s.charAt(i);
            if(inStr){ if(esc)esc=false; else if(c=='\\')esc=true; else if(c=='"')inStr=false; }
            else if(c=='"')inStr=true;
            else if(c=='{')depth++;
            else if(c=='}'){ depth--; if(depth==0)return i; }
        }
        return -1;
    }
    static void collect(File f,List<File> out,int depth){
        if(f==null||depth>6||out.size()>400)return;
        if(f.isDirectory()){ File[] kids=f.listFiles(); if(kids!=null)for(File k:kids)collect(k,out,depth+1); }
        else out.add(f);
    }
}
