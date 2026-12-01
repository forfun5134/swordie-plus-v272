package net.swordie.ms.world.field.fieldeffect;

import net.swordie.ms.util.Util;

/**
 * Created on 3/26/2018.
 */
// v265.3 values (client switch at 0x142e9d380); the UnkN entries are unused v232 leftovers
public enum FieldEffectType {
    Summon(0),
    Tremble(1),
    Object(2),
    ObjectDisable(3),
    Screen(4),
    PlaySound(7),
    MobHPTag(9),
    ChangeBGM(10),
    BGMVolumeOnly(11),
    BGMVolume(12),
    Unk10(5),
    Unk11(6),
    StopSound(8), // GMS 272.3 (Resistance intro capture 2026-11-27): S sound, 4 (-1, or a fade time: 400, 1000)
    Unk13(13),
    Unk14(14),
    RewardRoulette(18),
    TopScreen(19),
    ScreenDelayed(20),
    TopScreenDelayed(21),
    ScreenAutoLetterBox(23),
    FloatingUI(24),
    Blind(25),
    GreyScale(33),
    OnOffLayer(34),
    Overlap(35),
    OverlapDetail(36),
    RemoveOverlapDetail(37),
    ColorChange(38),
    StageClear(40),
    TopScreenWithOrigin(41),
    SpineScreen(42),
    OffSpineScreen(43),
    Unk33(39),
    BossEnterSkeleton(44), // v271: a boss's entrance skeleton animation (Mob/BossPattern/BossEnterAni.img/...skel)
    // v271 (types after 64 renumbered there); new ones go last, FieldEffect.of indexes by ordinal
    BossEnterAnimation(47), // v271: a boss's entrance animation (First Adversary)
    IllustrationShow(81), // v271 client 0x1406ddeb0
    IllustrationRemove(82), // v271 client 0x1406de0e0
    IllustrationScale(83), // v271 client 0x1434c9b20
    SpineScene(84), // v271 client 0x1434c9cb0, reader 0x1406de270: a full-screen spine scene under a key
    ScreenOverlay(88), // v271: the client's built-in screen overlay
    SpineSceneEnd(85), // v271: ends a spine scene shown under a key
    MemoryOpen(61), // v271: opens a memory flash under a key (Kanna's Space-Time Barrier)
    MemoryMask(65), // v271: reveals the key's illustration through a transition mask
    MemoryClose(66), // v271: closes the memory flash of the key
    KeyedLayer(78), // v271 client 0x1434c5cf0: an effect image shown under a key (the Guild Castle particles)
    WarpDrive(27), // 272: the screen warp around World Inside the Hat's moves, out (phase 0) then in (phase 1)
    ImageFade(28), // 272: a full-screen image fading out (phase 0) or in (phase 1), e.g. teraBlink/FadeOut
    ;

    private byte val;

    FieldEffectType(int val) {
        this.val = (byte) val;
    }

    public byte getVal() {
        return val;
    }

    public static FieldEffectType getByVal(int val) {
        return Util.findWithPred(values(), v -> v.getVal() == val);
    }
}
