package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Lara's vein skills. v272 sends no Dragon Vein Reading, so the server holds no vein objects: the client allows a
 * Manifestation only on a vein and sends it as the target position. Console 2026-12-01 11:47: Sunlight-Filled Ground
 * cast at (915, 192) spent its cooldown and made no area.
 */
public class LaraVeinSkillsTest {

    private static final int FIELD_ID = 410004000;
    private static final int LARA_3 = 16211;
    private static final Position VEIN = new Position(915, 192);
    private static final Position FAR_AWAY = new Position(-2000, 192);
    private static final int WAKEUP_BULLETS = 7;
    /** Etc.wz SecondAtom.img atom 22: Wakeup Call's river forces */
    private static final int RIVER_WAKEUP_ATOM = 22;

    @Rule
    public StandInDatabase database = new StandInDatabase();

    private final Map<Integer, SkillInfo> previous = new HashMap<>();
    private Char chr;
    private Field field;

    @Before
    public void setUp() {
        SkillInfo sunlight = new SkillInfo();
        sunlight.setSkillId(Lara.MANIFESTATION_SUNLIGHT_FILLED_GROUND_ACTIVE_1);
        sunlight.setRects(List.of(new Rect(-200, -100, 200, 0)));
        previous.put(sunlight.getSkillId(), SkillData.getSkillInfos().put(sunlight.getSkillId(), sunlight));
        SkillInfo wakeup = new SkillInfo();
        wakeup.setSkillId(Lara.WAKEUP_CALL);
        wakeup.setRects(List.of(new Rect(-160, -340, 160, 0), new Rect(-400, -300, 400, 300)));
        wakeup.addSkillStatInfo(SkillStat.bulletCount, String.valueOf(WAKEUP_BULLETS));
        wakeup.setSecondAtomInfos(List.of(new SecondAtomInfo()));
        previous.put(wakeup.getSkillId(), SkillData.getSkillInfos().put(wakeup.getSkillId(), wakeup));

        field = new Field(FIELD_ID) {
            @Override
            public FieldInfo getInfo() {
                return new FieldInfo(FIELD_ID);
            }

            @Override
            public void execUserEnterScript(Char chr) {
            }
        };
        chr = WorldTestUtil.player(WorldType.Normal);
        chr.setId(0x140);
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        chr.getAccount().setUnion(new Union());
        AvatarLook look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        chr.getAvatarData().getCharacterStat().setJob(LARA_3);
        chr.getAvatarData().getCharacterStat().setLevel(91);
        chr.setJobHandler(JobManager.getJobById(LARA_3, chr));
        chr.setPosition(new Position(900, 192));
        chr.setField(field);
        field.addChar(chr);
        Skill wakeupCall = new Skill();
        wakeupCall.setSkillId(Lara.WAKEUP_CALL);
        wakeupCall.setMaxLevel(20);
        wakeupCall.setCurrentLevel(20);
        chr.addSkill(wakeupCall, true);
    }

    @After
    public void tearDown() {
        previous.forEach((id, info) -> {
            if (info == null) {
                SkillData.getSkillInfos().remove(id);
            } else {
                SkillData.getSkillInfos().put(id, info);
            }
        });
    }

    private void cast(int skillId) {
        castAt(skillId, VEIN);
    }

    private void castAt(int skillId, Position target) {
        SkillUseInfo sui = new SkillUseInfo();
        sui.targetPosition = target;
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), skillId, 1, new InPacket(new byte[0]), sui);
    }

    private List<Integer> wakeupAtomIndexes() {
        return chr.getSecondAtoms().values().stream().filter(sa -> sa.getSource() == Lara.WAKEUP_CALL)
                .map(SecondAtom::getDataIndex).toList();
    }

    /**
     * v272 has no vein objects: Wakeup Call's veins are Lara's Eruptions on the field. Six casts next to a Sunrise
     * Well, a Heaving River and a Whirlwind carried no vein type, only the cast position.
     */
    @Test
    public void wakeupCallAwakensTheEruptionNextToItWithItsAttribute() {
        GameDataAssume.skills();
        cast(Lara.ERUPTION_HEAVING_RIVER_ACTIVE_1);

        cast(Lara.WAKEUP_CALL);

        List<Integer> atoms = wakeupAtomIndexes();
        assertEquals(WAKEUP_BULLETS, atoms.size());
        assertTrue(atoms.toString(), atoms.stream().allMatch(i -> i == RIVER_WAKEUP_ATOM));
    }

    /** Wakeup Calls cast 400-550 px from the Whirlwind were expected to wake it. */
    @Test
    public void wakeupCallAwakensAnEruptionFurtherAway() {
        GameDataAssume.skills();
        cast(Lara.ERUPTION_HEAVING_RIVER_ACTIVE_1);

        castAt(Lara.WAKEUP_CALL, FAR_AWAY);

        assertEquals(WAKEUP_BULLETS, wakeupAtomIndexes().size());
    }

    @Test
    public void wakeupCallWithoutAnEruptionAwakensNothing() {
        GameDataAssume.wz();
        cast(Lara.WAKEUP_CALL);

        assertEquals(List.of(), wakeupAtomIndexes());
    }

    @Test
    public void sunlightFilledGroundMakesItsAreaAtTheTargetVein() {
        GameDataAssume.skills();
        cast(Lara.MANIFESTATION_SUNLIGHT_FILLED_GROUND_ACTIVE_1);

        AffectedArea area = field.getAffectedAreas().stream()
                .filter(aa -> aa.getSkillID() == Lara.MANIFESTATION_SUNLIGHT_FILLED_GROUND_ACTIVE_1)
                .findFirst().orElse(null);
        assertNotNull("no Sunlight-Filled Ground area", area);
        assertEquals(VEIN, area.getPosition());
    }

    /**
     * The v272 client's summon update (0x1445CFDB0) runs the eruption surges, firing 162101004 / 162101007 on their
     * timer, only for assist type 18; with 17 the spirits never attacked, with 1 Whirlwind did its 1-damage basic attack.
     */
    @Test
    public void eruptionSpiritsUseTheClientsSurgeAssistType() {
        GameDataAssume.skills();
        cast(Lara.ERUPTION_HEAVING_RIVER_ACTIVE_1);
        cast(Lara.ERUPTION_WHIRLWIND_ACTIVE_1);

        for (int skillId : new int[]{Lara.ERUPTION_HEAVING_RIVER_ACTIVE_1, Lara.ERUPTION_WHIRLWIND_ACTIVE_1}) {
            Summon spirit = field.getSummons().stream().filter(s -> s.getSkillID() == skillId).findFirst().orElse(null);
            assertNotNull("no summon for " + skillId, spirit);
            assertEquals(AssistType.ExplosionAttack, spirit.getAssistType());
        }
    }
}
