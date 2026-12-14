package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class PhotoFaultPolicyTest {
    @Test public void optionalFailureDoesNotDisableBase(){
        PhotoFaultPolicy p=new PhotoFaultPolicy();
        assertTrue(p.baseAllowed()&&p.natureAllowed());
        assertTrue(p.failNature());assertFalse(p.failNature());
        assertTrue(p.baseAllowed());assertFalse(p.natureAllowed());
        assertTrue(p.failBase());assertFalse(p.failBase());
        assertFalse(p.baseAllowed()||p.natureAllowed());
        assertTrue(new PhotoFaultPolicy().natureAllowed());
    }
}
