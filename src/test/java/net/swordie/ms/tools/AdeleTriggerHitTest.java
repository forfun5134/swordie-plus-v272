package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AntiMagicShell;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieAntiMagicShell;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.KeyDownEnable;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.LW_Creation;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.LW_Dike;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.LW_Ether;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.NotDamaged;

/** Adele's Trigger skill procs and Magic Dispatch shards as GMS 271.5 sends them (Adele Skills.txt). */
public class AdeleTriggerHitTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 200;
    private static final int CHAR_ID = 1089093;
    private static final int MOB_TEMPLATE = 100100;
    private static final int RIGHT = 2;
    private static final int LEFT = 3;
    private static final int EARLIER_ATOMS = 5;
    /** 13:00:27.802: facing right (last move action 2), the character at (-416, -118). */
    private static final String SHARDS_FACING_RIGHT = "459E10000500000080969800000000000000000000000000459E100000000000000000005802000000000000A9170009"
            + "0000000000000000600900000000000001000000000000000000000060FEFFFF12FFFFFF000000000000000000FFFFFF"
            + "FF0000000000000000000000000000FFFFFFFF81969800000000000000000001000000459E1000000000007800000058"
            + "020000F1FFFFFFA91700090000000000000000600900000000000001000000000000000000000038FEFFFF26FFFFFF00"
            + "0000000000000000FFFFFFFF0000000000000000000000000000FFFFFFFF82969800000000000000000002000000459E"
            + "10000000000078000000580200000F000000A91700090000000000000000600900000000000001000000000000000000"
            + "000088FEFFFF26FFFFFF000000000000000000FFFFFFFF0000000000000000000000000000FFFFFFFF83969800000000"
            + "000000000003000000459E100000000000F000000058020000E2FFFFFFA9170009000000000000000060090000000000"
            + "0001000000000000000000000010FEFFFF3AFFFFFF000000000000000000FFFFFFFF0000000000000000000000000000"
            + "FFFFFFFF84969800000000000000000004000000459E100000000000F0000000580200001E000000A917000900000000"
            + "000000006009000000000000010000000000000000000000B0FEFFFF3AFFFFFF000000000000000000FFFFFFFF000000"
            + "0000000000000000000000FFFFFFFF00000000";
    /** 13:00:37.440: facing left (last move action 3), the character at (612, -538), the session's 6th to 10th atoms. */
    private static final String SHARDS_FACING_LEFT = "459E10000500000085969800000000000000000000000000459E100000000000000000005802000000000000A9170009"
            + "00000000000000006009000000000000010000000000000000000000640200006EFDFFFF000001000000000000FFFFFF"
            + "FF0000000000000000000000000000FFFFFFFF86969800000000000000000001000000459E1000000000007800000058"
            + "0200000F000000A9170009000000000000000060090000000000000100000000000000000000008C02000082FDFFFF00"
            + "0001000000000000FFFFFFFF0000000000000000000000000000FFFFFFFF87969800000000000000000002000000459E"
            + "1000000000007800000058020000F1FFFFFFA91700090000000000000000600900000000000001000000000000000000"
            + "00003C02000082FDFFFF000001000000000000FFFFFFFF0000000000000000000000000000FFFFFFFF88969800000000"
            + "000000000003000000459E100000000000F0000000580200001E000000A9170009000000000000000060090000000000"
            + "00010000000000000000000000B402000096FDFFFF000001000000000000FFFFFFFF0000000000000000000000000000"
            + "FFFFFFFF89969800000000000000000004000000459E100000000000F000000058020000E2FFFFFFA917000900000000"
            + "0000000060090000000000000100000000000000000000001402000096FDFFFF000001000000000000FFFFFFFF000000"
            + "0000000000000000000000FFFFFFFF00000000";

    private final List<String> sink = new ArrayList<>();
    private Char chr;
    private Field field;
    private Adele adele;

    @Before
    public void aFourthJobAdeleWithAetherForgeOn() {
        GameDataAssume.skills();
        GameDataAssume.mobs();
        field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(CHAR_ID, LEVEL, sink, "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.ADELE_4.getJobId());
        AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
        chr.initBaseStats();
        field.getChars().add(chr);
        adele = (Adele) chr.getJobHandler();
        sink.clear();
    }

    private List<Integer> ops() {
        return sink.stream().map(l -> Integer.parseInt(l.split("\t")[1])).collect(Collectors.toList());
    }

    private String payload(OutHeader header) {
        return sink.stream().filter(l -> Integer.parseInt(l.split("\t")[1]) == header.getValue())
                .map(l -> l.split("\t")[2].toUpperCase()).findFirst().orElse(null);
    }

    private MobAttackInfo hit(int objectId, boolean killed) throws ReflectiveOperationException {
        CastHarness.cacheNoDrops(MOB_TEMPLATE);
        Mob mob = MobData.getMobDeepCopyById(MOB_TEMPLATE);
        mob.setPosition(new Position(objectId, 0));
        mob.setField(field);
        mob.setObjectId(objectId);
        field.addLife(mob);
        if (killed) {
            mob.setHp(0);
        }
        MobAttackInfo mai = new MobAttackInfo();
        mai.mob = mob;
        mai.mobId = objectId;
        return mai;
    }

    @Test
    public void aTriggerHitSendsTheForgeCooldownAetherMpKillsThenShards() throws ReflectiveOperationException {
        chr.getTemporaryStatManager().putCharacterStatValue(LW_Creation, new Option(1, Adele.CREATION, 0));
        adele.updateEther(105);
        sink.clear();
        AttackInfo ai = new AttackInfo();
        ai.skillId = Adele.DIVIDE;
        ai.mobAttackInfo = new ArrayList<>(List.of(hit(1001, true), hit(1002, false)));

        adele.afterAttackDamage(chr.getClient(), ai);

        Assert.assertEquals(List.of(OutHeader.AETHER_FORGE_ATTACK, OutHeader.COOLTIME_SET_MS,
                OutHeader.TEMPORARY_STAT_SET, OutHeader.STAT_CHANGED, OutHeader.STAT_CHANGED, OutHeader.TEMPORARY_STAT_SET,
                OutHeader.STAT_CHANGED, OutHeader.CREATE_MULTIPLE_SECOND_ATOMS).stream().map(h -> (int) h.getValue())
                .collect(Collectors.toList()), ops());
        Assert.assertEquals("4F9E0109", payload(OutHeader.AETHER_FORGE_ATTACK));
        Assert.assertEquals("010000004F9E0109DC05000000000000", payload(OutHeader.COOLTIME_SET_MS));
        Assert.assertEquals(120, chr.getTemporaryStatManager().getOption(LW_Ether).nOption);
    }

    @Test
    public void theForgeWaitsItsCooldownAndNeedsASword() {
        chr.getTemporaryStatManager().putCharacterStatValue(LW_Creation, new Option(1, Adele.CREATION, 0));
        Assert.assertEquals(1500, adele.getCreationAttackCooldown());
        adele.updateEther(60);
        sink.clear();
        adele.doCreationAttack();
        Assert.assertTrue(ops().isEmpty());
        adele.updateEther(160);
        adele.doCreationAttack();
        sink.clear();
        adele.doCreationAttack();
        Assert.assertTrue(ops().isEmpty());
    }

    private String forgeAttackWith(int ether) {
        chr.getTemporaryStatManager().putCharacterStatValue(LW_Creation, new Option(1, Adele.CREATION, 0));
        adele.updateEther(ether);
        sink.clear();
        adele.doCreationAttack();
        return payload(OutHeader.AETHER_FORGE_ATTACK);
    }

    /** 13:01:44.699, 220 aether: the four-sword attack. */
    @Test
    public void theForgeWithFourSwords() {
        Assert.assertEquals("509E0109", forgeAttackWith(220));
    }

    /** 13:01:54.799, 306 aether: the six-sword attack, Out 1568 there (1592 in v272, the same single int). */
    @Test
    public void theForgeWithSixSwords() {
        Assert.assertEquals("519E0109", forgeAttackWith(306));
        Assert.assertEquals("3906" + "519E0109",
                PacketBytes.hex(UserLocal.aetherForgeAttack(Adele.CREATION_ATTACK_6_SWORDS)).replace(" ", ""));
    }

    @Test
    public void noAetherLeftResetsTheGauge() {
        adele.updateEther(100);
        sink.clear();
        adele.decreaseEther(100);
        Assert.assertEquals(List.of((int) OutHeader.TEMPORARY_STAT_RESET.getValue(), (int) OutHeader.STAT_CHANGED.getValue()),
                ops());
        Assert.assertFalse(chr.getTemporaryStatManager().hasStat(LW_Ether));
    }

    @Test
    public void shardsFacingRightFollowTheData() {
        chr.setMoveAction((byte) RIGHT);
        chr.setPosition(new Position(-416, -118));
        adele.createShardSecondAtoms(chr.getPosition());
        Assert.assertEquals(SHARDS_FACING_RIGHT, payload(OutHeader.CREATE_MULTIPLE_SECOND_ATOMS));
    }

    @Test
    public void shardsFacingLeftAreMirrored() {
        chr.setMoveAction((byte) LEFT);
        chr.setPosition(new Position(612, -538));
        for (int i = 0; i < EARLIER_ATOMS; i++) {
            chr.getNewSecondAtomKey();
        }
        adele.createShardSecondAtoms(chr.getPosition());
        Assert.assertEquals(SHARDS_FACING_LEFT, payload(OutHeader.CREATE_MULTIPLE_SECOND_ATOMS));
    }

    @Test
    public void huntingDecreeSpendsTheAetherBeforeItsSwordsGoOut() {
        adele.updateEther(197);
        sink.clear();
        adele.createEtherSwordSecondAtoms(0, new Position(0, 0));
        List<Integer> ops = ops();
        Assert.assertTrue(ops.indexOf((int) OutHeader.TEMPORARY_STAT_SET.getValue())
                < ops.indexOf((int) OutHeader.CREATE_MULTIPLE_SECOND_ATOMS.getValue()));
        String swords = payload(OutHeader.CREATE_MULTIPLE_SECOND_ATOMS);
        Assert.assertTrue(swords.startsWith("459E10000200000080969800" + "00000000" + "07000000" + "00000000"));
        Assert.assertTrue(swords.contains("81969800" + "00000000" + "07000000" + "01000000"));
    }

    @Test
    public void aetherGuardsReleaseLeavesTheCastsInvincibility() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        adele.handleKeyDownSkill(chr, Adele.AETHER_GUARD, null);
        Assert.assertEquals(Adele.AETHER_GUARD, tsm.getOption(NotDamaged).rOption);
        Assert.assertTrue(tsm.hasStat(IndieAntiMagicShell));
        Assert.assertFalse(tsm.hasStat(AntiMagicShell));
        sink.clear();
        adele.handleCancelKeyDownSkill(chr, Adele.AETHER_GUARD);
        Assert.assertEquals(1, ops().stream().filter(op -> op == OutHeader.TEMPORARY_STAT_RESET.getValue()).count());
        Assert.assertTrue(tsm.hasStat(NotDamaged));
        Assert.assertFalse(tsm.hasStat(LW_Dike));
        Assert.assertFalse(tsm.hasStat(KeyDownEnable));
        Assert.assertTrue(chr.hasSkillOnCooldown(Adele.AETHER_GUARD));
    }
}
