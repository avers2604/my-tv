package com.gathin.tvhome;

import java.util.ArrayList;
import java.util.Random;
import java.util.Set;

/** Pure scheduling policy; only active, visible uptime contributes to interval rotation. */
final class ScenePlayback {
    static final String MODE="live_scene_playback", FIXED="fixed", ROTATE="rotate", SCHEDULE="schedule",
        FAVORITES="live_scene_favorites", INTERVAL="live_scene_interval", DAY="live_scene_day",
        NIGHT="live_scene_night", DAY_START="live_scene_day_start", NIGHT_START="live_scene_night_start";
    static final int DEFAULT_DAY=420,DEFAULT_NIGHT=1140;
    private ScenePlayback(){}
    static int interval(int minutes){return minutes==5||minutes==15||minutes==30||minutes==60?minutes:15;}
    static int minute(int value,int fallback){return value>=0&&value<1440?value:fallback;}
    static boolean day(int now,int start,int end){
        if(start==end)return false;
        return start<end?now>=start&&now<end:now>=start||now<end;
    }
    static LiveSceneOptions.Scene[] favorites(Set<String> ids){
        ArrayList<LiveSceneOptions.Scene> result=new ArrayList<>();
        for(LiveSceneOptions.Scene s:LiveSceneOptions.Scene.values())if(ids==null||ids.contains(s.id))result.add(s);
        return result.toArray(new LiveSceneOptions.Scene[0]);
    }
    static final class Session {
        private final Random random;
        private long anchor=-1,elapsed;
        private LiveSceneOptions.Scene current;
        Session(Random random){this.random=random;}
        private void accrue(long now){
            if(anchor>=0){elapsed+=Math.max(0,now-anchor);anchor=now;}
        }
        void visibility(boolean visible,long now){
            accrue(now);anchor=visible?now:-1;
        }
        void reset(long now){elapsed=0;current=null;if(anchor>=0)anchor=now;}
        LiveSceneOptions.Scene pick(LiveSceneOptions.Scene[] pool,LiveSceneOptions.Scene fallback,int minutes,long now){
            accrue(now);
            if(pool.length==0){current=fallback;elapsed=0;return fallback;}
            boolean found=false,hasFallback=false;
            for(LiveSceneOptions.Scene s:pool){if(s==current)found=true;if(s==fallback)hasFallback=true;}
            if(!found){current=hasFallback?fallback:pool[0];elapsed=0;}
            if(elapsed>=interval(minutes)*60_000L){
                if(pool.length>1){
                    int index=random.nextInt(pool.length-1);
                    for(LiveSceneOptions.Scene s:pool){if(s==current)continue;if(index--==0){current=s;break;}}
                }
                elapsed=0;
            }
            return current;
        }
    }
}
