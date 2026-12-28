package com.grace.huyenthoaihactac;

import java.util.*;

/** Game state + battle engine (pure Java, testable on desktop). */
final class Owned {
    int lv=1,star=3,shards=0,skill=1,awaken=0; int[] gear=new int[4]; String fruit=null;
}
final class Stats { int hp,atk,def,spd,crit,power; }

final class State {
    long gold=20000,gem=600,ticket=10,exp=120,shardAll=30,stam=120;
    Map<String,Owned> heroes=new LinkedHashMap<>();
    String[] team=new String[6];
    int stage=0,rel=0,perm=0,tower=1,arena=1000,arenaWins=0,treasureLeft=3;
    Set<Integer> cleared=new HashSet<>(); Map<Integer,Integer> choices=new HashMap<>();
    Map<String,Integer> quests=new HashMap<>(), ach=new HashMap<>(), fruits=new HashMap<>();
    String day="",treasureDay="";
    int pity=0,totalPulls=0,battles=0,wins=0;
    boolean god=false;
    boolean music=true,sfx=true,auto=true; String gfx="med"; int speed=1;
    long lastSeen=System.currentTimeMillis(),idleClaimed=System.currentTimeMillis();
    State(){
        for(String id:new String[]{"quoc","hongli","baotu","tinhha"}) heroes.put(id,new Owned());
        team=new String[]{"baotu","moclan",null,"quoc","hongli","tinhha"};
        heroes.put("moclan",new Owned());
    }
}

final class Game {
    static State S=new State();
    static double clamp(double v,double a,double b){return Math.max(a,Math.min(b,v));}
    static String fmt(long n){ return String.format(Locale.US,"%,d",n).replace(',','.'); }

    static Stats heroStats(String id){
        Hero h=Data.HERO.get(id); Owned o=S.heroes.get(id);
        if(o==null){ o=new Owned(); }
        double rm=Data.RAR_MULT[h.rarity];
        double lvM=1+(o.lv-1)*.055, starM=1+(o.star-3)*.16, awM=1+o.awaken*.22;
        Stats st=new Stats();
        st.hp=(int)Math.round(h.hp*rm*lvM*starM*awM);
        st.atk=(int)Math.round(h.atk*rm*lvM*starM*awM);
        st.def=(int)Math.round(h.def*rm*(1+(o.lv-1)*.03)*starM);
        st.spd=h.spd; st.crit=8;
        int[] gearVal={0,0,0,0};
        for(int i=0;i<4;i++) gearVal[i]=(int)Math.round(o.gear[i]*o.gear[i]*1.6+o.gear[i]*7);
        st.atk+=gearVal[0]*3; st.def+=gearVal[1]; st.hp+=gearVal[2]*22; st.spd+=o.gear[3];
        Data.Fruit f=Data.fruitById(o.fruit);
        if(f!=null){
            if(f.stat.equals("hp")) st.hp=(int)(st.hp*(1+f.val/100.0));
            else if(f.stat.equals("atk")) st.atk=(int)(st.atk*(1+f.val/100.0));
            else if(f.stat.equals("def")) st.def=(int)(st.def*(1+f.val/100.0));
            else if(f.stat.equals("spd")) st.spd+=f.val;
            else if(f.stat.equals("crit")) st.crit+=f.val;
        }
        st.power=(int)Math.round(st.hp/9.0+st.atk*4.2+st.def*3+st.spd*2);
        return st;
    }
    static final class Bond{int pct;List<String> notes=new ArrayList<>();}
    static Bond bondBonus(String[] teamIds){
        Bond b=new Bond(); Map<Integer,Integer> fac=new HashMap<>(); Set<String> ids=new HashSet<>();
        for(String id:teamIds) if(id!=null){ ids.add(id); int f=Data.HERO.get(id).faction;
            fac.put(f,fac.getOrDefault(f,0)+1); }
        for(Map.Entry<Integer,Integer> e:fac.entrySet()){
            if(e.getValue()>=4){b.pct+=10;b.notes.add(Data.FACTIONS[e.getKey()]+" x4 +10%");}
            else if(e.getValue()>=2){b.pct+=4;b.notes.add(Data.FACTIONS[e.getKey()]+" x2 +4%");}
        }
        String[][] pairs={{"quoc","hongli","Duyên Song Kiếm Sóng Xanh"},{"quoc","tinhha","Duyên La Bàn & Sao Trời"},
            {"baotu","moclan","Duyên Bếp & Búa"},{"banghau","kimphung","Duyên Bình Minh"},
            {"laithien","dienquang","Duyên Sấm Sét"},{"daquy","docco","Duyên Bóng Đêm"}};
        for(String[] p:pairs) if(ids.contains(p[0])&&ids.contains(p[1])){b.pct+=3;b.notes.add(p[2]+" +3%");}
        return b;
    }
    static int teamPower(String[] teamIds){
        Bond b=bondBonus(teamIds); long base=0;
        for(String id:teamIds) if(id!=null) base+=heroStats(id).power;
        return (int)Math.round(base*(1+(b.pct+S.perm)/100.0));
    }
    /* quests / achievements */
    static final Object[][] QUESTS={
        {"battle","Đánh 5 trận bất kỳ",5,new String[][]{{"gold","4000"}}},
        {"win","Thắng 3 trận",3,new String[][]{{"gem","40"}}},
        {"gacha","Chiêu mộ 3 lần",3,new String[][]{{"ticket","2"}}},
        {"upgrade","Nâng cấp tướng 3 lần",3,new String[][]{{"exp","30"}}},
        {"tower","Leo tháp 2 tầng",2,new String[][]{{"gold","6000"}}},
        {"arena","Đấu trường 2 trận",2,new String[][]{{"gem","50"}}}};
    static void addQuest(String id){ S.quests.put(id,S.quests.getOrDefault(id,0)+1); }
    static int questProgress(String id){ return S.quests.getOrDefault(id,0); }
    static void give(String k,long v){
        if(k.equals("gold"))S.gold+=v; else if(k.equals("gem"))S.gem+=v;
        else if(k.equals("ticket"))S.ticket+=v; else if(k.equals("exp"))S.exp+=v;
    }
    static String todayStr(){ Calendar c=Calendar.getInstance();
        return c.get(Calendar.YEAR)+"-"+(c.get(Calendar.MONTH)+1)+"-"+c.get(Calendar.DAY_OF_MONTH); }
    static void dailyReset(){ String t=todayStr();
        if(!t.equals(S.day)){ S.day=t;S.quests.clear();S.treasureLeft=3;S.treasureDay=t;
            S.stam=Math.min(999,S.stam+60); } }
    static final class Idle{double hrs;long gold,exp,gem;}
    static Idle idleRewards(){
        Idle r=new Idle(); r.hrs=clamp((System.currentTimeMillis()-S.idleClaimed)/3600000.0,0,12);
        double rate=400+S.stage*55;
        r.gold=(long)(rate*r.hrs); r.exp=(long)((6+S.stage*.7)*r.hrs); r.gem=(long)(r.hrs*2);
        return r;
    }
    /* gacha */
    static Hero pullOne(Rng rng){
        S.pity++;
        int rarity;
        if(S.pity>=50) rarity=5;
        else { double roll=rng.next(); rarity=roll<.03?5:roll<.15?4:roll<.55?3:2; }
        if(rarity==5) S.pity=0;
        List<Hero> pool=new ArrayList<>();
        for(Hero h:Data.HEROES) if(h.rarity==rarity) pool.add(h);
        return pool.get(rng.range(pool.size()));
    }
    /* upgrade costs */
    static int levelCost(Owned o){return (int)Math.round(8+o.lv*2.2);}
    static int levelGold(Owned o){return (int)Math.round(300+o.lv*140);}
    static int starCost(Owned o){int[] c={0,0,0,20,40,80,140};return o.star<c.length?c[o.star]:999;}
    static int skillCost(Owned o){return (int)Math.round(2000*Math.pow(1.7,o.skill-1));}
    static int awakenCost(Owned o){return 200+o.awaken*200;}
    static int gearCost(int lv){return (int)Math.round(600*Math.pow(1.32,lv));}
}

/* ===== Battle engine ===== */
final class Unit {
    String id,side,name,el,role; int slot,rarity,maxhp,hp,atk,def,spd,crit,rage,cd=0,shield=0,skillLv=1;
    Map<String,Integer> status=new HashMap<>();
    double buffAtk=0; int buffTurns=0; boolean alive=true,boss=false;
    Skill skill,ult;
}
final class BattleEvent {
    String t,msg,skill,kind; Unit u,src; List<Unit> targets; int amt,round; boolean ult; String winner;
    BattleEvent(String t){this.t=t;}
}
interface BattleListener{ void onEvent(BattleEvent e); }

final class Battle {
    List<Unit> units=new ArrayList<>(); int round=0; boolean done=false,autoUlt=true,god=false;
    String winner=null; Rng rng; BattleListener listener=e->{};
    List<Unit> queue=new ArrayList<>();
    Battle(List<Unit> left,List<Unit> right,long seed,boolean god){
        units.addAll(left);units.addAll(right);rng=new Rng(seed);this.god=god;
    }
    List<Unit> alive(String side){List<Unit> o=new ArrayList<>();
        for(Unit u:units) if(u.side.equals(side)&&u.alive)o.add(u); return o;}
    void emit(BattleEvent e){ listener.onEvent(e); }
    static Unit makeUnit(String id,String side,int slot,double scale,Stats custom){
        Hero h=Data.HERO.get(id); Unit u=new Unit();
        u.id=id;u.side=side;u.slot=slot;u.name=h.name;u.el=h.el;u.role=h.role;u.rarity=h.rarity;
        u.skill=h.skill;u.ult=h.ult;
        if(custom!=null){u.maxhp=custom.hp;u.atk=custom.atk;u.def=custom.def;u.spd=custom.spd;u.crit=custom.crit;}
        else { double rm=Data.RAR_MULT[h.rarity];
            u.maxhp=(int)Math.round(h.hp*rm*scale); u.atk=(int)Math.round(h.atk*rm*scale);
            u.def=(int)Math.round(h.def*rm*Math.sqrt(scale)); u.spd=h.spd; u.crit=8; }
        u.hp=u.maxhp; u.rage=side.equals("L")?35:25;
        return u;
    }
    static List<Unit> enemyTeamFor(int power,boolean boss,long seed){
        Rng rng=new Rng(seed);
        List<Hero> pool=new ArrayList<>();
        for(Hero h:Data.HEROES) if(!h.id.equals("quoc")) pool.add(h);
        List<String> picks=new ArrayList<>(); Set<String> used=new HashSet<>();
        int want=boss?6:3+rng.range(4);
        while(picks.size()<want){ Hero h=pool.get(rng.range(pool.size()));
            if(used.contains(h.id))continue; used.add(h.id); picks.add(h.id); }
        if(boss) picks.set(1,"cotuong");
        double base=0;
        for(String id:picks){ Hero h=Data.HERO.get(id); double rm=Data.RAR_MULT[h.rarity];
            base+=h.hp*rm/9+h.atk*rm*4.2+h.def*rm*3+h.spd*2; }
        double scale=Game.clamp(power/Math.max(1,base),.15,40);
        List<Unit> out=new ArrayList<>();
        for(int i=0;i<picks.size();i++){ Unit u=makeUnit(picks.get(i),"R",i,scale,null);
            if(boss&&i==1){ u.boss=true; u.maxhp=(int)Math.round(u.maxhp*2.6); u.hp=u.maxhp;
                u.atk=(int)Math.round(u.atk*1.25);
                u.name=Data.ISLANDS[Math.min(7,(int)((seed/1000)%8))].boss; }
            out.add(u); }
        return out;
    }
    static List<Unit> playerTeamUnits(String[] teamIds){
        Game.Bond b=Game.bondBonus(teamIds);
        double mult=1+(b.pct+Game.S.perm)/100.0;
        List<Unit> out=new ArrayList<>();
        for(int slot=0;slot<teamIds.length;slot++){ String id=teamIds[slot]; if(id==null)continue;
            Stats st=Game.heroStats(id); Stats c=new Stats();
            c.hp=(int)Math.round(st.hp*mult); c.atk=(int)Math.round(st.atk*mult);
            c.def=st.def;c.spd=st.spd;c.crit=st.crit;
            Unit u=makeUnit(id,"L",slot,1,c);
            Owned o=Game.S.heroes.get(id); u.skillLv=o!=null?o.skill:1;
            out.add(u); }
        return out;
    }
    void startRound(){ round++; queue=alive("L"); queue.addAll(alive("R"));
        queue.sort((a,b)->b.spd!=a.spd?b.spd-a.spd:(rng.next()<.5?-1:1));
        BattleEvent e=new BattleEvent("round"); e.round=round; emit(e); }
    boolean step(Unit manualUlt){
        if(done) return false;
        if(alive("L").isEmpty()||alive("R").isEmpty()) return finish(false);
        if(manualUlt!=null&&manualUlt.alive&&manualUlt.rage>=100){ act(manualUlt,true); return checkEnd(); }
        if(queue.isEmpty()){ startRound(); if(round>30) return finish(true); }
        Unit u=queue.remove(0);
        if(!u.alive) return true;
        if(u.status.getOrDefault("burn",0)>0){ damage(u,(int)Math.round(u.maxhp*.045),null,"burn");
            u.status.put("burn",u.status.get("burn")-1); }
        if(u.alive&&u.status.getOrDefault("poison",0)>0){ damage(u,(int)Math.round(u.maxhp*.035),null,"poison");
            u.status.put("poison",u.status.get("poison")-1); }
        if(!u.alive) return checkEnd();
        if(u.status.getOrDefault("stun",0)>0||u.status.getOrDefault("freeze",0)>0){
            if(u.status.getOrDefault("stun",0)>0)u.status.put("stun",u.status.get("stun")-1);
            if(u.status.getOrDefault("freeze",0)>0)u.status.put("freeze",u.status.get("freeze")-1);
            BattleEvent e=new BattleEvent("skip");e.u=u;e.msg=u.name+" bị khống chế, mất lượt!";emit(e);
            return checkEnd(); }
        if(u.buffTurns>0){ u.buffTurns--; if(u.buffTurns==0)u.buffAtk=0; }
        boolean useUlt=u.rage>=100&&(u.side.equals("R")||autoUlt);
        act(u,useUlt);
        if(u.cd>0)u.cd--;
        return checkEnd();
    }
    boolean checkEnd(){ if(alive("L").isEmpty()||alive("R").isEmpty()) return finish(false); return true; }
    boolean finish(boolean timeout){
        done=true;
        if(timeout){ double l=0,r=0;
            for(Unit u:alive("L"))l+=(double)u.hp/u.maxhp;
            for(Unit u:alive("R"))r+=(double)u.hp/u.maxhp;
            winner=l>=r?"L":"R";
        } else winner=!alive("L").isEmpty()?"L":"R";
        BattleEvent e=new BattleEvent("end");e.winner=winner;emit(e);
        return false;
    }
    List<Unit> targets(Unit u,String kind){
        List<Unit> foes=alive(u.side.equals("L")?"R":"L"), allies=alive(u.side);
        List<Unit> front=new ArrayList<>(),back=new ArrayList<>();
        for(Unit x:foes) (x.slot<2?front:back).add(x);
        Comparator<Unit> low=(a,b)->Double.compare((double)a.hp/a.maxhp,(double)b.hp/b.maxhp);
        switch(kind){
            case "aoe": case "ctrlAll": return foes;
            case "heal": case "shield": { List<Unit> a=new ArrayList<>(allies);a.sort(low);
                return a.isEmpty()?a:a.subList(0,1); }
            case "healAll": case "shieldAll": return allies;
            case "singleBig": { List<Unit> a=new ArrayList<>(foes);a.sort(low);
                return a.isEmpty()?a:a.subList(0,1); }
            default:
                if(u.role.equals("dame")&&!back.isEmpty()&&rng.next()<.3)
                    return Collections.singletonList(back.get(rng.range(back.size())));
                List<Unit> pool=!front.isEmpty()?front:foes;
                return Collections.singletonList(pool.get(rng.range(pool.size())));
        }
    }
    int damage(Unit target,double raw,Unit src,String kind){
        if(!target.alive) return 0;
        if(god&&target.side.equals("L")&&src!=null&&src.side.equals("R")) raw=1;
        int dmg=Math.max(1,(int)Math.round(raw));
        if(target.shield>0){ int absorbed=Math.min(target.shield,dmg);
            target.shield-=absorbed; dmg-=absorbed;
            if(absorbed>0){ BattleEvent e=new BattleEvent("shieldHit");e.u=target;e.amt=absorbed;emit(e);} }
        target.hp-=dmg; target.rage=(int)Game.clamp(target.rage+14,0,100);
        BattleEvent e=new BattleEvent("dmg");e.u=target;e.src=src;e.amt=dmg;e.kind=kind;emit(e);
        if(target.hp<=0){ target.hp=0;target.alive=false;
            BattleEvent d=new BattleEvent("die");d.u=target;emit(d); }
        return dmg;
    }
    void act(Unit u,boolean isUlt){
        Skill sk=isUlt?u.ult:(u.cd<=0?u.skill:null);
        String kind=sk!=null?sk.kind:"single";
        List<Unit> tg=targets(u,kind);
        BattleEvent e=new BattleEvent("act");e.u=u;e.skill=sk!=null?sk.n:"Đánh thường";
        e.ult=isUlt;e.targets=tg;emit(e);
        if(isUlt)u.rage=0;
        else if(sk!=null){u.cd=sk.cd;u.rage=(int)Game.clamp(u.rage+18,0,100);}
        else u.rage=(int)Game.clamp(u.rage+22,0,100);
        double skillMult=1+(u.skillLv-1)*.06;
        for(Unit target:tg){
            if(kind.equals("heal")||kind.equals("healAll")){
                int amt=(int)Math.round(u.atk*(sk!=null?sk.mult:1)*skillMult*(kind.equals("healAll")?.8:1));
                target.hp=(int)Game.clamp(target.hp+amt,0,target.maxhp);
                BattleEvent he=new BattleEvent("heal");he.u=target;he.src=u;he.amt=amt;emit(he);continue; }
            if(kind.equals("shield")||kind.equals("shieldAll")){
                int amt=(int)Math.round(u.maxhp*.22*(sk!=null?1.3:1)); target.shield+=amt;
                BattleEvent se=new BattleEvent("shield");se.u=target;se.src=u;se.amt=amt;emit(se);continue; }
            double mult=sk!=null?sk.mult:1; if(kind.equals("aoe"))mult*=.92;
            double raw=u.atk*mult*skillMult*(1+u.buffAtk);
            raw*=100.0/(100+target.def*.9);
            if(target.el.equals(Data.BEATS.get(u.el)))raw*=1.25;
            else if(u.el.equals(Data.BEATS.get(target.el)))raw*=.85;
            raw*=.9+rng.next()*.2;
            boolean crit=rng.next()*100<u.crit; if(crit)raw*=1.6;
            if(u.boss&&u.hp<u.maxhp*.3)raw*=1.35;
            damage(target,raw,u,crit?"crit":isUlt?"ult":"hit");
            if(target.alive){
                if(kind.equals("ctrl")||kind.equals("ctrlAll")){
                    double chance=kind.equals("ctrlAll")?.45:.65;
                    if(rng.next()<chance){ String st=u.el.equals("thuy")?"freeze":"stun";
                        target.status.put(st,target.status.getOrDefault(st,0)+1);
                        BattleEvent se=new BattleEvent("status");se.u=target;
                        se.msg=target.name+(st.equals("freeze")?" bị đóng băng!":" bị choáng!");emit(se); } }
                if(u.el.equals("hoa")&&rng.next()<.3)target.status.put("burn",2);
                if(u.el.equals("am")&&rng.next()<.3)target.status.put("poison",2);
                if(u.role.equals("support")&&kind.equals("single")){u.buffAtk=.15;u.buffTurns=2;}
            }
        }
        if(u.boss&&isUlt){ BattleEvent se=new BattleEvent("status");se.u=u;
            se.msg=u.name+" nổi giận, sát thương tăng khi máu thấp!";emit(se); }
    }
    String runToEnd(boolean auto){ autoUlt=auto; int guard=0;
        while(!done&&guard++<600) step(null); return winner; }
}
