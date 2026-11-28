package net.swordie.ms.loaders;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class FieldDataAskedByTest {

    @Test
    public void outsideAScriptTheCallerIsTheFirstFrameOutsideTheLoaders() {
        String asked = FieldData.askedBy();

        assertTrue(asked, asked.startsWith(FieldDataAskedByTest.class.getName()
                + ".outsideAScriptTheCallerIsTheFirstFrameOutsideTheLoaders("));
        assertTrue(asked, !asked.contains("FieldData.askedBy"));
        assertTrue(asked, asked.split(" < ").length <= 3);
    }
}
