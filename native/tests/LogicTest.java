package com.grace.huyenthoaihactac;

import java.util.*;

public class LogicTest {
    static int passed=0,failed=0;
    static void check(String name,boolean cond){
        if(cond){passed++;System.out.println("PASS "+name);}
        else{failed++;System.out.println("FAIL "+name);}
    }
    public static void main(String[] args){
        check("216 heroes",Data.HEROES.size()==216);
        check("captain Quoc first",Data.HEROES.get(0).id.equals("quoc")
            &&Data.HEROES.get(0).name.equals("Quốc"));
        Set<String> ids=new HashSet<>(),names=new HashSet<>();
        for(Hero h:Data.HEROES){ids.add(h.id);names.add(h.name);}
        check("unique ids",ids.size()==216);
        check("unique names",names.size()==216);
        check("80 stages",Data.stageInfo(79).name.contains("Hoàng Kim")
            &&Data.stageInfo(0).power<Data.stageInfo(79).power);
        Set<String> looks=new HashSet<>();Set<String> bodies=new HashSet<>(),weapons=new HashSet<>();
        for(Hero h:Data.HEROES){Look l=Models.look(h);looks.add(l.key());bodies.add(l.body);weapons.add(l.weapon);}
        check("216 distinct 3D looks",looks.size()==216);
        check(">=7 body types "+bodies,bodies.size()>=7);
        check(">=12 weapon types "+weapons,weapons.size()>=12);
        int tris=0,parts=0;
        for(Hero h:Data.HEROES){List<Part> ps=Models.heroParts(h);parts=ps.size();
            for(Part p:ps)tris+=p.mesh.idx.length/3;}
        check("all hero models build, avg tris="+(tris/216),tris/216>4000&&parts>=8);
        // default team formation 2 front/4 back, moclan owned
        check("default team owned",Game.S.team[0]!=null&&Game.S.team[1]!=null
            &&Game.S.heroes.containsKey(Game.S.team[1]));
        // battle stage1 wins, vs 3x loses
        int wins=0;
        for(int i=0;i<20;i++){
            Battle b=new Battle(Battle.playerTeamUnits(Game.S.team),
                Battle.enemyTeamFor(Data.stageInfo(0).power,false,100+i),i,false);
            if("L".equals(b.runToEnd(true)))wins++;
        }
        check("stage1 wins "+wins+"/20",wins>=16);
        int wins3=0;
        for(int i=0;i<20;i++){
            Battle b=new Battle(Battle.playerTeamUnits(Game.S.team),
                Battle.enemyTeamFor(Game.teamPower(Game.S.team)*3,false,200+i),i,false);
            if("L".equals(b.runToEnd(true)))wins3++;
        }
        check("vs 3x power wins "+wins3+"/20",wins3<=3);
        // gacha pity
        Game.S.pity=49;
        Hero p=Game.pullOne(new Rng(5));
        check("pity gives UR",p.rarity==5&&Game.S.pity==0);
        // idle cap 12h
        Game.S.idleClaimed=System.currentTimeMillis()-100L*3600000;
        check("idle capped 12h",Game.idleRewards().hrs==12);
        // bonds
        Game.Bond bond=Game.bondBonus(new String[]{"quoc","hongli",null,"tinhha",null,null});
        check("bonds pct>0 ("+bond.pct+")",bond.pct>=6);
        // enemy team slots front first
        List<Unit> et=Battle.enemyTeamFor(5000,true,42);
        check("boss team 6 units, boss slot1",et.size()==6&&et.get(1).boss);
        System.out.println("== "+passed+" passed, "+failed+" failed ==");
        if(failed>0)System.exit(1);
    }
}
