package com.grace.huyenthoaihactac;

import android.app.*;
import android.graphics.*;
import android.opengl.GLSurfaceView;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Huyền Thoại Hải Tặc v2 — native Android 3D engine (OpenGL ES 3.0), no WebView/HTML. */
public class MainActivity extends Activity {
    GLSurfaceView gl; GlRenderer renderer;
    FrameLayout root,ui,labelsLayer;
    String screen="lobby";
    Scene3D scene;
    boolean migrated=false;
    final Handler handler=new Handler(Looper.getMainLooper());
    int selectedIsland=0;
    /* battle */
    Battle battle; Map<Unit,Actor> unitActor=new HashMap<>();
    Map<Unit,Ui.UnitLabel> unitLabel=new HashMap<>();
    boolean battleBusy=false,battleOver=false; Unit pendingUlt=null;
    java.util.function.Supplier<String> battleReward=null; String battleTitle=""; int battleIsland=0;
    TextView battleLog; Button autoBtn,speedBtn;
    /* detail */
    String detailId=null; Scene3D lobbySceneCache=null;

    protected void onCreate(Bundle saved){
        super.onCreate(saved);
        Ui.density=getResources().getDisplayMetrics().density;
        migrated=Save.load(this);
        Game.dailyReset();
        Sfx.musicOn=Game.S.music; Sfx.sfxOn=Game.S.sfx;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideBars();
        root=new FrameLayout(this);
        root.setBackgroundColor(0xFF06263D);
        gl=new GLSurfaceView(this);
        gl.setEGLContextClientVersion(3);
        gl.setEGLConfigChooser(8,8,8,0,16,0);
        renderer=new GlRenderer();
        gl.setRenderer(renderer);
        gl.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        root.addView(gl,new FrameLayout.LayoutParams(-1,-1));
        labelsLayer=new FrameLayout(this);
        root.addView(labelsLayer,new FrameLayout.LayoutParams(-1,-1));
        ui=new FrameLayout(this);
        root.addView(ui,new FrameLayout.LayoutParams(-1,-1));
        setContentView(root);
        setupTouch();
        renderer.frameCallback=()->{
            if(screen.equals("battle")&&scene!=null){
                handler.post(this::positionLabels);
            }
        };
        showLobby();
        if(migrated) toast("Đã chuyển save từ bản v1 sang engine 3D native 🎉");
        Sfx.startMusic();
    }
    protected void onResume(){ super.onResume(); gl.onResume(); hideBars(); Sfx.startMusic(); }
    protected void onPause(){ super.onPause(); Save.save(this); gl.onPause(); }
    protected void onDestroy(){ Sfx.stopMusic(); super.onDestroy(); }
    public void onWindowFocusChanged(boolean f){ super.onWindowFocusChanged(f); if(f)hideBars(); }
    void hideBars(){
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN
            |View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            |View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    public void onBackPressed(){
        if(screen.equals("battle")){ confirmFlee(); return; }
        if(!screen.equals("lobby")){ showLobby(); return; }
        moveTaskToBack(true);
    }
    void toast(String m){ Ui.toast(this,m); }
    void save(){ Save.save(this); }
    float particleScale(){ return Game.S.gfx.equals("low")?.35f:Game.S.gfx.equals("high")?1f:.7f; }
    void applyGfx(){
        if(scene!=null)scene.particleScale=particleScale();
        float pr=Game.S.gfx.equals("low")?1f:Game.S.gfx.equals("high")?1.6f:1.25f;
        float density=getResources().getDisplayMetrics().density;
        // cap render resolution for Redmi-class GPUs via holder size
        int w=getResources().getDisplayMetrics().widthPixels;
        int h=getResources().getDisplayMetrics().heightPixels;
        float scale=Math.min(1f,(pr*density>2.2f)?2.2f/(pr*density):1f);
        gl.getHolder().setFixedSize((int)(w*scale),(int)(h*scale));
    }

    /* touch: drag rotate camera on lobby/detail, slight in battle */
    float downX,downY,lastX; boolean dragged;
    void setupTouch(){
        gl.setOnTouchListener((v,ev)->{
            if(scene==null)return false;
            switch(ev.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    downX=lastX=ev.getX();downY=ev.getY();dragged=false;return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx=ev.getX()-lastX; lastX=ev.getX();
                    if(Math.abs(ev.getX()-downX)>14)dragged=true;
                    if(screen.equals("lobby")){
                        scene.dragTarget=clampf(scene.dragTarget-dx*.004f,-.55f,.55f);
                        updateLobbyCam();
                    } else if(screen.equals("detail")&&!scene.actors.isEmpty()){
                        scene.actors.get(0).faceY+=dx*.012f;
                        scene.actors.get(0).homeFace=scene.actors.get(0).faceY;
                    } else if(screen.equals("battle")){
                        scene.dragTarget=clampf(scene.dragTarget-dx*.0025f,-.3f,.3f);
                        updateBattleCam();
                    }
                    return true; }
                default: return true;
            }
        });
    }
    static float clampf(float v,float a,float b){return Math.max(a,Math.min(b,v));}
    void updateLobbyCam(){
        if(scene==null)return;
        double az=scene.dragTarget;
        scene.camBaseX=(float)(Math.sin(az)*10.2); scene.camBaseZ=(float)(Math.cos(az)*10.2);
        scene.camBaseY=3.1f;
    }
    void updateBattleCam(){
        if(scene==null||battleOver)return;
        double az=scene.dragTarget;
        scene.camBaseX=(float)(Math.sin(az)*10.4); scene.camBaseZ=(float)(Math.cos(az)*10.4);
        scene.camBaseY=4.35f;
    }

    /* ===== shared chrome ===== */
    LinearLayout topBar(String title,boolean back){
        LinearLayout bar=Ui.row(this);
        bar.setBackground(Ui.grad(0xE61B3A56,0xE6122E47,0,0xFF2E5E86));
        bar.setPadding(Ui.dp(8),Ui.dp(4),Ui.dp(8),Ui.dp(4));
        if(back){ Button b=Ui.btn(this,"← Sảnh",false);
            b.setOnClickListener(v->{Sfx.play("click");showLobby();});
            bar.addView(b); Ui.space(bar,8,1); }
        TextView t=Ui.text(this,title,16,Ui.GOLD,true); bar.addView(t);
        Ui.space(bar,1,1);
        View sp=new View(this); bar.addView(sp,Ui.ll(0,1,1));
        String[] chips={"🪙 "+Game.fmt(Game.S.gold),"💎 "+Game.fmt(Game.S.gem),
            "🎟️ "+Game.fmt(Game.S.ticket),"🍖 "+Game.S.stam};
        for(String ch:chips){ TextView c=Ui.text(this,ch,12,Ui.TEXT,true);
            c.setBackground(Ui.bg(0xB30B2238,12,0xFF2E5E86));
            c.setPadding(Ui.dp(8),Ui.dp(3),Ui.dp(8),Ui.dp(3));
            bar.addView(c); Ui.space(bar,5,1); }
        return bar;
    }
    void setScreen(String name,View content){
        screen=name;
        ui.removeAllViews();
        labelsLayer.removeAllViews();
        if(content!=null)ui.addView(content,new FrameLayout.LayoutParams(-1,-1));
    }
    LinearLayout screenShell(String title){
        LinearLayout shell=Ui.col(this);
        shell.addView(topBar(title,true),Ui.ll(-1,-2,0));
        return shell;
    }
    ScrollView scroll(View inner){
        ScrollView sv=new ScrollView(this); sv.addView(inner);
        sv.setFillViewport(true); return sv;
    }

    /* ===== LOBBY (HTHT-like: team standing on deck, menu right) ===== */
    Scene3D buildLobbyScene(){
        Scene3D s=new Scene3D(); s.skyColor=0xF2A65E; s.fov=42;
        s.env=Models.lobbyEnv(); s.particleScale=particleScale();
        s.camBaseX=s.camX=0;s.camBaseY=s.camY=3.1f;s.camBaseZ=s.camZ=10.2f;
        s.lookBaseX=s.lookX=-.7f;s.lookBaseY=s.lookY=1.15f;s.lookBaseZ=s.lookZ=0;
        float[][] spots={{-3.9f,-.9f},{-2.2f,-1.5f},{-.4f,-1.9f},{1.5f,-1.5f},{3.2f,-.9f},{-1.15f,.75f}};
        List<String> ids=new ArrayList<>();
        for(String id:Game.S.team) if(id!=null)ids.add(id);
        ids.sort((a,b)->a.equals("quoc")?-1:b.equals("quoc")?1:0);
        int n=0;
        for(String id:ids){ if(n>=spots.length)break;
            float[] p=spots[n];
            Actor a=new Actor(Data.HERO.get(id),p[0],.02f,p[1],
                id.equals("quoc")?.12f:(n%2==1?.28f:-.22f),id.equals("quoc")?1.28f:1.14f);
            if(id.equals("quoc")){ a.setState("celebrate");
                handler.postDelayed(()->a.setState("idle"),1600); }
            s.actors.add(a); n++; }
        return s;
    }
    void showLobby(){
        battle=null; battleBusy=false; battleOver=false;
        scene=buildLobbyScene(); renderer.scene=scene; applyGfx();
        FrameLayout lay=new FrameLayout(this);
        LinearLayout top=topBar("🏴‍☠️ Huyền Thoại Hải Tặc 3D",false);
        lay.addView(top,Ui.fl(-1,-2,Gravity.TOP,0,0,0,0));
        // captain panel bottom-left
        LinearLayout cap=Ui.col(this);
        cap.setBackground(Ui.bg(Ui.PANEL,14,0xFF2E5E86));
        cap.setPadding(Ui.dp(12),Ui.dp(8),Ui.dp(12),Ui.dp(8));
        int power=Game.teamPower(Game.S.team);
        Data.StageInfo cur=Data.stageInfo(Math.min(79,Game.S.stage));
        cap.addView(Ui.text(this,"🏴‍☠️ Thuyền trưởng Quốc • Băng Sóng Xanh",14,Ui.GOLD,true));
        cap.addView(Ui.text(this,"⚔️ Lực chiến đội: "+Game.fmt(power)
            +"   •   🗺️ Ải "+(Game.S.stage+1)+"/80: "+cur.name,12,Ui.TEXT,false));
        Game.Idle idle=Game.idleRewards();
        if(idle.gold>50){
            Button claim=Ui.btn(this,"🎁 Nhận treo máy "+idle.hrs+"h: +"+Game.fmt(idle.gold)
                +" 🪙 +"+idle.exp+" 📜 +"+idle.gem+" 💎",true);
            claim.setOnClickListener(v->{
                Game.S.gold+=idle.gold;Game.S.exp+=idle.exp;Game.S.gem+=idle.gem;
                Game.S.idleClaimed=System.currentTimeMillis();Sfx.play("coin");save();showLobby();
            });
            Ui.space(cap,1,6); cap.addView(claim);
        }
        lay.addView(cap,Ui.fl(-2,-2,Gravity.BOTTOM|Gravity.LEFT,10,0,0,10));
        TextView hint=Ui.text(this,"↔ Kéo để xoay camera",11,0xCCFFFFFF,false);
        lay.addView(hint,Ui.fl(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,0,0,0,8));
        // menu grid right (HTHT lobby style)
        GridLayout menu=new GridLayout(this);
        menu.setColumnCount(3);
        menu.setBackground(Ui.bg(0xCC122E47,16,0xFF2E5E86));
        menu.setPadding(Ui.dp(8),Ui.dp(8),Ui.dp(8),Ui.dp(8));
        Object[][] items={
            {"🗺️","Vượt ải",(Runnable)this::showMap},
            {"👥","Tướng",(Runnable)this::showHeroes},
            {"⚔️","Đội hình",(Runnable)this::showTeam},
            {"🎲","Chiêu mộ",(Runnable)this::showGacha},
            {"🏟️","Hoạt động",(Runnable)this::showModes},
            {"📜","Nhiệm vụ",(Runnable)this::showQuests},
            {"🛒","Cửa hàng",(Runnable)this::showShop},
            {"🛠️","MOD",(Runnable)this::showMod},
            {"⚙️","Cài đặt",(Runnable)this::showSettings}};
        for(Object[] it:items){
            LinearLayout cell=Ui.col(this);
            cell.setGravity(Gravity.CENTER);
            cell.setBackground(Ui.grad(0xFF24507A,0xFF173A5C,12,0xFF3D6B99));
            cell.setPadding(Ui.dp(4),Ui.dp(7),Ui.dp(4),Ui.dp(7));
            TextView ic=Ui.text(this,(String)it[0],21,Ui.TEXT,false); ic.setGravity(Gravity.CENTER);
            TextView lb=Ui.text(this,(String)it[1],11.5f,Ui.TEXT,true); lb.setGravity(Gravity.CENTER);
            cell.addView(ic); cell.addView(lb);
            Runnable action=(Runnable)it[2];
            cell.setOnClickListener(v->{Sfx.play("click");action.run();});
            GridLayout.LayoutParams gp=new GridLayout.LayoutParams();
            gp.width=Ui.dp(76); gp.height=Ui.dp(62);
            gp.setMargins(Ui.dp(3),Ui.dp(3),Ui.dp(3),Ui.dp(3));
            menu.addView(cell,gp);
        }
        lay.addView(menu,Ui.fl(-2,-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL,0,34,8,0));
        setScreen("lobby",lay);
    }

    /* ===== MAP / STAGES / STORY ===== */
    void showMap(){
        LinearLayout shell=screenShell("🗺️ Hải trình — 8 đảo • 80 ải");
        FrameLayout mapArea=new FrameLayout(this);
        mapArea.setBackground(Ui.grad(0xFF0E4A73,0xFF082E4A,0,0));
        // island pins
        for(int i=0;i<8;i++){ final int ii=i;
            Data.Island isl=Data.ISLANDS[i];
            boolean unlocked=Game.S.stage>=i*10||Game.S.cleared.contains(i*10);
            LinearLayout pin=Ui.col(this); pin.setGravity(Gravity.CENTER);
            TextView ic=Ui.text(this,unlocked?(i==7?"👑":"🏝️"):"🔒",26,Ui.TEXT,false);
            ic.setGravity(Gravity.CENTER);
            TextView nm=Ui.text(this,isl.n,11,selectedIsland==i?Ui.GOLD:Ui.TEXT,true);
            nm.setGravity(Gravity.CENTER);
            nm.setBackground(Ui.bg(0xB30B2238,8,selectedIsland==i?Ui.GOLD:0));
            nm.setPadding(Ui.dp(5),Ui.dp(2),Ui.dp(5),Ui.dp(2));
            pin.addView(ic);pin.addView(nm);
            pin.setOnClickListener(v->{ if(unlocked){selectedIsland=ii;Sfx.play("click");showMap();}
                else toast("Qua ải "+(ii*10)+" để mở "+isl.n); });
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Ui.dp(110),Ui.dp(64));
            lp.leftMargin=0;lp.topMargin=0;
            pin.setTag(new float[]{isl.x/100f,isl.y/100f});
            mapArea.addView(pin,lp);
        }
        mapArea.post(()->{
            int w=mapArea.getWidth(),h=mapArea.getHeight();
            for(int i=0;i<mapArea.getChildCount();i++){ View pin=mapArea.getChildAt(i);
                float[] pos=(float[])pin.getTag(); if(pos==null)continue;
                pin.setX(pos[0]*w-Ui.dp(55)); pin.setY(pos[1]*h-Ui.dp(32)); }
        });
        shell.addView(mapArea,Ui.ll(-1,0,1.15f));
        // stage strip for selected island
        LinearLayout bottom=Ui.col(this);
        bottom.setBackground(Ui.bg(Ui.PANEL,0,0xFF2E5E86));
        bottom.setPadding(Ui.dp(10),Ui.dp(6),Ui.dp(10),Ui.dp(8));
        Data.Island isl=Data.ISLANDS[selectedIsland];
        bottom.addView(Ui.text(this,isl.n+" — "+isl.d+"  •  Boss: "+isl.boss,12.5f,Ui.TEXT,false));
        Ui.space(bottom,1,6);
        LinearLayout stages=Ui.row(this);
        for(int st=0;st<10;st++){ final int idx=selectedIsland*10+st;
            boolean cleared=Game.S.cleared.contains(idx);
            boolean unlocked=idx<=Game.S.stage||cleared;
            Data.StageInfo info=Data.stageInfo(idx);
            Button b=Ui.btn(this,(st+1)+(info.boss?"👑":info.elite?"⭐":"")+(cleared?"✓":""),idx==Game.S.stage);
            b.setEnabled(unlocked);
            if(!unlocked)b.setAlpha(.45f);
            b.setOnClickListener(v->startStage(idx));
            stages.addView(b,Ui.ll(0,Ui.dp(40),1));
            Ui.space(stages,4,1);
        }
        bottom.addView(stages);
        bottom.addView(Ui.text(this,"Lực chiến đội "+Game.fmt(Game.teamPower(Game.S.team))
            +" • Ải hiện tại cần ~"+Game.fmt(Data.stageInfo(Math.min(79,Game.S.stage)).power)
            +" • Thắng ải tốn 6 🍖",11.5f,Ui.MUTED,false));
        shell.addView(bottom,Ui.ll(-1,-2,0));
        setScreen("map",shell);
    }
    void startStage(int idx){
        if(Game.S.stam<6){ toast("Hết thể lực 🍖 — chờ hồi hoặc mua ở Cửa hàng"); return; }
        int isl=idx/10;
        if(idx%10==0&&!Game.S.choices.containsKey(isl)){
            showStory(idx); return;
        }
        launchStageBattle(idx);
    }
    void showStory(int idx){
        int isl=idx/10;
        LinearLayout shell=screenShell("📖 "+Data.ISLANDS[isl].n);
        LinearLayout body=Ui.col(this);
        body.setPadding(Ui.dp(18),Ui.dp(12),Ui.dp(18),Ui.dp(12));
        body.setBackground(Ui.grad(0xFF173A5C,0xFF0B2238,0,0));
        for(String[] line:Data.STORY[isl]){
            LinearLayout row=Ui.row(this);
            Hero sp=null;
            for(Hero h:Data.HEROES) if(h.name.equals(line[0])){sp=h;break;}
            if(sp!=null){ Ui.HeroIcon ic=new Ui.HeroIcon(this,sp);
                row.addView(ic,Ui.ll(Ui.dp(44),Ui.dp(44),0)); Ui.space(row,8,1); }
            LinearLayout texts=Ui.col(this);
            texts.addView(Ui.text(this,line[0],13,Ui.GOLD,true));
            TextView tx=Ui.text(this,line[1],13.5f,Ui.TEXT,false);
            texts.addView(tx);
            row.addView(texts,Ui.ll(0,-2,1));
            body.addView(row); Ui.space(body,1,10);
        }
        String[] ch=Data.CHOICES[isl];
        body.addView(Ui.text(this,"❓ "+ch[0],13.5f,0xFFFFD979,true));
        Ui.space(body,1,8);
        LinearLayout row=Ui.row(this);
        for(int i=0;i<2;i++){ final int ci=i;
            Button b=Ui.btn(this,(i==0?"A. ":"B. ")+ch[i+1],i==0);
            b.setOnClickListener(v->{
                Game.S.choices.put(isl,ci);
                String msg;
                if(ci==0){ Game.S.rel+=1; Game.S.gold+=1500+isl*600; msg="❤️ Thiện cảm +1, nhận vàng bồi hoàn"; }
                else { Game.S.perm+=1; msg="⚔️ Cả đội +1% sức mạnh vĩnh viễn"; }
                toast(msg); save(); launchStageBattle(idx);
            });
            row.addView(b,Ui.ll(0,Ui.dp(44),1)); Ui.space(row,8,1);
        }
        body.addView(row);
        shell.addView(scroll(body),Ui.ll(-1,0,1));
        setScreen("story",shell);
    }
    void launchStageBattle(int idx){
        Data.StageInfo info=Data.stageInfo(idx);
        battleIsland=info.isl;
        List<Unit> left=Battle.playerTeamUnits(Game.S.team);
        if(left.isEmpty()){ toast("Đội hình trống! Vào Đội hình xếp tướng trước"); return; }
        List<Unit> right=Battle.enemyTeamFor(info.power,info.boss,1000L+idx*37);
        startBattle(left,right,info.name,()->{
            Game.S.stam-=6;
            if(battle.winner.equals("L")){
                long gold=(long)((900+idx*160)*(info.boss?2.4:info.elite?1.6:1));
                long exp=10+idx/2; long gem=info.boss?60:info.elite?25:0;
                Game.S.gold+=gold;Game.S.exp+=exp;Game.S.gem+=gem;
                Game.S.cleared.add(idx);
                if(idx>=Game.S.stage)Game.S.stage=Math.min(80,idx+1);
                Game.addQuest("win");
                if(Math.random()<.35){ Data.Fruit f=Data.FRUITS[(int)(Math.random()*12)];
                    Game.S.fruits.put(f.id,Game.S.fruits.getOrDefault(f.id,0)+1); }
                return "Thắng! +"+Game.fmt(gold)+" 🪙 +"+exp+" 📜"+(gem>0?" +"+gem+" 💎":"");
            }
            return "Thua trận... nâng cấp tướng rồi thử lại nhé!";
        });
    }
    /* ===== HEROES GRID ===== */
    String heroFilter="all"; String heroSort="power";
    void showHeroes(){
        LinearLayout shell=screenShell("👥 Tướng ("+Game.S.heroes.size()+"/216) — chạm để xem model 3D");
        LinearLayout filters=Ui.row(this);
        filters.setPadding(Ui.dp(8),Ui.dp(5),Ui.dp(8),Ui.dp(5));
        String[][] fs={{"all","Tất cả"},{"owned","Đã có"},{"hoa","🔥 Hỏa"},{"phong","🌪️ Phong"},
            {"loi","⚡ Lôi"},{"thuy","🌊 Thủy"},{"quang","☀️ Quang"},{"am","🌑 Ám"}};
        for(String[] f:fs){ Button b=Ui.btn(this,f[1],heroFilter.equals(f[0]));
            b.setOnClickListener(v->{heroFilter=f[0];showHeroes();});
            filters.addView(b); Ui.space(filters,4,1); }
        shell.addView(filters);
        GridView grid=new GridView(this);
        grid.setNumColumns(6); grid.setPadding(Ui.dp(8),Ui.dp(4),Ui.dp(8),Ui.dp(8));
        grid.setHorizontalSpacing(Ui.dp(6)); grid.setVerticalSpacing(Ui.dp(6));
        List<Hero> list=new ArrayList<>();
        for(Hero h:Data.HEROES){
            if(heroFilter.equals("owned")&&!Game.S.heroes.containsKey(h.id))continue;
            if(!heroFilter.equals("all")&&!heroFilter.equals("owned")&&!h.el.equals(heroFilter))continue;
            list.add(h);
        }
        list.sort((a,b)->{
            boolean oa=Game.S.heroes.containsKey(a.id),ob=Game.S.heroes.containsKey(b.id);
            if(oa!=ob)return oa?-1:1;
            if(oa&&ob)return Game.heroStats(b.id).power-Game.heroStats(a.id).power;
            return b.rarity-a.rarity;
        });
        grid.setAdapter(new BaseAdapter(){
            public int getCount(){return list.size();}
            public Object getItem(int i){return list.get(i);}
            public long getItemId(int i){return i;}
            public View getView(int i,View cv,ViewGroup parent){
                Hero h=list.get(i);
                LinearLayout cell=Ui.col(MainActivity.this);
                cell.setGravity(Gravity.CENTER);
                boolean owned=Game.S.heroes.containsKey(h.id);
                cell.setBackground(Ui.bg(owned?0xE61B3A56:0x99122236,12,0xFF000000|Data.RAR_C[h.rarity]));
                cell.setPadding(Ui.dp(3),Ui.dp(5),Ui.dp(3),Ui.dp(5));
                Ui.HeroIcon ic=new Ui.HeroIcon(MainActivity.this,h); ic.owned=owned;
                cell.addView(ic,Ui.ll(Ui.dp(52),Ui.dp(52),0));
                TextView nm=Ui.text(MainActivity.this,h.name,11,Ui.TEXT,true);
                nm.setGravity(Gravity.CENTER); nm.setMaxLines(1);
                cell.addView(nm);
                Owned o=Game.S.heroes.get(h.id);
                String sub=Data.RAR_N[h.rarity]+" "+Data.EL_IC[Data.elIdx(h.el)]
                    +(owned?" Lv"+o.lv+" "+Ui.stars(o.star):"");
                TextView st=Ui.text(MainActivity.this,sub,10,
                    0xFF000000|Data.RAR_C[h.rarity],true);
                st.setGravity(Gravity.CENTER); cell.addView(st);
                cell.setOnClickListener(v->{Sfx.play("click");showDetail(h.id);});
                return cell;
            }
        });
        shell.addView(grid,Ui.ll(-1,0,1));
        setScreen("heroes",shell);
    }

    /* ===== HERO DETAIL (3D viewer 360) ===== */
    void showDetail(String id){
        detailId=id;
        Hero h=Data.HERO.get(id); Owned o=Game.S.heroes.get(id);
        Scene3D s=new Scene3D(); s.skyColor=0x6FB7E8; s.fov=40;
        s.env=Models.detailEnv(Data.EL_C[Data.elIdx(h.el)]);
        s.particleScale=particleScale();
        s.camBaseX=s.camX=-1.55f;s.camBaseY=s.camY=1.85f;s.camBaseZ=s.camZ=5.1f;
        s.lookBaseX=s.lookX=-1.55f;s.lookBaseY=s.lookY=1.05f;s.lookBaseZ=s.lookZ=0;
        Actor a=new Actor(h,-1.55f,0,0,.35f,1.06f);
        s.actors.add(a);
        scene=s; renderer.scene=s; applyGfx();
        // idle elemental particles + auto rotate until drag
        handler.postDelayed(new Runnable(){ public void run(){
            if(screen.equals("detail")&&scene==s){
                s.burst(a.x,1.2f,a.z,Data.EL_C[Data.elIdx(h.el)],3,1.2f,.05f,1.6f);
                if(!dragged)a.faceY+=.006f;
                handler.postDelayed(this,420);
            } } },420);
        LinearLayout shell=screenShell("👤 "+h.name+" — "+h.title);
        LinearLayout body=Ui.row(this);
        body.setPadding(Ui.dp(8),Ui.dp(6),Ui.dp(8),Ui.dp(6));
        // left spacer (3D viewer shows through) + hint
        FrameLayout viewer=new FrameLayout(this);
        TextView hint=Ui.text(this,"↔ Kéo để xoay 360°",11,0xCCFFFFFF,false);
        viewer.addView(hint,Ui.fl(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,0,0,0,6));
        body.addView(viewer,Ui.ll(0,-1,.9f));
        // right info panel
        LinearLayout info=Ui.col(this);
        info.setBackground(Ui.bg(Ui.PANEL,14,0xFF2E5E86));
        info.setPadding(Ui.dp(12),Ui.dp(8),Ui.dp(12),Ui.dp(8));
        Stats st=Game.heroStats(id);
        StringBuilder sb=new StringBuilder();
        sb.append(Data.RAR_N[h.rarity]).append(" ").append(Data.EL_IC[Data.elIdx(h.el)])
          .append(" Hệ ").append(Data.EL_N[Data.elIdx(h.el)])
          .append(" • ").append(Data.ROLE_IC.get(h.role)).append(" ").append(Data.ROLE_N.get(h.role))
          .append("\n🏴 ").append(Data.FACTIONS[h.faction]);
        if(o!=null) sb.append(" • Lv").append(o.lv).append(" ").append(Ui.stars(o.star))
            .append(" • Thức tỉnh ").append(o.awaken).append("/3 • Mảnh ").append(o.shards);
        sb.append("\n❤️ HP ").append(Game.fmt(st.hp)).append("  ⚔️ Công ").append(Game.fmt(st.atk))
          .append("  🛡️ Thủ ").append(Game.fmt(st.def)).append("  💨 Tốc ").append(st.spd)
          .append("  🎯 Chí mạng ").append(st.crit).append("%")
          .append("\n💪 Lực chiến ").append(Game.fmt(st.power))
          .append("\n✨ ").append(h.skill.n).append(" (Lv").append(o!=null?o.skill:1).append(")")
          .append("\n🔥 ").append(h.ult.n)
          .append("\n📖 ").append(h.bio);
        TextView infoTx=Ui.text(this,sb.toString(),12.5f,Ui.TEXT,false);
        info.addView(infoTx);
        if(o==null){
            info.addView(Ui.text(this,"🔒 Chưa sở hữu — chiêu mộ ở màn Chiêu mộ",12.5f,0xFFFFD979,true));
        } else {
            Ui.space(info,1,6);
            LinearLayout r1=Ui.row(this);
            Button lvBtn=Ui.btn(this,"⬆️ Lên cấp ("+Game.levelCost(o)+"📜 "+Game.fmt(Game.levelGold(o))+"🪙)",true);
            lvBtn.setOnClickListener(v->upgrade(id,"level"));
            Button starBtn=Ui.btn(this,o.star>=7?"★ Tối đa":"⭐ Lên sao ("+Game.starCost(o)+" mảnh)",false);
            starBtn.setOnClickListener(v->upgrade(id,"star"));
            r1.addView(lvBtn,Ui.ll(0,-2,1));Ui.space(r1,6,1);r1.addView(starBtn,Ui.ll(0,-2,1));
            info.addView(r1); Ui.space(info,1,5);
            LinearLayout r2=Ui.row(this);
            Button skBtn=Ui.btn(this,"✨ Kỹ năng Lv"+o.skill+" ("+Game.fmt(Game.skillCost(o))+"🪙)",false);
            skBtn.setOnClickListener(v->upgrade(id,"skill"));
            Button awBtn=Ui.btn(this,o.awaken>=3?"🌟 Thức tỉnh tối đa":"🌟 Thức tỉnh ("+Game.awakenCost(o)+" mảnh)",false);
            awBtn.setOnClickListener(v->upgrade(id,"awaken"));
            r2.addView(skBtn,Ui.ll(0,-2,1));Ui.space(r2,6,1);r2.addView(awBtn,Ui.ll(0,-2,1));
            info.addView(r2); Ui.space(info,1,5);
            // gear
            LinearLayout gearRow=Ui.row(this);
            for(int i=0;i<4;i++){ final int gi=i;
                Button gb=Ui.btn(this,Data.GEAR[i][1]+" +"+o.gear[i]+"\n"+Game.fmt(Game.gearCost(o.gear[i]))+"🪙",false);
                gb.setTextSize(11);
                gb.setOnClickListener(v->upgradeGear(id,gi));
                gearRow.addView(gb,Ui.ll(0,-2,1)); Ui.space(gearRow,4,1);
            }
            info.addView(gearRow); Ui.space(info,1,5);
            Data.Fruit fr=Data.fruitById(o.fruit);
            Button fruitBtn=Ui.btn(this,fr!=null?"🍎 Trái ác quỷ: "+fr.ic+" "+fr.n+" (chạm để đổi)"
                :"🍎 Gắn trái ác quỷ",false);
            fruitBtn.setOnClickListener(v->showFruitPicker(id));
            info.addView(fruitBtn);
        }
        body.addView(scroll(info),Ui.ll(0,-1,1.35f));
        shell.addView(body,Ui.ll(-1,0,1));
        setScreen("detail",shell);
    }
    void upgrade(String id,String kind){
        Owned o=Game.S.heroes.get(id); if(o==null)return;
        String msg=null;
        switch(kind){
            case "level": {
                int c=Game.levelCost(o),g=Game.levelGold(o);
                if(o.lv>=100)msg="Đã cấp tối đa";
                else if(Game.S.exp<c||Game.S.gold<g)msg="Thiếu 📜 hoặc 🪙";
                else {Game.S.exp-=c;Game.S.gold-=g;o.lv++;msg="⬆️ Lên cấp "+o.lv;}
                break; }
            case "star": {
                int c=Game.starCost(o);
                if(o.star>=7)msg="Đã 7 sao tối đa";
                else if(o.shards+Game.S.shardAll<c)msg="Thiếu mảnh (có "+o.shards+" + "+Game.S.shardAll+" vạn năng)";
                else { int use=Math.min(o.shards,c);o.shards-=use;Game.S.shardAll-=(c-use);
                    o.star++;msg="⭐ Lên "+o.star+" sao!"; }
                break; }
            case "skill": {
                int c=Game.skillCost(o);
                if(o.skill>=10)msg="Kỹ năng tối đa";
                else if(Game.S.gold<c)msg="Thiếu 🪙";
                else {Game.S.gold-=c;o.skill++;msg="✨ Kỹ năng Lv"+o.skill;}
                break; }
            case "awaken": {
                int c=Game.awakenCost(o);
                if(o.awaken>=3)msg="Đã thức tỉnh tối đa";
                else if(o.shards+Game.S.shardAll<c)msg="Thiếu mảnh thức tỉnh";
                else { int use=Math.min(o.shards,c);o.shards-=use;Game.S.shardAll-=(c-use);
                    o.awaken++;msg="🌟 Thức tỉnh bậc "+o.awaken+"!"; }
                break; }
        }
        if(msg!=null){ toast(msg); Sfx.play(msg.startsWith("Thiếu")||msg.contains("tối đa")?"click":"gacha");
            if(!msg.startsWith("Thiếu"))Game.addQuest("upgrade");
            save(); showDetail(id); }
    }
    void upgradeGear(String id,int gi){
        Owned o=Game.S.heroes.get(id); if(o==null)return;
        int c=Game.gearCost(o.gear[gi]);
        if(o.gear[gi]>=30){toast("Trang bị tối đa +30");return;}
        if(Game.S.gold<c){toast("Thiếu 🪙");return;}
        Game.S.gold-=c;o.gear[gi]++;Game.addQuest("upgrade");
        toast(Data.GEAR[gi][0]+" +"+o.gear[gi]);Sfx.play("coin");save();showDetail(id);
    }
    void showFruitPicker(String id){
        Owned o=Game.S.heroes.get(id);
        AlertDialog.Builder bd=new AlertDialog.Builder(this);
        bd.setTitle("🍎 Trái ác quỷ");
        List<String> labels=new ArrayList<>(); List<String> ids=new ArrayList<>();
        labels.add("Tháo trái hiện tại"); ids.add(null);
        for(Data.Fruit f:Data.FRUITS){
            int have=Game.S.fruits.getOrDefault(f.id,0);
            labels.add(f.ic+" "+f.n+" (+"+f.val+"% "+f.stat+") — có "+have);
            ids.add(f.id);
        }
        bd.setItems(labels.toArray(new String[0]),(d,which)->{
            String fid=ids.get(which);
            if(fid==null){ if(o.fruit!=null){Game.S.fruits.put(o.fruit,
                Game.S.fruits.getOrDefault(o.fruit,0)+1);o.fruit=null;} }
            else {
                if(Game.S.fruits.getOrDefault(fid,0)<=0){toast("Chưa có trái này — đánh ải/tháp để rơi");return;}
                if(o.fruit!=null)Game.S.fruits.put(o.fruit,Game.S.fruits.getOrDefault(o.fruit,0)+1);
                Game.S.fruits.put(fid,Game.S.fruits.get(fid)-1);
                o.fruit=fid;
            }
            Sfx.play("gacha");save();showDetail(id);
        });
        bd.setNegativeButton("Đóng",null);
        bd.show();
    }

    /* ===== TEAM (HTHT formation 2 front / 4 back) ===== */
    void showTeam(){
        LinearLayout shell=screenShell("⚔️ Đội hình — 2 hàng trước đỡ đòn, 4 hàng sau tấn công");
        LinearLayout body=Ui.col(this);
        body.setPadding(Ui.dp(14),Ui.dp(8),Ui.dp(14),Ui.dp(8));
        body.setBackground(Ui.grad(0xFF173A5C,0xFF0B2238,0,0));
        Game.Bond bond=Game.bondBonus(Game.S.team);
        body.addView(Ui.text(this,"💪 Lực chiến: "+Game.fmt(Game.teamPower(Game.S.team))
            +"   •   Duyên phận: +"+bond.pct+"%"
            +(bond.notes.isEmpty()?"":" ("+String.join(", ",bond.notes)+")"),13,Ui.GOLD,true));
        Ui.space(body,1,8);
        String[] rowNames={"🛡️ HÀNG TRƯỚC (đỡ đòn)","⚔️ HÀNG SAU (tấn công / hỗ trợ)"};
        int[][] rows={{0,1},{2,3,4,5}};
        for(int r=0;r<2;r++){
            body.addView(Ui.text(this,rowNames[r],12.5f,Ui.MUTED,true));
            LinearLayout row=Ui.row(this);
            for(int slot:rows[r]){ final int sl=slot;
                String id=Game.S.team[slot];
                LinearLayout cell=Ui.col(this); cell.setGravity(Gravity.CENTER);
                cell.setBackground(Ui.bg(0xE61B3A56,12,id!=null?0xFF000000|Data.RAR_C[Data.HERO.get(id).rarity]:0xFF3D6B99));
                cell.setPadding(Ui.dp(4),Ui.dp(6),Ui.dp(4),Ui.dp(6));
                if(id!=null){
                    Ui.HeroIcon ic=new Ui.HeroIcon(this,Data.HERO.get(id));
                    cell.addView(ic,Ui.ll(Ui.dp(56),Ui.dp(56),0));
                    TextView nm=Ui.text(this,Data.HERO.get(id).name,11.5f,Ui.TEXT,true);
                    nm.setGravity(Gravity.CENTER); cell.addView(nm);
                    TextView pw=Ui.text(this,"💪"+Game.fmt(Game.heroStats(id).power),10.5f,Ui.MUTED,false);
                    pw.setGravity(Gravity.CENTER); cell.addView(pw);
                } else {
                    TextView plus=Ui.text(this,"＋",30,Ui.MUTED,true);
                    plus.setGravity(Gravity.CENTER); cell.addView(plus);
                    TextView nm=Ui.text(this,"Trống",11.5f,Ui.MUTED,false);
                    nm.setGravity(Gravity.CENTER); cell.addView(nm);
                }
                cell.setOnClickListener(v->pickHeroForSlot(sl));
                row.addView(cell,Ui.ll(0,Ui.dp(104),1)); Ui.space(row,6,1);
            }
            body.addView(row); Ui.space(body,1,8);
        }
        LinearLayout btns=Ui.row(this);
        Button auto=Ui.btn(this,"🤖 Xếp đội mạnh nhất",true);
        auto.setOnClickListener(v->{autoTeam();save();showTeam();toast("Đã xếp 2 đỡ đòn + 4 hàng sau mạnh nhất");});
        Button clear=Ui.btn(this,"🧹 Xóa đội",false);
        clear.setOnClickListener(v->{Game.S.team=new String[6];save();showTeam();});
        btns.addView(auto,Ui.ll(0,-2,1));Ui.space(btns,8,1);btns.addView(clear,Ui.ll(0,-2,1));
        body.addView(btns);
        shell.addView(scroll(body),Ui.ll(-1,0,1));
        setScreen("team",shell);
    }
    void autoTeam(){
        List<String> owned=new ArrayList<>(Game.S.heroes.keySet());
        owned.sort((a,b)->Game.heroStats(b).power-Game.heroStats(a).power);
        String[] team=new String[6]; Set<String> used=new HashSet<>();
        int front=0;
        for(String id:owned){ if(front>=2)break;
            if(Data.HERO.get(id).role.equals("tank")){team[front++]=id;used.add(id);} }
        for(String id:owned){ if(front>=2)break;
            if(!used.contains(id)){team[front++]=id;used.add(id);} }
        int back=2;
        for(String id:owned){ if(back>=6)break;
            if(!used.contains(id)){team[back++]=id;used.add(id);} }
        Game.S.team=team;
    }
    void pickHeroForSlot(int slot){
        List<String> owned=new ArrayList<>(Game.S.heroes.keySet());
        owned.sort((a,b)->Game.heroStats(b).power-Game.heroStats(a).power);
        List<String> labels=new ArrayList<>();
        labels.add("— Để trống —");
        for(String id:owned){ Hero h=Data.HERO.get(id);
            boolean inTeam=Arrays.asList(Game.S.team).contains(id);
            labels.add((inTeam?"✓ ":"")+Data.RAR_N[h.rarity]+" "+h.name+" 💪"+Game.fmt(Game.heroStats(id).power)); }
        new AlertDialog.Builder(this)
            .setTitle(slot<2?"Chọn tướng hàng trước":"Chọn tướng hàng sau")
            .setItems(labels.toArray(new String[0]),(d,which)->{
                if(which==0)Game.S.team[slot]=null;
                else { String id=owned.get(which-1);
                    for(int i=0;i<6;i++)if(id.equals(Game.S.team[i]))Game.S.team[i]=null;
                    Game.S.team[slot]=id; }
                Sfx.play("click");save();showTeam();
            })
            .setNegativeButton("Đóng",null).show();
    }

    /* ===== GACHA ===== */
    void showGacha(){
        LinearLayout shell=screenShell("🎲 Chiêu mộ tướng");
        LinearLayout body=Ui.col(this);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(Ui.dp(16),Ui.dp(10),Ui.dp(16),Ui.dp(10));
        body.setBackground(Ui.grad(0xFF2A1B4A,0xFF0B2238,0,0));
        body.addView(Ui.text(this,"🎲 QUÁN RƯỢU HẢI TẶC",20,Ui.GOLD,true));
        body.addView(Ui.text(this,"Tỉ lệ: UR 3% • SSR 12% • SR 40% • R 45% • Bảo hiểm UR sau 50 lượt (đang "
            +Game.S.pity+"/50) • Trùng tướng đổi thành mảnh",12.5f,Ui.TEXT,false));
        Ui.space(body,1,10);
        LinearLayout row=Ui.row(this);
        Button x1=Ui.btn(this,"Chiêu mộ x1\n1 🎟️ hoặc 300 💎",true);
        x1.setOnClickListener(v->doGacha(1));
        Button x10=Ui.btn(this,"Chiêu mộ x10\n10 🎟️ hoặc 2700 💎",true);
        x10.setOnClickListener(v->doGacha(10));
        row.addView(x1,Ui.ll(0,Ui.dp(56),1));Ui.space(row,10,1);row.addView(x10,Ui.ll(0,Ui.dp(56),1));
        body.addView(row);
        Ui.space(body,1,8);
        body.addView(Ui.text(this,"Đã chiêu mộ "+Game.S.totalPulls+" lượt • Sở hữu "
            +Game.S.heroes.size()+"/216 tướng",12,Ui.MUTED,false));
        shell.addView(body,Ui.ll(-1,0,1));
        setScreen("gacha",shell);
    }
    void doGacha(int n){
        int ticketCost=n,gemCost=n==10?2700:300;
        if(Game.S.ticket>=ticketCost)Game.S.ticket-=ticketCost;
        else if(Game.S.gem>=gemCost)Game.S.gem-=gemCost;
        else { toast("Thiếu 🎟️ và 💎"); return; }
        Rng rng=new Rng(System.nanoTime());
        List<Hero> results=new ArrayList<>(); List<Boolean> isNew=new ArrayList<>();
        for(int i=0;i<n;i++){
            Hero h=Game.pullOne(rng); results.add(h);
            Game.S.totalPulls++; Game.addQuest("gacha");
            if(Game.S.heroes.containsKey(h.id)){
                Owned o=Game.S.heroes.get(h.id);
                o.shards+=h.rarity==5?40:h.rarity==4?20:h.rarity==3?10:5;
                isNew.add(false);
            } else { Game.S.heroes.put(h.id,new Owned()); isNew.add(true); }
        }
        Sfx.play("gacha"); save();
        // result dialog with icons
        LinearLayout grid=Ui.col(this);
        grid.setPadding(Ui.dp(10),Ui.dp(6),Ui.dp(10),Ui.dp(6));
        for(int r=0;r<(n+4)/5;r++){
            LinearLayout row=Ui.row(this);
            for(int cix=0;cix<5&&r*5+cix<n;cix++){
                Hero h=results.get(r*5+cix); boolean nw=isNew.get(r*5+cix);
                LinearLayout cell=Ui.col(this); cell.setGravity(Gravity.CENTER);
                cell.setBackground(Ui.bg(0xFF1B3A56,10,0xFF000000|Data.RAR_C[h.rarity]));
                cell.setPadding(Ui.dp(3),Ui.dp(5),Ui.dp(3),Ui.dp(5));
                Ui.HeroIcon ic=new Ui.HeroIcon(this,h);
                cell.addView(ic,Ui.ll(Ui.dp(48),Ui.dp(48),0));
                TextView nm=Ui.text(this,h.name,10.5f,Ui.TEXT,true);nm.setGravity(Gravity.CENTER);
                cell.addView(nm);
                TextView sub=Ui.text(this,Data.RAR_N[h.rarity]+(nw?" MỚI!":" +mảnh"),10,
                    0xFF000000|Data.RAR_C[h.rarity],true);
                sub.setGravity(Gravity.CENTER);cell.addView(sub);
                cell.setOnClickListener(v->showDetail(h.id));
                row.addView(cell,Ui.ll(0,-2,1));Ui.space(row,5,1);
            }
            grid.addView(row);Ui.space(grid,1,5);
        }
        new AlertDialog.Builder(this).setTitle("🎲 Kết quả chiêu mộ")
            .setView(scroll(grid))
            .setPositiveButton("Nhận", (d,w)->showGacha())
            .setCancelable(false).show();
    }

    /* ===== MODES ===== */
    void showModes(){
        LinearLayout shell=screenShell("🏟️ Hoạt động");
        LinearLayout body=Ui.col(this);
        body.setPadding(Ui.dp(14),Ui.dp(8),Ui.dp(14),Ui.dp(8));
        body.setBackground(Ui.grad(0xFF173A5C,0xFF0B2238,0,0));
        Object[][] modes={
            {"🗼 Tháp Hải Tặc — tầng "+Game.S.tower,
             "Leo tháp vô tận, địch mạnh dần. Thưởng vàng + mảnh + trái ác quỷ.",
             (Runnable)this::startTower},
            {"🏟️ Đấu Trường — điểm "+Game.S.arena+" (thắng "+Game.S.arenaWins+")",
             "Đấu với đội hải tặc ngẫu nhiên quanh mức điểm của bạn.",
             (Runnable)this::startArena},
            {"💎 Săn Kho Báu — còn "+Game.S.treasureLeft+"/3 lượt hôm nay",
             "Đào kho báu trên đảo hoang, nhận vàng/kim cương/vé.",
             (Runnable)this::startTreasure},
            {"👹 Boss Thế Giới — Vua Biển Cả",
             "Thử sức với boss lực chiến 135.000. Thắng nhận 500 💎.",
             (Runnable)this::startWorldBoss}};
        for(Object[] m:modes){
            LinearLayout card=Ui.col(this);
            card.setBackground(Ui.bg(Ui.PANEL,14,0xFF2E5E86));
            card.setPadding(Ui.dp(14),Ui.dp(10),Ui.dp(14),Ui.dp(10));
            card.addView(Ui.text(this,(String)m[0],15,Ui.GOLD,true));
            card.addView(Ui.text(this,(String)m[1],12.5f,Ui.TEXT,false));
            Ui.space(card,1,6);
            Button go=Ui.btn(this,"Vào ngay ▶",true);
            Runnable action=(Runnable)m[2];
            go.setOnClickListener(v->action.run());
            card.addView(go);
            body.addView(card); Ui.space(body,1,10);
        }
        shell.addView(scroll(body),Ui.ll(-1,0,1));
        setScreen("modes",shell);
    }
    void startTower(){
        int floor=Game.S.tower;
        int power=(int)(5200*Math.pow(1.16,floor-1));
        battleIsland=Math.min(7,floor/6);
        startBattle(Battle.playerTeamUnits(Game.S.team),
            Battle.enemyTeamFor(power,floor%5==0,9000+floor*13),
            "🗼 Tháp tầng "+floor,()->{
                Game.addQuest("tower");
                if(battle.winner.equals("L")){
                    Game.S.tower++;
                    long gold=1200+floor*350; Game.S.gold+=gold;
                    Game.S.shardAll+=floor%5==0?20:6;
                    if(Math.random()<.3){Data.Fruit f=Data.FRUITS[(int)(Math.random()*12)];
                        Game.S.fruits.put(f.id,Game.S.fruits.getOrDefault(f.id,0)+1);}
                    return "Qua tầng "+floor+"! +"+Game.fmt(gold)+" 🪙 +mảnh vạn năng";
                }
                return "Dừng ở tầng "+floor+". Nâng cấp rồi leo tiếp!";
            });
    }
    void startArena(){
        int power=(int)(Game.teamPower(Game.S.team)*(.82+Math.random()*.36));
        battleIsland=(int)(Math.random()*8);
        startBattle(Battle.playerTeamUnits(Game.S.team),
            Battle.enemyTeamFor(power,false,System.nanoTime()%100000),
            "🏟️ Đấu trường ("+Game.S.arena+" điểm)",()->{
                Game.addQuest("arena");
                if(battle.winner.equals("L")){
                    Game.S.arena+=24;Game.S.arenaWins++;Game.S.gem+=30;Game.S.gold+=2500;
                    return "Thắng đấu trường! +24 điểm +30 💎 +2.500 🪙";
                }
                Game.S.arena=Math.max(0,Game.S.arena-14);
                return "Thua đấu trường, -14 điểm.";
            });
    }
    void startTreasure(){
        if(Game.S.treasureLeft<=0){toast("Hết lượt săn kho báu hôm nay");return;}
        Game.S.treasureLeft--;
        int power=(int)(Game.teamPower(Game.S.team)*.7);
        battleIsland=(int)(Math.random()*8);
        startBattle(Battle.playerTeamUnits(Game.S.team),
            Battle.enemyTeamFor(power,false,System.nanoTime()%100000),
            "💎 Săn kho báu",()->{
                if(battle.winner.equals("L")){
                    long gold=6000+(long)(Math.random()*9000);
                    Game.S.gold+=gold;Game.S.gem+=25;Game.S.ticket+=1;
                    return "Đào được kho báu! +"+Game.fmt(gold)+" 🪙 +25 💎 +1 🎟️";
                }
                return "Kho báu bị cướp mất...";
            });
    }
    void startWorldBoss(){
        battleIsland=7;
        startBattle(Battle.playerTeamUnits(Game.S.team),
            Battle.enemyTeamFor(135000,true,777),
            "👹 Boss: Vua Biển Cả",()->{
                if(battle.winner.equals("L")){
                    Game.S.gem+=500;Game.S.gold+=60000;
                    return "Hạ Vua Biển Cả! +500 💎 +60.000 🪙";
                }
                return "Vua Biển Cả quá mạnh...";
            });
    }

    /* ===== QUESTS / SHOP / MOD / SETTINGS ===== */
    void showQuests(){
        LinearLayout shell=screenShell("📜 Nhiệm vụ hằng ngày");
        LinearLayout body=Ui.col(this);
        body.setPadding(Ui.dp(14),Ui.dp(8),Ui.dp(14),Ui.dp(8));
        body.setBackground(Ui.grad(0xFF173A5C,0xFF0B2238,0,0));
        for(Object[] q:Game.QUESTS){
            String id=(String)q[0]; int need=(int)q[2];
            int prog=Math.min(need,Game.questProgress(id));
            boolean claimed=Game.S.ach.getOrDefault("q_"+id,0)==1;
            LinearLayout card=Ui.row(this);
            card.setBackground(Ui.bg(Ui.PANEL,12,0xFF2E5E86));
            card.setPadding(Ui.dp(12),Ui.dp(8),Ui.dp(12),Ui.dp(8));
            LinearLayout texts=Ui.col(this);
            String[][] rw=(String[][])q[3];
            StringBuilder rws=new StringBuilder();
            for(String[] r:rw)rws.append("+").append(r[1]).append(" ").append(
                r[0].equals("gold")?"🪙":r[0].equals("gem")?"💎":r[0].equals("ticket")?"🎟️":"📜").append(" ");
            texts.addView(Ui.text(this,(String)q[1]+"  ("+prog+"/"+need+")",13.5f,Ui.TEXT,true));
            texts.addView(Ui.text(this,"Thưởng: "+rws,12,Ui.MUTED,false));
            card.addView(texts,Ui.ll(0,-2,1));
            Button claim=Ui.btn(this,claimed?"Đã nhận":prog>=need?"Nhận thưởng":"Chưa xong",prog>=need&&!claimed);
            claim.setEnabled(prog>=need&&!claimed);
            claim.setOnClickListener(v->{
                for(String[] r:rw)Game.give(r[0],Long.parseLong(r[1]));
                Game.S.ach.put("q_"+id,1);Sfx.play("coin");save();showQuests();
            });
            card.addView(claim);
            body.addView(card);Ui.space(body,1,8);
        }
        body.addView(Ui.text(this,"🏆 Thành tựu: thắng "+Game.S.wins+"/"+Game.S.battles
            +" trận • sở hữu "+Game.S.heroes.size()+"/216 tướng • ải "
            +Math.min(80,Game.S.stage+1)+"/80 • tháp tầng "+Game.S.tower,12.5f,Ui.MUTED,false));
        shell.addView(scroll(body),Ui.ll(-1,0,1));
        setScreen("quests",shell);
    }
    void showShop(){
        LinearLayout shell=screenShell("🛒 Cửa hàng");
        LinearLayout body=Ui.col(this);
        body.setPadding(Ui.dp(14),Ui.dp(8),Ui.dp(14),Ui.dp(8));
        body.setBackground(Ui.grad(0xFF173A5C,0xFF0B2238,0,0));
        Object[][] items={
            {"🎟️ Vé chiêu mộ x1","100 💎",(Runnable)()->buy(0,100,()->Game.S.ticket+=1)},
            {"🎟️ Vé chiêu mộ x10","900 💎",(Runnable)()->buy(0,900,()->Game.S.ticket+=10)},
            {"🪙 50.000 vàng","200 💎",(Runnable)()->buy(0,200,()->Game.S.gold+=50000)},
            {"📜 Sách kinh nghiệm x100","150 💎",(Runnable)()->buy(0,150,()->Game.S.exp+=100)},
            {"🍖 Đùi gà hồi 60 thể lực","80 💎",(Runnable)()->buy(0,80,()->Game.S.stam=Math.min(999,Game.S.stam+60))},
            {"🧩 Mảnh vạn năng x30","300 💎",(Runnable)()->buy(0,300,()->Game.S.shardAll+=30)},
            {"💎 100 kim cương","100.000 🪙",(Runnable)()->buy(100000,0,()->Game.S.gem+=100)}};
        for(Object[] it:items){
            LinearLayout card=Ui.row(this);
            card.setBackground(Ui.bg(Ui.PANEL,12,0xFF2E5E86));
            card.setPadding(Ui.dp(12),Ui.dp(8),Ui.dp(12),Ui.dp(8));
            card.addView(Ui.text(this,(String)it[0],14,Ui.TEXT,true),Ui.ll(0,-2,1));
            Button b=Ui.btn(this,(String)it[1],true);
            Runnable action=(Runnable)it[2];
            b.setOnClickListener(v->action.run());
            card.addView(b);
            body.addView(card);Ui.space(body,1,8);
        }
        shell.addView(scroll(body),Ui.ll(-1,0,1));
        setScreen("shop",shell);
    }
    void buy(long goldCost,long gemCost,Runnable apply){
        if(Game.S.gold<goldCost||Game.S.gem<gemCost){toast("Không đủ tài nguyên");return;}
        Game.S.gold-=goldCost;Game.S.gem-=gemCost;apply.run();
        Sfx.play("coin");save();showShop();toast("Đã mua!");
    }
    void showMod(){
        LinearLayout shell=screenShell("🛠️ MOD menu");
        LinearLayout body=Ui.col(this);
        body.setPadding(Ui.dp(14),Ui.dp(8),Ui.dp(14),Ui.dp(8));
        body.setBackground(Ui.grad(0xFF173A5C,0xFF0B2238,0,0));
        body.addView(Ui.text(this,"MOD chỉ áp dụng cho game này (offline, save của bạn).",12.5f,Ui.MUTED,false));
        Ui.space(body,1,8);
        Object[][] mods={
            {"🪙 +1.000.000 vàng",(Runnable)()->{Game.S.gold+=1000000;}},
            {"💎 +10.000 kim cương",(Runnable)()->{Game.S.gem+=10000;}},
            {"🎟️ +100 vé chiêu mộ",(Runnable)()->{Game.S.ticket+=100;}},
            {"📜 +10.000 sách kinh nghiệm",(Runnable)()->{Game.S.exp+=10000;}},
            {"🧩 +1.000 mảnh vạn năng",(Runnable)()->{Game.S.shardAll+=1000;}},
            {"🍖 Thể lực tối đa",(Runnable)()->{Game.S.stam=999;}},
            {"👥 Mở khóa toàn bộ 216 tướng",(Runnable)()->{
                for(Hero h:Data.HEROES)Game.S.heroes.putIfAbsent(h.id,new Owned());}},
            {"⬆️ Toàn đội Lv100 + 7 sao",(Runnable)()->{
                for(String id:Game.S.team)if(id!=null){Owned o=Game.S.heroes.get(id);
                    if(o!=null){o.lv=100;o.star=7;o.skill=10;}}}},
            {"🗺️ Mở khóa 80 ải",(Runnable)()->{Game.S.stage=79;
                for(int i=0;i<80;i++)Game.S.cleared.add(i);}},
            {"🍎 +5 mỗi loại trái ác quỷ",(Runnable)()->{
                for(Data.Fruit f:Data.FRUITS)
                    Game.S.fruits.put(f.id,Game.S.fruits.getOrDefault(f.id,0)+5);}}};
        GridLayout grid=new GridLayout(this); grid.setColumnCount(2);
        for(Object[] m:mods){
            Button b=Ui.btn(this,(String)m[0],false);
            Runnable action=(Runnable)m[1];
            b.setOnClickListener(v->{action.run();Sfx.play("coin");save();toast("Đã áp dụng MOD");showMod();});
            GridLayout.LayoutParams gp=new GridLayout.LayoutParams();
            gp.width=0;gp.height=Ui.dp(46);
            gp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
            gp.setMargins(Ui.dp(4),Ui.dp(4),Ui.dp(4),Ui.dp(4));
            grid.addView(b,gp);
        }
        body.addView(grid); Ui.space(body,1,8);
        LinearLayout godRow=Ui.row(this);
        godRow.addView(Ui.text(this,"🛡️ Bất tử trong trận: "+(Game.S.god?"BẬT":"TẮT"),13.5f,Ui.TEXT,true),
            Ui.ll(0,-2,1));
        Button godBtn=Ui.btn(this,Game.S.god?"Tắt":"Bật",Game.S.god);
        godBtn.setOnClickListener(v->{Game.S.god=!Game.S.god;save();showMod();});
        godRow.addView(godBtn);
        body.addView(godRow); Ui.space(body,1,10);
        Button reset=Ui.btn(this,"🗑️ Xóa save, chơi lại từ đầu",false);
        reset.setOnClickListener(v->new AlertDialog.Builder(this)
            .setTitle("Xóa save?")
            .setMessage("Toàn bộ tiến trình sẽ mất. Không khôi phục được.")
            .setPositiveButton("Xóa",(d,w)->{Game.S=new State();save();showLobby();})
            .setNegativeButton("Hủy",null).show());
        body.addView(reset);
        shell.addView(scroll(body),Ui.ll(-1,0,1));
        setScreen("mod",shell);
    }
    void showSettings(){
        LinearLayout shell=screenShell("⚙️ Cài đặt");
        LinearLayout body=Ui.col(this);
        body.setPadding(Ui.dp(14),Ui.dp(8),Ui.dp(14),Ui.dp(8));
        body.setBackground(Ui.grad(0xFF173A5C,0xFF0B2238,0,0));
        body.addView(Ui.text(this,"🎨 Đồ họa 3D (Redmi Note 10: nên để Trung)",14,Ui.GOLD,true));
        LinearLayout gfxRow=Ui.row(this);
        String[][] gfxs={{"low","Thấp"},{"med","Trung"},{"high","Cao"}};
        for(String[] g:gfxs){ Button b=Ui.btn(this,g[1],Game.S.gfx.equals(g[0]));
            b.setOnClickListener(v->{Game.S.gfx=g[0];save();applyGfx();showSettings();});
            gfxRow.addView(b,Ui.ll(0,-2,1));Ui.space(gfxRow,6,1); }
        body.addView(gfxRow); Ui.space(body,1,12);
        Object[][] toggles={
            {"🎵 Nhạc nền",Game.S.music,(Runnable)()->{Game.S.music=!Game.S.music;
                Sfx.musicOn=Game.S.music;if(Game.S.music)Sfx.startMusic();else Sfx.stopMusic();}},
            {"🔊 Hiệu ứng âm thanh",Game.S.sfx,(Runnable)()->{Game.S.sfx=!Game.S.sfx;Sfx.sfxOn=Game.S.sfx;}},
            {"🤖 Tự động tung tuyệt kỹ",Game.S.auto,(Runnable)()->{Game.S.auto=!Game.S.auto;}}};
        for(Object[] t:toggles){
            LinearLayout row=Ui.row(this);
            row.addView(Ui.text(this,(String)t[0]+": "+((boolean)t[1]?"BẬT":"TẮT"),13.5f,Ui.TEXT,true),
                Ui.ll(0,-2,1));
            Button b=Ui.btn(this,(boolean)t[1]?"Tắt":"Bật",(boolean)t[1]);
            Runnable action=(Runnable)t[2];
            b.setOnClickListener(v->{action.run();save();showSettings();});
            row.addView(b);
            body.addView(row);Ui.space(body,1,8);
        }
        Ui.space(body,1,6);
        body.addView(Ui.text(this,"Huyền Thoại Hải Tặc v2.0.0 — Engine 3D native (OpenGL ES 3.0), "
            +"offline, không quảng cáo. 216 tướng gốc, 80 ải.\n"
            +"Sao chép báo lỗi nếu gặp bug:",12,Ui.MUTED,false));
        Button copy=Ui.btn(this,"📋 Sao chép báo lỗi",false);
        copy.setOnClickListener(v->{
            String report="HTHT v2.0.0 native3d | stage="+Game.S.stage+" heroes="+Game.S.heroes.size()
                +" battles="+Game.S.battles+" gfx="+Game.S.gfx
                +" android="+Build.VERSION.RELEASE+" model="+Build.MODEL;
            android.content.ClipboardManager cm=(android.content.ClipboardManager)
                getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("bug",report));
            toast("Đã sao chép báo lỗi");
        });
        body.addView(copy);
        shell.addView(scroll(body),Ui.ll(-1,0,1));
        setScreen("settings",shell);
    }
    /* ===== BATTLE 3D (HTHT formation/camera/labels) ===== */
    void startBattle(List<Unit> left,List<Unit> right,String title,
                     java.util.function.Supplier<String> reward){
        if(left.isEmpty()){toast("Đội hình trống! Vào Đội hình xếp tướng trước");showTeam();return;}
        battleTitle=title; battleReward=reward; battleBusy=false; battleOver=false; pendingUlt=null;
        battle=new Battle(left,right,System.nanoTime()%1000000,Game.S.god);
        battle.autoUlt=Game.S.auto;
        Game.S.battles++; Game.addQuest("battle");
        Scene3D s=new Scene3D();
        s.skyColor=battleIsland%2==1?0xF2A65E:0x87C5E8; s.fov=41;
        s.env=Models.battleEnv(battleIsland); s.particleScale=particleScale();
        s.camBaseX=s.camX=0;s.camBaseY=s.camY=4.35f;s.camBaseZ=s.camZ=10.4f;
        s.lookBaseX=s.lookX=0;s.lookBaseY=s.lookY=.9f;s.lookBaseZ=s.lookZ=0;
        float[][] slot={{-2.05f,-1.3f},{-2.05f,1.3f},{-4.05f,-2.75f},
                        {-4.05f,-.92f},{-4.05f,.92f},{-4.05f,2.75f}};
        unitActor.clear(); unitLabel.clear();
        for(Unit u:battle.units){
            float[] p=slot[Math.min(5,u.slot)];
            float x=u.side.equals("L")?p[0]:-p[0];
            float face=u.side.equals("L")?(float)(Math.PI/2-.36):(float)(-Math.PI/2+.36);
            Actor a=new Actor(Data.HERO.get(u.id),x,.14f,p[1],face,u.boss?1.5f:1.16f);
            a.unit=u; s.actors.add(a); unitActor.put(u,a);
        }
        scene=s; renderer.scene=s; applyGfx();
        // HUD
        FrameLayout lay=new FrameLayout(this);
        LinearLayout top=Ui.row(this);
        top.setBackground(Ui.grad(0xE61B3A56,0xE6122E47,0,0xFF2E5E86));
        top.setPadding(Ui.dp(8),Ui.dp(4),Ui.dp(8),Ui.dp(4));
        Button flee=Ui.btn(this,"🏳️ Rút lui",false);
        flee.setOnClickListener(v->confirmFlee());
        top.addView(flee);Ui.space(top,8,1);
        top.addView(Ui.text(this,"⚔️ "+title,15,Ui.GOLD,true));
        View sp=new View(this);top.addView(sp,Ui.ll(0,1,1));
        autoBtn=Ui.btn(this,"🤖 Auto: "+(battle.autoUlt?"BẬT":"TẮT"),battle.autoUlt);
        autoBtn.setOnClickListener(v->{
            battle.autoUlt=!battle.autoUlt;Game.S.auto=battle.autoUlt;save();
            autoBtn.setText("🤖 Auto: "+(battle.autoUlt?"BẬT":"TẮT"));
            toast(battle.autoUlt?"Tự động tung tuyệt kỹ":"Tắt auto — chạm tướng sáng vàng để tung tuyệt kỹ");
        });
        top.addView(autoBtn);Ui.space(top,6,1);
        speedBtn=Ui.btn(this,"⏩ x"+Game.S.speed,false);
        speedBtn.setOnClickListener(v->{
            Game.S.speed=Game.S.speed>=3?1:Game.S.speed+1;save();
            speedBtn.setText("⏩ x"+Game.S.speed);
        });
        top.addView(speedBtn);Ui.space(top,6,1);
        Button skip=Ui.btn(this,"⏭️ Bỏ qua",false);
        skip.setOnClickListener(v->skipBattle());
        top.addView(skip);
        lay.addView(top,Ui.fl(-1,-2,Gravity.TOP,0,0,0,0));
        battleLog=Ui.text(this,"Trận đấu bắt đầu! Hàng trước đỡ đòn, hàng sau tấn công.",12.5f,Ui.TEXT,false);
        battleLog.setBackground(Ui.bg(0xCC0B2238,12,0xFF2E5E86));
        battleLog.setPadding(Ui.dp(12),Ui.dp(6),Ui.dp(12),Ui.dp(6));
        battleLog.setGravity(Gravity.CENTER);
        lay.addView(battleLog,Ui.fl(-1,-2,Gravity.BOTTOM,60,0,60,8));
        setScreen("battle",lay);
        // labels layer (after setScreen cleared it)
        for(Unit u:battle.units){
            Ui.UnitLabel lb=new Ui.UnitLabel(this,u);
            lb.setOnClickListener(v->{
                if(u.side.equals("L")&&u.alive&&u.rage>=100&&!battleOver){
                    pendingUlt=u; toast("⚡ "+u.name+" tung tuyệt kỹ!");
                }
            });
            labelsLayer.addView(lb,new FrameLayout.LayoutParams(Ui.dp(96),Ui.dp(44)));
            unitLabel.put(u,lb);
        }
        handler.postDelayed(this::battleLoop,650);
    }
    void confirmFlee(){
        if(battleOver){showLobby();return;}
        new AlertDialog.Builder(this).setTitle("Rút lui?")
            .setMessage("Rút lui sẽ tính là thua trận này.")
            .setPositiveButton("Rút lui",(d,w)->{battleBusy=true;showLobby();})
            .setNegativeButton("Đánh tiếp",null).show();
    }
    void positionLabels(){
        if(scene==null||battle==null)return;
        int w=labelsLayer.getWidth(),h=labelsLayer.getHeight();
        if(w==0||h==0)return;
        float aspect=(float)w/h;
        for(Map.Entry<Unit,Ui.UnitLabel> e:unitLabel.entrySet()){
            Unit u=e.getKey(); Actor a=unitActor.get(u); Ui.UnitLabel lb=e.getValue();
            if(a==null)continue;
            float labelH=(u.slot>=2?2.62f:2.4f)*a.scale/1.16f;
            float[] p=scene.project(a.x,a.y+labelH,a.z,aspect,w,h);
            if(p==null||!u.alive){lb.setVisibility(View.GONE);continue;}
            lb.setVisibility(View.VISIBLE);
            lb.setX(p[0]-Ui.dp(48)); lb.setY(p[1]-Ui.dp(44));
            lb.invalidate();
        }
    }
    void log(String msg){ if(battleLog!=null)battleLog.setText(msg); }
    void floatText(Actor a,String text,int color,float size){
        if(a==null)return;
        TextView tv=Ui.text(this,text,size,color,true);
        tv.setShadowLayer(3,1,1,0xFF000000);
        labelsLayer.addView(tv,new FrameLayout.LayoutParams(-2,-2));
        int w=labelsLayer.getWidth(),h=labelsLayer.getHeight();
        float[] p=scene!=null?scene.project(a.x,a.y+1.9f,a.z,(float)w/Math.max(1,h),w,h):null;
        float x=p!=null?p[0]-Ui.dp(20):w/2f, y=p!=null?p[1]:h/2f;
        tv.setX(x);tv.setY(y);
        tv.animate().translationYBy(-Ui.dp(52)).alpha(0).setDuration(950)
            .withEndAction(()->labelsLayer.removeView(tv)).start();
    }
    void ultBanner(Unit u){
        LinearLayout banner=Ui.col(this);
        banner.setGravity(Gravity.CENTER);
        banner.setBackground(Ui.grad(0xF21B3A56,0xF20B2238,16,Ui.GOLD));
        banner.setPadding(Ui.dp(22),Ui.dp(8),Ui.dp(22),Ui.dp(8));
        banner.addView(Ui.text(this,"⚡ "+u.name,17,Ui.GOLD,true));
        banner.addView(Ui.text(this,u.ult.n,14,Ui.TEXT,true));
        FrameLayout.LayoutParams lp=Ui.fl(-2,-2,Gravity.CENTER,0,0,0,0);
        ui.addView(banner,lp);
        banner.setAlpha(0);banner.setScaleX(.8f);banner.setScaleY(.8f);
        banner.animate().alpha(1).scaleX(1).scaleY(1).setDuration(180).start();
        handler.postDelayed(()->banner.animate().alpha(0).setDuration(220)
            .withEndAction(()->ui.removeView(banner)).start(),1050);
    }
    boolean isMelee(Unit u){
        String wk=Models.look(Data.HERO.get(u.id)).weapon;
        return wk.equals("sword")||wk.equals("dual")||wk.equals("dagger")||wk.equals("fist")
            ||wk.equals("anchor")||wk.equals("hammer")||wk.equals("shield");
    }
    void battleLoop(){
        if(screen==null||!screen.equals("battle")||battle==null||battleOver)return;
        if(battleBusy){handler.postDelayed(this::battleLoop,90);return;}
        final List<BattleEvent> events=new ArrayList<>();
        battle.listener=events::add;
        Unit manual=pendingUlt; pendingUlt=null;
        battle.step(manual);
        battleBusy=true;
        playEvents(events,0);
    }
    void playEvents(List<BattleEvent> events,int idx){
        if(!screen.equals("battle"))return;
        if(idx>=events.size()){
            battleBusy=false;
            if(battle.done){finishBattle();return;}
            handler.postDelayed(this::battleLoop,Math.max(60,260/Game.S.speed));
            return;
        }
        BattleEvent e=events.get(idx);
        long delay=playEvent(e,events,idx);
        handler.postDelayed(()->playEvents(events,idx+1),
            Math.max(30,delay/Math.max(1,Game.S.speed)));
    }
    long playEvent(BattleEvent e,List<BattleEvent> events,int idx){
        switch(e.t){
            case "round": log("— Hiệp "+e.round+" —"); return 240;
            case "act": return playAct(e);
            case "dmg": {
                Actor a=unitActor.get(e.u);
                if(a!=null&&e.amt>0){
                    a.flash=.85f; if(e.u.alive)a.setState("hit");
                    int col=e.kind!=null&&e.kind.equals("crit")?0xFFFFD979:
                            e.kind!=null&&e.kind.equals("burn")?0xFFFF7A45:
                            e.kind!=null&&e.kind.equals("poison")?0xFFC084FC:0xFFFFFFFF;
                    floatText(a,(e.kind!=null&&e.kind.equals("crit")?"💥":"")+"-"+Game.fmt(e.amt),
                        col,e.kind!=null&&e.kind.equals("crit")?19:15);
                    if(scene!=null)scene.burst(a.x,1.25f,a.z,
                        e.src!=null?Data.EL_C[Data.elIdx(e.src.el)]:0xFF7A45,7,1.7f,.055f,1.8f);
                }
                Sfx.play(e.kind!=null&&e.kind.equals("crit")?"hit":"slash");
                return 130; }
            case "heal": { Actor a=unitActor.get(e.u);
                if(a!=null){floatText(a,"+"+Game.fmt(e.amt),0xFF7DFF9A,15);
                    scene.burst(a.x,1.3f,a.z,0x3FB96B,10,1.1f,.05f,2.4f);}
                Sfx.play("heal"); return 150; }
            case "shield": { Actor a=unitActor.get(e.u);
                if(a!=null){floatText(a,"🛡️+"+Game.fmt(e.amt),0xFFBFE3FF,14);
                    scene.shockwave(a.x,a.z,0x7DD3FC,1.1f);}
                return 150; }
            case "shieldHit": return 40;
            case "status": log(e.msg); return 200;
            case "skip": log(e.msg); return 260;
            case "die": { Actor a=unitActor.get(e.u);
                if(a!=null){a.dead=true;a.deadT=0;
                    scene.burst(a.x,1.1f,a.z,0xCBD5E1,16,2.2f,.06f,2.2f);
                    floatText(a,"💀 "+e.u.name,0xFFFF8A8A,14);}
                Sfx.play("die"); log(e.u.name+" đã ngã xuống!"); return 320; }
            case "end": return 60;
            default: return 60;
        }
    }
    long playAct(BattleEvent e){
        Unit u=e.u; Actor a=unitActor.get(u);
        if(a==null)return 60;
        int elColor=Data.EL_C[Data.elIdx(u.el)];
        List<Unit> tg=e.targets!=null?e.targets:Collections.emptyList();
        log((e.ult?"⚡ ":"")+u.name+" dùng "+e.skill);
        if(e.ult){ ultBanner(u); Sfx.play("ult");
            scene.camTarget=new float[]{a.x*.55f,3.1f,7.6f};
            scene.lookTarget=new float[]{a.x,1.25f,a.z};
            scene.shockwave(a.x,a.z,elColor,2.6f);
            scene.burst(a.x,1.5f,a.z,elColor,30,3.2f,.07f,3.2f);
            handler.postDelayed(()->{scene.camTarget=null;scene.lookTarget=null;},1250);
        }
        boolean melee=isMelee(u)&&!tg.isEmpty()
            &&tg.get(0).side!=u.side;
        if(melee){
            Unit t=tg.get(0); Actor ta=unitActor.get(t);
            float dir=u.side.equals("L")?1:-1;
            float tx=ta!=null?ta.x-dir*1.05f:a.homeX, tz=ta!=null?ta.z:a.homeZ;
            float sx=a.x,sz=a.z;
            a.setState("run");
            a.faceY=(float)Math.atan2(tx-sx,tz-sz);
            long runMs=430;
            scene.tween(runMs/1000f,k->{
                float ease=k*k*(3-2*k);
                a.x=sx+(tx-sx)*ease; a.z=sz+(tz-sz)*ease;
            },()->{
                a.setState("attack");
                if(ta!=null)scene.slash(ta.x,1.45f,ta.z,elColor,a.faceY);
                Sfx.play("slash");
                handler.postDelayed(()->{
                    float bx=a.x,bz=a.z;
                    a.setState("run");
                    a.faceY=(float)Math.atan2(a.homeX-bx,a.homeZ-bz);
                    scene.tween(.4f,k2->{
                        float ease=k2*k2*(3-2*k2);
                        a.x=bx+(a.homeX-bx)*ease; a.z=bz+(a.homeZ-bz)*ease;
                    },()->{a.x=a.homeX;a.z=a.homeZ;a.faceY=a.homeFace;a.setState("idle");});
                },330);
            });
            return e.ult?1250:1080;
        }
        // ranged / cast
        a.setState("cast");
        Sfx.play("cast");
        for(Unit t:tg){
            Actor ta=unitActor.get(t); if(ta==null)continue;
            int col=t.side.equals(u.side)?0x3FB96B:elColor;
            scene.projectile(a.x,2.15f,a.z,ta.x,1.45f,ta.z,col,
                e.ult?1.7f:1.1f,()->scene.burst(ta.x,1.45f,ta.z,col,e.ult?22:11,2.4f,.06f,2.2f));
        }
        if(e.ult)scene.burst(a.x,2.3f,a.z,elColor,24,2.6f,.065f,2.6f);
        return e.ult?1250:820;
    }
    void skipBattle(){
        if(battle==null||battleOver)return;
        battleBusy=true;
        battle.listener=e->{};
        battle.runToEnd(true);
        for(Unit u:battle.units){ Actor a=unitActor.get(u);
            if(a!=null&&!u.alive){a.dead=true;a.deadT=1;}
            if(a!=null){a.x=a.homeX;a.z=a.homeZ;a.faceY=a.homeFace;} }
        handler.postDelayed(this::finishBattle,420);
    }
    void finishBattle(){
        if(battleOver)return;
        battleOver=true; battleBusy=false;
        boolean win=battle.winner!=null&&battle.winner.equals("L");
        if(win)Game.S.wins++;
        String reward=battleReward!=null?battleReward.get():"";
        save();
        for(Unit u:battle.units){ Actor a=unitActor.get(u);
            if(a!=null&&u.alive&&u.side.equals(win?"L":"R"))a.setState("celebrate"); }
        Sfx.play(win?"win":"lose");
        log(win?"🏆 CHIẾN THẮNG!":"💀 THẤT BẠI");
        handler.postDelayed(()->{
            if(!screen.equals("battle"))return;
            new AlertDialog.Builder(this)
                .setTitle(win?"🏆 Chiến thắng!":"💀 Thất bại")
                .setMessage(reward)
                .setPositiveButton("Về sảnh",(d,w)->showLobby())
                .setNegativeButton("Xem đội hình",(d,w)->showTeam())
                .setCancelable(false).show();
        },1150);
    }
}
