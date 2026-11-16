package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.atom.forceatom.StopForceAtom;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.nova.Kaiser;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.StopForceAtomInfo;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.WillOfSword;
import static org.mockito.Mockito.mock;

/** Kaiser's Tempest Blades buff packets as GMS sends them. */
public class KaiserTempestBladesGoldenTest {

    private static final int SKILL_LEVEL = 30;
    private static final int SWORD_SET = 2;
    private static final int SWORDS = 5;
    private static final int WEAPON = 1402177;

    @Test
    public void switchingOnSendsWillOfSwordAlone() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(WillOfSword, new Option(1, Kaiser.TEMPEST_BLADES_FIVE, 0), true);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000004000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000100079EA4030000000000000000"
                + "00000000000000000000000000000000"
                + "00010101000000000002FFFFFFFF";
        PacketBytes.assertStatSet(expected, WvsContext.temporaryStatSet(tsm));
    }

    @Test
    public void swordsComeOutWithTheSkillLevelAndWillOfSword() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        StopForceAtom swords = new StopForceAtom();
        swords.setIdx(SWORD_SET);
        swords.setCount(SWORDS);
        swords.setWeaponId(WEAPON);
        swords.setAngleInfo(new ArrayList<>(Collections.nCopies(SWORDS, 0)));
        tsm.setStopForceAtom(swords);
        tsm.putCharacterStatValue(StopForceAtomInfo, new Option(SKILL_LEVEL, Kaiser.TEMPEST_BLADES_FIVE, 0), true);
        tsm.putCharacterStatValue(WillOfSword, new Option(1, Kaiser.TEMPEST_BLADES_FIVE, 0), true);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000100000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000004000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00001E00079EA403000000000100079E"
                + "A4030000000000000000000000000002"
                + "00000005000000416515000500000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "0101000000000002FFFFFFFF";
        PacketBytes.assertStatSet(expected, WvsContext.temporaryStatSet(tsm));
    }
}
