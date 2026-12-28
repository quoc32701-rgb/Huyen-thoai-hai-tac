package com.grace.huyenthoaihactac;

import android.media.*;
import java.util.*;

/** Procedural native audio (AudioTrack): SFX + simple sea-shanty arpeggio loop. */
final class Sfx {
    static boolean musicOn=true,sfxOn=true;
    private static final Map<String,short[]> cache=new HashMap<>();
    private static Thread musicThread; private static volatile boolean musicRun=false;

    static short[] tone(double f0,double f1,double dur,String type,double vol){
        int sr=22050,n=(int)(sr*dur); short[] out=new short[n];
        double phase=0;
        for(int i=0;i<n;i++){ double k=(double)i/n;
            double f=f0+(f1-f0)*k; phase+=2*Math.PI*f/sr;
            double v;
            if(type.equals("square"))v=Math.signum(Math.sin(phase))*.55;
            else if(type.equals("saw"))v=((phase/Math.PI)%2)-1;
            else if(type.equals("noise"))v=Math.random()*2-1;
            else v=Math.sin(phase);
            double env=Math.min(1,k*18)*Math.pow(1-k,1.4);
            out[i]=(short)(v*env*vol*32767);
        }
        return out;
    }
    static short[] mix(short[]... parts){
        int n=0; for(short[] p:parts)n=Math.max(n,p.length);
        short[] out=new short[n];
        for(short[] p:parts)for(int i=0;i<p.length;i++)
            out[i]=(short)Math.max(-32767,Math.min(32767,out[i]+p[i]));
        return out;
    }
    static short[] seq(short[]... parts){
        int n=0; for(short[] p:parts)n+=p.length;
        short[] out=new short[n]; int at=0;
        for(short[] p:parts){System.arraycopy(p,0,out,at,p.length);at+=p.length;}
        return out;
    }
    static short[] build(String name){
        switch(name){
            case "click": return tone(660,880,.07,"sine",.25);
            case "slash": return mix(tone(1400,300,.16,"saw",.16),tone(0,0,.14,"noise",.2));
            case "shot": return mix(tone(180,60,.22,"square",.4),tone(0,0,.18,"noise",.35));
            case "cast": return seq(tone(520,780,.12,"sine",.3),tone(780,1170,.16,"sine",.3));
            case "hit": return mix(tone(160,70,.16,"square",.42),tone(0,0,.1,"noise",.25));
            case "heal": return seq(tone(660,660,.1,"sine",.28),tone(880,880,.12,"sine",.28),tone(1320,1320,.18,"sine",.25));
            case "ult": return mix(tone(220,880,.5,"saw",.22),tone(440,1760,.5,"sine",.3),tone(0,0,.4,"noise",.12));
            case "die": return tone(320,60,.45,"saw",.3);
            case "win": return seq(tone(523,523,.14,"square",.22),tone(659,659,.14,"square",.22),
                                   tone(784,784,.14,"square",.22),tone(1046,1046,.34,"square",.25));
            case "lose": return seq(tone(392,392,.2,"square",.2),tone(330,330,.2,"square",.2),tone(262,196,.45,"square",.2));
            case "gacha": return seq(tone(880,880,.09,"sine",.3),tone(1174,1174,.09,"sine",.3),
                                     tone(1568,1568,.2,"sine",.32));
            case "coin": return seq(tone(1568,1568,.07,"square",.18),tone(2093,2093,.16,"square",.18));
            default: return tone(440,440,.1,"sine",.2);
        }
    }
    static void play(String name){
        if(!sfxOn)return;
        try{
            short[] data=cache.get(name);
            if(data==null){data=build(name);cache.put(name,data);}
            AudioTrack at=new AudioTrack(AudioManager.STREAM_MUSIC,22050,
                AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
                data.length*2,AudioTrack.MODE_STATIC);
            at.write(data,0,data.length);
            at.setNotificationMarkerPosition(data.length);
            at.setPlaybackPositionUpdateListener(new AudioTrack.OnPlaybackPositionUpdateListener(){
                public void onMarkerReached(AudioTrack t){t.release();}
                public void onPeriodicNotification(AudioTrack t){}
            });
            at.play();
        }catch(Exception ignored){}
    }
    static void startMusic(){
        if(musicRun||!musicOn)return;
        musicRun=true;
        musicThread=new Thread(()->{
            double[] notes={392,440,494,587,494,440,392,330,392,440,494,659,587,494,440,392};
            while(musicRun&&musicOn){
                for(double f:notes){
                    if(!musicRun||!musicOn)break;
                    try{
                        short[] data=mix(tone(f,f,.42,"sine",.16),tone(f/2,f/2,.42,"sine",.12));
                        AudioTrack at=new AudioTrack(AudioManager.STREAM_MUSIC,22050,
                            AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
                            data.length*2,AudioTrack.MODE_STATIC);
                        at.write(data,0,data.length);at.play();
                        Thread.sleep(430);
                        at.release();
                    }catch(Exception e){break;}
                }
            }
            musicRun=false;
        });
        musicThread.setDaemon(true);
        musicThread.start();
    }
    static void stopMusic(){ musicRun=false; }
}
