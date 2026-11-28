package net.swordie.ms.loaders;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The client's markup in an item description, turned into plain text the launcher can show. */
public class ItemDescTextTest {
    @Test
    public void colourCodeAndSpanMarksAreDropped() {
        assertEquals("When you dream, an unusual rabbit visits you. Double-click to toggle the effect, or set up a hotkey for it in your Key Config.",
                ItemDescText.plain("When you dream, an unusual rabbit visits you. #cDouble-click# to toggle the effect, or set up a hotkey for it in your Key Config."));
    }

    @Test
    public void spanWithoutColourLosesItsMarks() {
        assertEquals("A black wig modeled after Jerome Hair (M).", ItemDescText.plain("A black wig modeled after #Jerome Hair (M)#."));
    }

    @Test
    public void colourLetterJoinedToTextIsStillACode() {
        assertEquals("Contains one of six any weapon", ItemDescText.plain("Contains one of six #cany weapon#"));
    }

    @Test
    public void resetAndBoldLettersAreCodes() {
        assertEquals("Double-click this item to get EXP Present Box x1, which grants 150% EXP.",
                ItemDescText.plain("Double-click this item to get #bEXP Present Box x1#k, which grants 150% EXP."));
    }

    @Test
    public void wordStartingWithBIsNotAColourCode() {
        assertEquals("Most buffs you had before being resurrected will carry over",
                ItemDescText.plain("Most #buffs# you had before being resurrected will#c carry over#"));
    }

    @Test
    public void windowsMacAndUnixBreaksBecomeOneBreak() {
        assertEquals("Double-click to get a\nFancy Amplifier from the Monster Collection.",
                ItemDescText.plain("#cDouble-click# to get a\r\n#Fancy Amplifier# from the Monster Collection."));
        assertEquals("a \nCollector who hangs out", ItemDescText.plain("a \r#Collector# who hangs out"));
    }

    @Test
    public void writtenOutBackslashNIsABreak() {
        assertEquals("Recovers 100 HP.\nStays", ItemDescText.plain("#cRecovers 100 HP.#\nStays"));
    }

    @Test
    public void clientFilledValueBlockIsLeftOut() {
        assertEquals("Gives a buff.\n\nEffect does not stack.",
                ItemDescText.plain("Gives a buff.\r\n\r\n#tsvBegin#cCurrently applied bonus: #expBuffRate# x#tsvEnd\r\n#cEffect does not stack.#"));
    }

    @Test
    public void digitAfterAMarkKeepsTheDigit() {
        assertEquals("A red 1 to decorate the tree.", ItemDescText.plain("A red #1 to decorate the tree."));
    }

    @Test
    public void trailingNMarkIsDropped() {
        assertEquals("A tattered letter. Double click to read.", ItemDescText.plain("A tattered letter. #cDouble click to read.#n"));
    }

    @Test
    public void nullAndEmptyGiveEmpty() {
        assertEquals("", ItemDescText.plain(null));
        assertEquals("", ItemDescText.plain(""));
    }

    @Test
    public void resultIsTrimmed() {
        assertEquals("Disappears when used", ItemDescText.plain("  #cDisappears# when used \r\n"));
    }
}
