package net.swordie.ms.connection.packet;

import net.swordie.ms.enums.SymbolEnhanceMode;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class SymbolResultGoldenTest {

    /** friend1112 5.txt 18:12:19.447 */
    @Test
    public void arcaneLevelUp() {
        assertBytes("FB0A" + "01000000" + "00000000" + "C0F9FFFF", WvsContext.symbolLevelUpResult(1712001, -1600));
    }

    @Test
    public void sacredLevelUp() {
        assertBytes("FC0A" + "01000000" + "00000000" + "5CF9FFFF", WvsContext.symbolLevelUpResult(1713000, -1700));
    }

    /** 2026-11-11 2016 Channel 1 20:21:24.391 */
    @Test
    public void arcaneMerge() {
        assertBytes("FB0A" + "00000000" + "00000000", WvsContext.symbolResult(1712002, SymbolEnhanceMode.Merge));
    }

    /** friend1112b lethe 6.txt 21:35:53.769 and 21:36:59.068 */
    @Test
    public void sacredMergeAndCombine() {
        assertBytes("FC0A" + "00000000" + "00000000", WvsContext.symbolResult(1713000, SymbolEnhanceMode.Merge));
        assertBytes("FC0A" + "02000000" + "00000000", WvsContext.symbolResult(1713000, SymbolEnhanceMode.AutoCombine));
    }

    @Test
    public void grandSacredMerge() {
        assertBytes("FD0A" + "00000000" + "00000000", WvsContext.symbolResult(1714000, SymbolEnhanceMode.Merge));
    }
}
