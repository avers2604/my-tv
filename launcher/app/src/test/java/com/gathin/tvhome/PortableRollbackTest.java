package com.gathin.tvhome;

import org.junit.Test;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class PortableRollbackTest {
    private static final Set<String> KEYS=new LinkedHashSet<>(Arrays.asList("columns","scene"));
    @Test public void capturesAbsentKeysAndRejectsOtherKeys() throws Exception{
        JSONObject data=new JSONObject().put("columns",5);
        PortableRollback.markAbsent(data,KEYS);
        assertEquals(new LinkedHashSet<>(Arrays.asList("scene")),PortableRollback.absent(data,KEYS));
        for(JSONArray invalid:new JSONArray[]{new JSONArray().put("camera_password"),
                new JSONArray().put("scene").put("scene"),new JSONArray().put("columns"),
                new JSONArray().put(7),new JSONArray()}){
            data.put(PortableRollback.KEY,invalid);
            try{PortableRollback.absent(data,KEYS);fail("invalid rollback accepted");}
            catch(IllegalArgumentException expected){}
        }
    }
}
