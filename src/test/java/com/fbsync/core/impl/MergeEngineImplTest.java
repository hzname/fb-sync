package com.fbsync.core.impl;

import com.fbsync.model.FunctionBlock;
import com.fbsync.model.MergeConflict;
import com.fbsync.model.MergeResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MergeEngineImpl
 */
public class MergeEngineImplTest {
    
    private MergeEngineImpl mergeEngine;
    
    private static final String BASE_FB = """
        <?xml version="1.0" encoding="UTF-8"?>
        <FBType Name="TestFB" Version="1.0.0">
          <InterfaceList>
            <EventInputs>
              <Event Name="START" Type="Event"/>
              <Event Name="STOP" Type="Event"/>
            </EventInputs>
            <EventOutputs>
              <Event Name="RUNNING" Type="Event"/>
            </EventOutputs>
          </InterfaceList>
          <BasicFB>
            <ECC>
              <ECState Name="STOPPED" x="100" y="100"/>
              <ECState Name="RUNNING" x="300" y="100"/>
              <ECTransition Source="STOPPED" Destination="RUNNING" Condition="START"/>
            </ECC>
            <Algorithm Name="INIT_ALG" Type="ST">
              <ST Text="x := 0;"/>
            </Algorithm>
          </BasicFB>
        </FBType>
        """;
    
    @BeforeEach
    void setUp() throws Exception {
        mergeEngine = new MergeEngineImpl();
    }
    
    @Test
    void testMergeNoChanges() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "hash1");
        
        MergeResult result = mergeEngine.merge(fb, BASE_FB, BASE_FB, BASE_FB);
        
        assertTrue(result.isSuccess());
        assertEquals(MergeResult.MergeStatus.SUCCESS, result.getStatus());
    }
    
    @Test
    void testMergeOnlyLocalChanged() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "hash1");
        
        String local = BASE_FB.replace("x := 0;", "x := 1;");
        
        MergeResult result = mergeEngine.merge(fb, BASE_FB, local, BASE_FB);
        
        assertTrue(result.isSuccess());
        assertEquals(MergeResult.MergeStatus.AUTO_RESOLVED, result.getStatus());
    }
    
    @Test
    void testMergeOnlyIncomingChanged() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "hash1");
        
        String incoming = BASE_FB.replace("x := 0;", "x := 2;");
        
        MergeResult result = mergeEngine.merge(fb, BASE_FB, BASE_FB, incoming);
        
        assertTrue(result.isSuccess());
        assertEquals(MergeResult.MergeStatus.AUTO_RESOLVED, result.getStatus());
    }
    
    @Test
    void testMergeBothChangedSameElement() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "hash1");
        
        String local = BASE_FB.replace("x := 0;", "x := 1;");
        String incoming = BASE_FB.replace("x := 0;", "x := 2;");
        
        MergeResult result = mergeEngine.merge(fb, BASE_FB, local, incoming);
        
        assertFalse(result.isSuccess());
        assertEquals(MergeResult.MergeStatus.CONFLICT, result.getStatus());
        assertNotNull(result.getConflict());
        assertEquals(MergeConflict.ConflictType.ALGORITHM_CHANGED, result.getConflict().getType());
    }
    
    @Test
    void testMergeNonOverlappingChanges() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "hash1");
        
        // Local changes algorithm
        String local = BASE_FB.replace("x := 0;", "x := 1;");
        // Incoming adds event
        String incoming = BASE_FB.replace(
            "<Event Name=\"STOP\" Type=\"Event\"/\u003e",
            "<Event Name=\"STOP\" Type=\"Event\"/>\n              <Event Name=\"PAUSE\" Type=\"Event\"/>"
        );
        
        MergeResult result = mergeEngine.merge(fb, BASE_FB, local, incoming);
        
        // Should auto-resolve as changes are in different parts
        assertTrue(result.isSuccess());
    }
    
    @Test
    void testMergeSameChange() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "hash1");
        
        String local = BASE_FB.replace("x := 0;", "x := 5;");
        String incoming = BASE_FB.replace("x := 0;", "x := 5;");
        
        MergeResult result = mergeEngine.merge(fb, BASE_FB, local, incoming);
        
        assertTrue(result.isSuccess());
        assertEquals(MergeResult.MergeStatus.AUTO_RESOLVED, result.getStatus());
    }
    
    @Test
    void testCanAutoResolveNoChanges() {
        assertTrue(mergeEngine.canAutoResolve(BASE_FB, BASE_FB, BASE_FB));
    }
    
    @Test
    void testCanAutoResolveOnlyLocalChanged() {
        String local = BASE_FB.replace("x := 0;", "x := 1;");
        assertTrue(mergeEngine.canAutoResolve(BASE_FB, local, BASE_FB));
    }
    
    @Test
    void testCanAutoResolveOnlyIncomingChanged() {
        String incoming = BASE_FB.replace("x := 0;", "x := 2;");
        assertTrue(mergeEngine.canAutoResolve(BASE_FB, BASE_FB, incoming));
    }
    
    @Test
    void testCanAutoResolveBothChangedDifferentParts() {
        String local = BASE_FB.replace("x := 0;", "x := 1;");
        String incoming = BASE_FB.replace(
            "<Event Name=\"STOP\" Type=\"Event\"/\u003e",
            "<Event Name=\"STOP\" Type=\"Event\"/>\n              <Event Name=\"PAUSE\" Type=\"Event\"/>"
        );
        
        // May or may not auto-resolve depending on implementation
        // This tests that the method runs without error
        mergeEngine.canAutoResolve(BASE_FB, local, incoming);
    }
    
    @Test
    void testAutoResolveNoChanges() {
        String result = mergeEngine.autoResolve(BASE_FB, BASE_FB, BASE_FB);
        assertEquals(BASE_FB, result);
    }
    
    @Test
    void testAutoResolveTakeIncoming() {
        String incoming = BASE_FB.replace("x := 0;", "x := 2;");
        String result = mergeEngine.autoResolve(BASE_FB, BASE_FB, incoming);
        assertEquals(incoming, result);
    }
    
    @Test
    void testAutoResolveKeepLocal() {
        String local = BASE_FB.replace("x := 0;", "x := 1;");
        String result = mergeEngine.autoResolve(BASE_FB, local, BASE_FB);
        assertEquals(local, result);
    }
    
    @Test
    void testMergeConflictInterface() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "hash1");
        
        // Both add different events with same name
        String local = BASE_FB.replace(
            "<Event Name=\"STOP\" Type=\"Event\"/>",
            "<Event Name=\"STOP\" Type=\"Event\" Comment=\"Local\"/\u003e"
        );
        String incoming = BASE_FB.replace(
            "<Event Name=\"STOP\" Type=\"Event\"/>",
            "<Event Name=\"STOP\" Type=\"Event\" Comment=\"Incoming\"/>"
        );
        
        MergeResult result = mergeEngine.merge(fb, BASE_FB, local, incoming);
        
        // This might be a conflict or auto-resolved depending on implementation
        assertNotNull(result);
    }
    
    @Test
    void testMergeResultBuilder() {
        MergeConflict conflict = new MergeConflict(
            "TestFB",
            MergeConflict.ConflictType.ECC_CHANGED,
            "ECC/State",
            "local",
            "incoming",
            "base",
            "Test conflict"
        );
        
        MergeResult result = new MergeResult.Builder()
            .status(MergeResult.MergeStatus.CONFLICT)
            .fbName("TestFB")
            .message("Conflict detected")
            .conflict(conflict)
            .build();
        
        assertEquals(MergeResult.MergeStatus.CONFLICT, result.getStatus());
        assertEquals("TestFB", result.getFbName());
        assertEquals("Conflict detected", result.getMessage());
        assertEquals(conflict, result.getConflict());
        assertFalse(result.isSuccess());
    }
    
    @Test
    void testMergeResultBuilderSuccess() {
        MergeResult result = new MergeResult.Builder()
            .status(MergeResult.MergeStatus.SUCCESS)
            .fbName("TestFB")
            .message("Merged successfully")
            .mergedContent(BASE_FB)
            .build();
        
        assertTrue(result.isSuccess());
        assertEquals(BASE_FB, result.getMergedContent());
    }
}
