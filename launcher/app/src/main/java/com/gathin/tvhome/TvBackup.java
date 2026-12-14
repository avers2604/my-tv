package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.Collections;
import java.io.File;
import java.io.FileOutputStream;
import android.util.AtomicFile;

/** Portable screen preferences. HDMI input IDs, power behavior and remote keys belong to a specific TV. */
final class TvBackup {
    private static final String[] NUMBERS = {"columns", Config.ROWS_BELOW_DOCK_KEY, Config.DOCK_OPACITY_KEY};
    private static final int[] MINIMUM = {4, 0, 30};
    private static final int[] MAXIMUM = {7, 3, 100};
    private static final String[] FLAGS = {"animations", "advanced_effects", Watching.SHOW_SHARED, Watching.SHOW_PREVIEWS, HomeDesign.TRICOLOR_SHORTCUT};
    private static final String[] LABELS = {Config.CLOCK_FORMAT_KEY, TvProfile.KEY, HomeWeather.CITY, HomeDesign.KEY};

    private TvBackup() {}

    private static Set<String> portableKeys(){
        Set<String> keys=new LinkedHashSet<>();
        for(String[] group:new String[][]{NUMBERS,FLAGS,LABELS,
            {LiveSceneOptions.AUTO,LiveSceneOptions.WEATHER,LiveSceneOptions.DAYLIGHT,LiveSceneOptions.SEASON,
             LiveSceneOptions.WIND,LiveSceneOptions.SCENE,ScenePlayback.DAY,ScenePlayback.NIGHT,
             ScenePlayback.DAY_START,ScenePlayback.NIGHT_START,HomeLiveWallpaper.KEY,ScenePlayback.MODE,
             ScenePlayback.INTERVAL,ScenePlayback.FAVORITES}})Collections.addAll(keys,group);
        return keys;
    }

    private static JSONObject snapshot(SharedPreferences preferences)throws Exception{
        JSONObject data = new JSONObject().put("format", 1);
        Map<String, ?> current = preferences.getAll();
        for (String[] keys : new String[][]{NUMBERS, FLAGS, LABELS}) {
            for (String key : keys) {
                if (current.containsKey(key)) data.put(key, current.get(key));
            }
        }
        AmbientBackup.encode(data,current);
        return data;
    }

    static synchronized void exportSettings(Context context, Uri document, SharedPreferences preferences) throws Exception {
        JSONObject data=snapshot(preferences);
        try (OutputStream output = context.getContentResolver().openOutputStream(document, "wt")) {
            if (output == null) throw new IOException("Unable to open backup");
            output.write(data.toString(2).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static JSONObject read(InputStream input)throws Exception{
        try (InputStream source=input;ByteArrayOutputStream output=new ByteArrayOutputStream()) {
            if (source == null) throw new IOException("Unable to open backup");
            byte[] buffer = new byte[1024];
            int count;
            while ((count = source.read(buffer)) != -1) {
                if (count==0||count>16_384-output.size()) throw new IOException("Invalid backup size");
                output.write(buffer, 0, count);
            }
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    private static AtomicFile rollbackFile(Context context){
        return new AtomicFile(new File(context.getFilesDir(),"portable-settings-before-import.v1"));
    }

    static synchronized void importSettings(Context context, Uri document, SharedPreferences preferences) throws Exception {
        JSONObject data=read(context.getContentResolver().openInputStream(document));
        SharedPreferences.Editor change=prepare(data,preferences,Collections.emptySet());
        JSONObject previous=snapshot(preferences);
        Set<String> allowed=portableKeys();
        for(String key:allowed)if(preferences.contains(key)&&!previous.has(key))
            throw new IOException("Unable to preserve existing portable setting");
        PortableRollback.markAbsent(previous,allowed);
        // Refuse to modify settings if the existing portable snapshot cannot be validated or saved.
        prepare(previous,preferences,PortableRollback.absent(previous,allowed));
        byte[] bytes=previous.toString().getBytes(StandardCharsets.UTF_8);
        byte[] packet=RollbackEnvelope.seal(bytes);
        AtomicFile file=rollbackFile(context);
        FileOutputStream stream=file.startWrite();
        try{
            stream.write(packet);
            file.finishWrite(stream);
        }catch(Exception failure){
            file.failWrite(stream);
            throw failure;
        }
        if(!Arrays.equals(bytes,RollbackEnvelope.open(file.openRead())))throw new IOException("Unable to verify saved snapshot");
        if(!change.commit())throw new IOException("Unable to save settings");
    }

    static synchronized void restorePrevious(Context context,SharedPreferences preferences)throws Exception{
        JSONObject data=new JSONObject(new String(RollbackEnvelope.open(rollbackFile(context).openRead()),StandardCharsets.UTF_8));
        Set<String> absent=PortableRollback.absent(data,portableKeys());
        if(!prepare(data,preferences,absent).commit())throw new IOException("Unable to restore settings");
    }

    private static SharedPreferences.Editor prepare(JSONObject data,SharedPreferences preferences,Set<String> absent)throws Exception{
        if (!Integer.valueOf(1).equals(data.opt("format"))) throw new IOException("Unknown backup format");
        Map<String,Object> ambient=AmbientBackup.decode(data);
        // Validate merged schedule too, since an older/partial backup may omit one endpoint.
        int day=ambient.containsKey(ScenePlayback.DAY_START)?(Integer)ambient.get(ScenePlayback.DAY_START):
            absent.contains(ScenePlayback.DAY_START)?ScenePlayback.DEFAULT_DAY:preferences.getInt(ScenePlayback.DAY_START,ScenePlayback.DEFAULT_DAY);
        int night=ambient.containsKey(ScenePlayback.NIGHT_START)?(Integer)ambient.get(ScenePlayback.NIGHT_START):
            absent.contains(ScenePlayback.NIGHT_START)?ScenePlayback.DEFAULT_NIGHT:preferences.getInt(ScenePlayback.NIGHT_START,ScenePlayback.DEFAULT_NIGHT);
        if((ambient.containsKey(ScenePlayback.DAY_START)||ambient.containsKey(ScenePlayback.NIGHT_START)
                ||absent.contains(ScenePlayback.DAY_START)||absent.contains(ScenePlayback.NIGHT_START))&&day==night)
            throw new IOException("Invalid ambient schedule");
        SharedPreferences.Editor change = preferences.edit();
        for (int i = 0; i < NUMBERS.length; i++) {
            if (!data.has(NUMBERS[i])) continue;
            Object raw=data.get(NUMBERS[i]);
            if(!(raw instanceof Integer))throw new IOException("Invalid numeric preference");
            int value=(Integer)raw;
            if (value < MINIMUM[i] || value > MAXIMUM[i]) throw new IOException("Unsupported preference");
            change.putInt(NUMBERS[i], value);
        }
        for (String key : FLAGS) {
            if(data.has(key)){
                Object raw=data.get(key);
                if(!(raw instanceof Boolean))throw new IOException("Invalid boolean preference");
                change.putBoolean(key,(Boolean)raw);
            }
        }
        for (String key : LABELS) {
            if (!data.has(key)) continue;
            Object raw=data.get(key);
            if(!(raw instanceof String))throw new IOException("Invalid label preference");
            String value=(String)raw;
            if (value.length() > 100) throw new IOException("Unsupported label");
            if (Config.CLOCK_FORMAT_KEY.equals(key) && !Arrays.asList("system", "12", "24").contains(value))
                throw new IOException("Unsupported clock format");
            if (TvProfile.KEY.equals(key) && !Arrays.asList(TvProfile.IDS).contains(value))
                throw new IOException("Unsupported profile");
            if (HomeDesign.KEY.equals(key) && !HomeDesign.valid(value))
                throw new IOException("Unsupported home design");
            change.putString(key, value);
        }
        for(Map.Entry<String,Object> entry:ambient.entrySet()){
            Object value=entry.getValue();String key=entry.getKey();
            if(value instanceof Boolean)change.putBoolean(key,(Boolean)value);
            else if(value instanceof Integer)change.putInt(key,(Integer)value);
            else if(value instanceof String)change.putString(key,(String)value);
            else if(value instanceof java.util.Set){
                java.util.Set<String> ids=new java.util.HashSet<>();
                for(Object id:(java.util.Set<?>)value)ids.add((String)id);
                change.putStringSet(key,ids);
            }
        }
        for(String key:absent)change.remove(key);
        return change;
    }
}
