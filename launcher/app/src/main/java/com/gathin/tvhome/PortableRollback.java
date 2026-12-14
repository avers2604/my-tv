package com.gathin.tvhome;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.util.LinkedHashSet;
import java.util.Set;

/** Private pre-import snapshot metadata. Never allow removal of a non-portable setting. */
final class PortableRollback {
    static final String KEY="_absent";
    private PortableRollback(){}
    static void markAbsent(JSONObject data,Set<String> allowed)throws JSONException{
        JSONArray absent=new JSONArray();
        for(String key:allowed)if(!data.has(key))absent.put(key);
        data.put(KEY,absent);
    }
    static Set<String> absent(JSONObject data,Set<String> allowed)throws JSONException{
        JSONArray list=data.getJSONArray(KEY);
        Set<String> result=new LinkedHashSet<>();
        if(list.length()>allowed.size())throw new IllegalArgumentException("Invalid snapshot");
        for(int i=0;i<list.length();i++){
            Object value=list.get(i);
            if(!(value instanceof String)||!allowed.contains(value)||data.has((String)value)
                    ||!result.add((String)value))throw new IllegalArgumentException("Invalid snapshot");
        }
        for(String key:allowed)if(!data.has(key)&&!result.contains(key))
            throw new IllegalArgumentException("Incomplete snapshot");
        return result;
    }
}
