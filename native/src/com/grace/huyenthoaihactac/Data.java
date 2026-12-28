package com.grace.huyenthoaihactac;

import java.util.*;

/** Game data: 216 original heroes, islands, story. Ported 1:1 from v1 design (same ids/names/stats seed). */
final class Rng {
    private int t;
    Rng(long seed){ t=(int)seed; }
    double next(){
        t+=0x6D2B79F5;
        int r=(t^(t>>>15))*(1|t);
        r^=r+((r^(r>>>7))*(61|r));
        return ((r^(r>>>14)) & 0xffffffffL)/4294967296.0;
    }
    int range(int n){ return (int)(next()*n); }
}

final class Hero {
    String id,name,title,el,role,bio; int rarity,faction,core=-1,seed,hp,atk,def,spd;
    Skill skill,ult;
}
final class Skill { String n,kind; double mult; int cd; Skill(String n,String k,double m,int cd){this.n=n;kind=k;mult=m;this.cd=cd;} }

final class Data {
    static final String[] EL_ID={"hoa","phong","loi","thuy","quang","am"};
    static final String[] EL_N={"Hỏa","Phong","Lôi","Thủy","Quang","Ám"};
    static final String[] EL_IC={"🔥","🌪️","⚡","🌊","☀️","🌑"};
    static final int[] EL_C={0xff7a45,0x4ade80,0xfacc15,0x38bdf8,0xfde68a,0xc084fc};
    static int elIdx(String id){ for(int i=0;i<6;i++) if(EL_ID[i].equals(id)) return i; return 0; }
    static final Map<String,String> BEATS=new HashMap<>();
    static { BEATS.put("hoa","phong");BEATS.put("phong","loi");BEATS.put("loi","thuy");
             BEATS.put("thuy","hoa");BEATS.put("quang","am");BEATS.put("am","quang"); }
    static final String[] ROLE_ID={"tank","dame","aoe","support","control"};
    static final Map<String,String> ROLE_N=new HashMap<>(), ROLE_IC=new HashMap<>();
    static { ROLE_N.put("tank","Đỡ đòn");ROLE_N.put("dame","Sát thương");ROLE_N.put("aoe","Diện rộng");
             ROLE_N.put("support","Hỗ trợ");ROLE_N.put("control","Khống chế");
             ROLE_IC.put("tank","🛡️");ROLE_IC.put("dame","⚔️");ROLE_IC.put("aoe","💥");
             ROLE_IC.put("support","💚");ROLE_IC.put("control","🌀"); }
    static final String[] FACTIONS={"Băng Sóng Xanh","Hạm Đội Hoàng Kim","Hội Thợ Săn Bão","Liên Minh San Hô",
        "Quân Tân Triều","Hải Quân Bình Minh","Băng Xương Trắng","Giáo Đoàn Sương Mù"};
    static final String[] RAR_N={"","","R","SR","SSR","UR"};
    static final int[] RAR_C={0,0,0x94a3b8,0xa78bfa,0xf5c451,0xff7ab6};
    static final double[] RAR_MULT={0,0,.82,1,1.22,1.48};

    static final String[][] CORE={
        {"quoc","Quốc","Thuyền Trưởng Sóng Xanh","quang","dame","5","0","Cậu trai cảng cá ôm la bàn của cha, thề vẽ lại hải đồ thế giới và đưa cả băng tới Đảo Hoàng Kim."},
        {"hongli","Hồng Ly","Kiếm Sĩ Tóc Đỏ","hoa","dame","5","0","Nữ kiếm sĩ song đao, nóng tính nhưng không bao giờ bỏ đồng đội phía sau."},
        {"baotu","Bảo Tử","Đầu Bếp Mỏ Neo","thuy","tank","4","0","Đầu bếp khổng lồ, mỏ neo trên tay là khiên, nồi súp của anh chữa được cả nỗi buồn."},
        {"tinhha","Tinh Hà","Hoa Tiêu Sao Trời","quang","support","4","0","Đọc sao như đọc sách, bản đồ của cô không bao giờ sai quá một hải lý."},
        {"khaiba","Khải Ba","Xạ Thủ Kính Đồng","loi","dame","4","2","Bắn trúng đồng xu rơi từ cột buồm. Đeo kính đồng tự chế, ít nói, đạn không ít."},
        {"moclan","Mộc Lan","Thợ Đóng Tàu","phong","tank","4","0","Đóng được thuyền từ xác tàu đắm trong một đêm. Búa của cô nặng hơn cả neo."},
        {"thanhduoc","Thanh Dược","Bác Sĩ Rừng Xanh","phong","support","4","3","Lang y của Liên Minh San Hô, thuốc đắng nhưng vết thương nào cũng lành."},
        {"camca","Cầm Ca","Nhạc Công Sóng Vỗ","thuy","support","3","0","Tiếng đàn của anh làm thủy thủ quên mệt và làm kẻ địch chậm tay chèo."},
        {"laithien","Lôi Thiên","Pháp Sư Bão Tố","loi","aoe","5","2","Kẻ gọi bão của Hội Thợ Săn Bão, tóc bạc vì bị sét đánh chín lần."},
        {"banghau","Băng Hậu","Nữ Hoàng Băng Giá","thuy","control","5","5","Đô đốc Hải Quân Bình Minh, lạnh lùng như biển bắc, công lý không khoan nhượng."},
        {"hoatam","Hỏa Tâm","Quyền Thủ Lửa","hoa","dame","4","4","Nắm đấm bốc lửa khi giận. Giận khá thường xuyên."},
        {"daquy","Dạ Quỷ","Sát Thủ Bóng Đêm","am","dame","5","7","Không ai thấy mặt Dạ Quỷ mà còn kể lại được. Chỉ thấy vệt tím trong sương."},
        {"kimphung","Kim Phụng","Đô Đốc Cánh Vàng","quang","control","5","5","Chỉ huy hạm đội Bình Minh, chiến thuật của bà được dạy trong mọi học viện hải quân."},
        {"laongu","Lão Ngư","Hiền Giả Biển Sâu","thuy","support","4","3","Sống qua ba kỷ nguyên hải tặc, biết mọi dòng hải lưu và mọi bí mật dưới đáy biển."},
        {"satco","Sắt Cổ","Người Máy Hải Tặc","loi","tank","4","1","Cỗ máy cổ của Hạm Đội Hoàng Kim, trung thành tuyệt đối với kho báu và bạn bè."},
        {"ngocnu","Ngọc Nữ","Ca Nữ San Hô","thuy","support","4","3","Người cá gốc của Liên Minh San Hô, giọng hát xoa dịu cả cơn bão."},
        {"vutieu","Vũ Tiếu","Thuần Thú Sư","phong","aoe","3","0","Bạn thân là vẹt Bắp Cải biết chửi thề ba thứ tiếng. Cả hai đều ồn ào."},
        {"kimbao","Kim Bảo","Thợ Săn Kho Báu","quang","aoe","4","1","Ngửi thấy mùi vàng cách mười hải lý. Chia phần thì rất công bằng, thật đấy."},
        {"dienquang","Điện Quang","Kiếm Khách Chớp","loi","dame","4","2","Đường kiếm nhanh hơn tiếng sấm của chính mình."},
        {"docco","Độc Cô","Dược Sư Độc","am","control","4","7","Pha độc và giải độc giỏi như nhau. Đừng uống trà cô mời nếu chưa thân."},
        {"thietson","Thiết Sơn","Khổng Lồ Khiên Neo","thuy","tank","5","4","Người khổng lồ gốc, khiên hình mỏ neo che được cả một con thuyền nhỏ."},
        {"phongvu","Phong Vũ","Vũ Công Gió","phong","control","4","6","Múa cùng gió trên boong tàu, kẻ địch chưa kịp nhìn đã bị cuốn đi."},
        {"phaothu","Pháo Thủ Râu Đồng","Kỹ Sư Đại Pháo","hoa","aoe","4","1","Một phát pháo của anh đổi được hướng một trận hải chiến."},
        {"cotuong","Cốt Tướng","Thuyền Trưởng Ma","am","aoe","5","6","Thuyền trưởng Băng Xương Trắng, lời nguyền của biển sương mù."}};
    static final Map<String,String[]> SKILL_NAMES=new HashMap<>();
    static {
        SKILL_NAMES.put("hoa",new String[]{"Viêm Long Phá","Hỏa Vũ Liên Hoàn","Bạo Diễm Quyền","Liệt Hỏa Trảm"});
        SKILL_NAMES.put("phong",new String[]{"Phong Nhận Vũ","Cuồng Phong Trảm","Bích Không Vũ","Tật Phong Kích"});
        SKILL_NAMES.put("loi",new String[]{"Lôi Đình Vạn Quân","Thiên Lôi Phá","Điện Xà Vũ","Sấm Động Cửu Thiên"});
        SKILL_NAMES.put("thuy",new String[]{"Hải Triều Cuồn Cuộn","Băng Phong Vạn Lý","Thủy Long Ngâm","Sóng Thần Phá"});
        SKILL_NAMES.put("quang",new String[]{"Thánh Quang Phán Quyết","Dương Quang Phổ Chiếu","Kim Ô Giáng Thế","Quang Minh Trảm"});
        SKILL_NAMES.put("am",new String[]{"Ám Dạ Thôn Phệ","U Minh Quỷ Trảo","Hắc Vụ Mê Hồn","Tử Thần Gọi Tên"});
    }
    static final String[] FIRST={"An","Bình","Cường","Dũng","Đạt","Giang","Hải","Hùng","Khải","Lâm","Long","Minh","Nam","Phong","Quân","Sơn","Tài","Thắng","Trung","Việt","Xuân","Yến","Chi","Dung","Hà","Lan","Mai","Ngọc","Phương","Thảo","Trang","Vân","Bảo","Châu","Diệp","Hân","Kiều","Linh","My","Nhi","Oanh","Quyên","Sen","Tâm","Uyên","Vy","Khoa","Phát","Thịnh","Vượng"};
    static final String[] EPITHET={"Sóng Bạc","Mắt Bão","Râu Gió","Chân Đất","Mỏ Neo","Buồm Đỏ","Sẹo Dài","Tay Sắt","Mắt Diều","Lưng Gù","Cười Khà","Im Lặng","Nhanh Nhẹn","Bụng Bự","Tóc Xù","Mũi Dài","Tai Vểnh","Chân Vịt","Đầu Lâu","Mắt Lé","Răng Vàng","Da Đồng","Tay Chai","Gối Mềm","Cổ Ngắn","Vai Rộng","Bàn Tay Nhỏ","Giọng Khàn","Mắt Cú","Chân Cong"};
    static final String[] ARCH={"Thuyền trưởng","Kiếm sĩ","Xạ thủ","Hoa tiêu","Đầu bếp","Bác sĩ","Thợ đóng tàu","Nhạc công","Pháo thủ","Thợ săn kho báu","Đô đốc","Sát thủ","Pháp sư biển","Thuần thú sư","Người cá gốc","Khổng lồ gốc","Dược sư","Kỹ sư","Võ sĩ","Hiền giả"};
    static final String[] BIO_T={
        "Xuất thân {arc} của {fac}, nổi tiếng khắp các cảng vì {trait}. Ước mơ lớn nhất là {dream}.",
        "{arc} lưu lạc từ đảo {isl}, gia nhập {fac} sau một trận bão lớn. Người ta nhớ tới {trait}.",
        "Trong {fac}, ai cũng nể {arc} này vì {trait}. Mục tiêu của họ là {dream}.",
        "Từng là {arc} vô danh ở cảng cá, nay tên tuổi gắn với {fac} nhờ {trait}."};
    static final String[] TRAIT={"không bao giờ bỏ chạy trước bão","chia đều chiến lợi phẩm cho thủy thủ","thuộc lòng mọi hải lưu","uống rượu như uống nước lã","sửa được mọi thứ trên thuyền","nhớ tên từng người trong băng","không sợ cả thủy quái","hát rất hay khi say","ném dao trúng đích trong bóng tối","luôn giữ lời hứa với biển"};
    static final String[] DREAM={"tìm thấy kho báu của Vua Biển Cả","vẽ xong hải đồ hoàn chỉnh","mở quán ăn trên Đảo Hoàng Kim","trả món nợ ân tình năm xưa","đưa quê nhà thoát khỏi nạn cướp biển","sở hữu con thuyền nhanh nhất đại dương"};
    static final String[] ISL_NAMES={"Đảo Mỏ Neo","Đảo Cát Vàng","Đảo Băng Tâm","Đảo Núi Lửa","Đảo Rừng Sâu","Đảo Pha Lê","Đảo Sương Ma","Đảo Hoàng Kim"};

    static Skill[] heroSkills(String el,String role,Rng rng){
        String[] pool=SKILL_NAMES.get(el);
        String a=pool[rng.range(pool.length)], b=pool[rng.range(pool.length)];
        if(b.equals(a)) b=pool[(Arrays.asList(pool).indexOf(a)+1)%pool.length];
        String kind=role.equals("tank")?"shield":role.equals("dame")?"single":role.equals("aoe")?"aoe":
                    role.equals("support")?"heal":"ctrl";
        Skill s=new Skill(a,kind,role.equals("aoe")?1.15:role.equals("support")?1.5:1.7,3);
        String uk=role.equals("support")?"healAll":role.equals("tank")?"shieldAll":
                  role.equals("control")?"ctrlAll":role.equals("aoe")?"aoe":"singleBig";
        Skill u=new Skill("Tuyệt kỹ: "+b,uk,role.equals("aoe")?2.1:role.equals("support")?2.2:3.1,0);
        return new Skill[]{s,u};
    }
    static final List<Hero> HEROES=makeHeroes();
    static final Map<String,Hero> HERO=new HashMap<>();
    static { for(Hero h:HEROES) HERO.put(h.id,h); }
    static List<Hero> makeHeroes(){
        List<Hero> out=new ArrayList<>();
        for(int i=0;i<CORE.length;i++){ String[] c=CORE[i]; Rng rng=new Rng(1000+i*77);
            Hero h=new Hero(); h.id=c[0];h.name=c[1];h.title=c[2];h.el=c[3];h.role=c[4];
            h.rarity=Integer.parseInt(c[5]);h.faction=Integer.parseInt(c[6]);h.bio=c[7];h.core=i;h.seed=1000+i*77;
            h.hp=(int)Math.round((980+rng.next()*420)*(h.role.equals("tank")?1.45:h.role.equals("support")?.9:1));
            h.atk=(int)Math.round(120+rng.next()*55); h.def=(int)Math.round(42+rng.next()*30);
            h.spd=(int)Math.round(88+rng.next()*36);
            Skill[] sk=heroSkills(h.el,h.role,rng); h.skill=sk[0];h.ult=sk[1]; out.add(h);
        }
        Set<String> used=new HashSet<>(); for(String[] c:CORE) used.add(c[1]);
        for(int i=0;i<192;i++){ Rng rng=new Rng(50000+i*131);
            String name=FIRST[i%FIRST.length]+" "+EPITHET[(i/FIRST.length)%EPITHET.length];
            if(used.contains(name)) name=name+" "+(i/(FIRST.length*EPITHET.length)+2);
            used.add(name);
            Hero h=new Hero(); h.id="g"+(i+25); h.name=name; h.seed=50000+i*131; h.core=-1;
            h.el=EL_ID[rng.range(6)]; h.role=ROLE_ID[rng.range(5)];
            double rr=rng.next(); h.rarity=rr<.06?5:rr<.24?4:rr<.62?3:2;
            h.faction=rng.range(8);
            String arc=ARCH[rng.range(ARCH.length)];
            h.title=arc+" "+EPITHET[rng.range(EPITHET.length)];
            h.bio=BIO_T[rng.range(BIO_T.length)]
                .replace("{arc}",arc.toLowerCase()).replace("{fac}",FACTIONS[h.faction])
                .replace("{trait}",TRAIT[rng.range(TRAIT.length)])
                .replace("{dream}",DREAM[rng.range(DREAM.length)])
                .replace("{isl}",ISL_NAMES[rng.range(8)]);
            h.hp=(int)Math.round((900+rng.next()*520)*(h.role.equals("tank")?1.45:h.role.equals("support")?.9:1));
            h.atk=(int)Math.round(105+rng.next()*70); h.def=(int)Math.round(36+rng.next()*38);
            h.spd=(int)Math.round(82+rng.next()*44);
            Skill[] sk=heroSkills(h.el,h.role,rng); h.skill=sk[0];h.ult=sk[1]; out.add(h);
        }
        return out;
    }

    static final class Fruit{String id,n,ic,stat;int val;Fruit(String id,String n,String ic,String s,int v){this.id=id;this.n=n;this.ic=ic;stat=s;val=v;}}
    static final Fruit[] FRUITS={
        new Fruit("fruit0","Trái Bão Tố","🌪️","atk",18),new Fruit("fruit1","Trái Sóng Thần","🌊","hp",22),
        new Fruit("fruit2","Trái Lửa Thiêng","🔥","atk",22),new Fruit("fruit3","Trái Băng Tâm","❄️","def",20),
        new Fruit("fruit4","Trái Sấm Sét","⚡","spd",16),new Fruit("fruit5","Trái Ánh Dương","☀️","atk",16),
        new Fruit("fruit6","Trái Bóng Đêm","🌑","crit",12),new Fruit("fruit7","Trái Rừng Sâu","🌿","hp",16),
        new Fruit("fruit8","Trái Kim Cương","💎","def",26),new Fruit("fruit9","Trái Gió Lốc","🌀","spd",22),
        new Fruit("fruit10","Trái San Hô","🪸","hp",26),new Fruit("fruit11","Trái Sao Băng","☄️","crit",18)};
    static Fruit fruitById(String id){ if(id==null)return null; for(Fruit f:FRUITS) if(f.id.equals(id))return f; return null; }
    static final String[][] GEAR={{"Vũ khí","🗡️","atk"},{"Giáp thuyền","🧥","def"},{"Mũ thuyền trưởng","🎩","hp"},{"Bùa biển","🧿","spd"}};

    static final class Island{String n,d,boss;int x,y,power;Island(String n,String d,String b,int x,int y,int p){this.n=n;this.d=d;boss=b;this.x=x;this.y=y;power=p;}}
    static final Island[] ISLANDS={
        new Island("Đảo Mỏ Neo","Cảng cá quê nhà của Quốc, nơi băng Sóng Xanh ra khơi.","Lão Cảng Trưởng Mỏ Neo",14,72,4800),
        new Island("Đảo Cát Vàng","Sa mạc ven biển, chợ đen của Hạm Đội Hoàng Kim.","Chúa Cát Vàng",30,52,9000),
        new Island("Đảo Băng Tâm","Biển băng phía bắc, đồn trú của Hải Quân Bình Minh.","Đô Đốc Băng Tâm",46,66,15000),
        new Island("Đảo Núi Lửa","Lò rèn của Quân Tân Triều dưới chân núi lửa.","Thợ Rèn Lửa Đỏ",58,40,24000),
        new Island("Đảo Rừng Sâu","Rừng nguyên sinh của Liên Minh San Hô và thú dữ.","Chúa Rừng Sâu",70,60,38000),
        new Island("Đảo Pha Lê","Hang pha lê phát sáng, kho báu cổ của Vua Biển Cả.","Thủ Vệ Pha Lê",80,34,58000),
        new Island("Đảo Sương Ma","Sương mù quanh năm, lãnh địa Băng Xương Trắng.","Cốt Tướng Sương Ma",88,56,88000),
        new Island("Đảo Hoàng Kim","Đảo huyền thoại cuối hải trình, nơi kho báu chờ đợi.","Vua Biển Cả",94,26,135000)};
    static final int STAGE_PER=10;
    static final class StageInfo{String name;int power,isl;boolean boss,elite;}
    static StageInfo stageInfo(int idx){
        StageInfo s=new StageInfo(); s.isl=idx/STAGE_PER; int st=idx%STAGE_PER;
        s.boss=st==9; s.elite=st==4||st==7;
        s.name=ISLANDS[s.isl].n+" "+(st+1)+(s.boss?" — BOSS":s.elite?" — Tinh anh":"");
        double base=ISLANDS[s.isl].power;
        double next=s.isl<7?ISLANDS[s.isl+1].power:base*1.8;
        s.power=(int)Math.round(base+(next-base)*st/10.0*(s.boss?1.35:s.elite?1.15:1));
        return s;
    }
    /* Story: [speaker, text] lines per island + choice */
    static final String[][][] STORY={
        {{"Quốc","La bàn của cha chỉ về phía đông. Băng Sóng Xanh, ra khơi thôi!"},
         {"Hồng Ly","Cảng Mỏ Neo không còn giữ được chúng ta nữa. Nhưng lão cảng trưởng sẽ không để yên đâu."},
         {"Bảo Tử","Súp đã nấu xong! Đánh xong trận này, cả băng ăn mừng!"}},
        {{"Tinh Hà","Sao trên đảo Cát Vàng lệch hẳn. Chợ đen Hoàng Kim đang giấu một mảnh hải đồ."},
         {"Quốc","Vậy thì ghé chợ đen. Kim Bảo, cậu ngửi thấy mùi vàng chưa?"},
         {"Hồng Ly","Cẩn thận, chúa cát không thích khách không mời."}},
        {{"Băng Hậu","Hải tặc Sóng Xanh, dừng lại. Biển băng không dung kẻ truy nã."},
         {"Quốc","Chúng tôi chỉ đi qua. Nhưng nếu phải đánh, băng này không lùi."},
         {"Tinh Hà","Gió bắc đang nổi... trận này sẽ lạnh đấy."}},
        {{"Mộc Lan","Lò rèn Tân Triều đúc vũ khí cho cả đại dương. Thuyền mình cần thép tốt."},
         {"Hỏa Tâm","Núi lửa này làm tôi nóng máu. Đánh nhanh còn về ăn cơm!"},
         {"Quốc","Thợ rèn Lửa Đỏ, bọn tôi tới mua thép, không tới gây sự."}},
        {{"Thanh Dược","Rừng sâu là nhà của Liên Minh San Hô. Đừng làm kinh động thú dữ."},
         {"Vũ Tiếu","Vẹt Bắp Cải nói trong rừng có kho báu. Nó nói dối ba lần rồi, nhưng lần này chắc thật!"},
         {"Quốc","Đi nhẹ, nói khẽ. Chúa rừng đang nhìn chúng ta."}},
        {{"Kim Bảo","Pha lê! Cả hang pha lê! Tôi nói rồi mà, mùi vàng không sai bao giờ!"},
         {"Tinh Hà","Ánh sáng này... hải đồ của cha cậu vẽ đúng từng hang động, Quốc."},
         {"Quốc","Thủ vệ pha lê đang thức giấc. Chuẩn bị chiến đấu!"}},
        {{"Cốt Tướng","Kẻ sống không nên đặt chân lên Đảo Sương Ma..."},
         {"Hồng Ly","Sương mù dày quá. Mọi người bám sát nhau!"},
         {"Quốc","Cốt Tướng, kho báu Vua Biển Cả không thuộc về người chết."}},
        {{"Quốc","Đảo Hoàng Kim... cuối cùng cũng tới. Cha ơi, con đến rồi."},
         {"Hồng Ly","Cả băng ở đây, thuyền trưởng. Trận cuối cùng thôi."},
         {"Vua Biển Cả","Muốn kho báu của ta? Chứng minh băng của ngươi xứng đáng đi, nhóc!"}}};
    static final String[][] CHOICES={ /* question, A, B */
        {"Lão cảng trưởng chặn bến tàu, đòi phí ra khơi gấp mười.","Trả phí, giữ hòa khí","Xông thẳng ra khơi"},
        {"Thương nhân chợ đen ra giá mảnh hải đồ: 5.000 vàng.","Mua đứt mảnh hải đồ","Thách đấu thắng lấy mảnh"},
        {"Băng Hậu đề nghị hộ tống qua biển băng nếu nộp vũ khí.","Từ chối, tự đi qua","Thương lượng bằng rượu ngon"},
        {"Thợ rèn Lửa Đỏ cần người thử thanh kiếm mới đúc.","Hồng Ly thử kiếm","Trả vàng mua thép"},
        {"Thú dữ bị thương chắn lối đi trong rừng.","Thanh Dược chữa trị cho nó","Đi vòng đường khác"},
        {"Hang pha lê có hai lối: sáng và tối.","Đi lối sáng","Đi lối tối"},
        {"Tiếng chuông ma vang lên trong sương, thủy thủ hoảng loạn.","Quốc trấn an cả băng","Bắn pháo sáng xua sương"},
        {"Trước cổng kho báu, Vua Biển Cả hỏi: kho báu thật sự là gì?","Là đồng đội bên cạnh","Là vàng bạc châu báu"}};
}
