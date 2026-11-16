package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public class SkillCooldownStartGoldenTest {

    private static final Path ROWS = Path.of("src", "test", "resources", "gmstables", "cooldown-start.tsv");
    private static final int OPCODE_BYTES = 2;
    private static final int MS_OFFSET = 8;
    private static final int CLOCK_SLACK_MS = 3;

    private final List<byte[]> sent = new ArrayList<>();

    private Char character() {
        Char chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public void write(OutPacket outPacket) {
                if (outPacket.getHeader() == OutHeader.COOLTIME_SET_MS.getValue()) {
                    byte[] data = outPacket.getData();
                    byte[] body = new byte[data.length - OPCODE_BYTES];
                    System.arraycopy(data, OPCODE_BYTES, body, 0, body.length);
                    sent.add(body);
                }
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setJobHandler(new Ren(chr));
        return chr;
    }

    private static void learn(Char chr, int skillId, int level) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        if (skill != null) {
            skill.setCurrentLevel(level);
            chr.getSkills().add(skill);
        }
    }

    private static int levelWithCooldown(int skillId, int ms) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        for (int level = si.getMaxLevel(); level >= 1; level--) {
            int sec = si.getValue(SkillStat.cooltime, level);
            if ((sec > 0 ? sec * 1000 : si.getValue(SkillStat.cooltimeMS, level)) == ms) {
                return level;
            }
        }
        return si.getMaxLevel();
    }

    private static void request(Char chr, String kind, int skillId) {
        AttackInfo attack = new AttackInfo();
        SkillUseInfo use = new SkillUseInfo();
        use.skillID = skillId;
        use.slv = 1;
        switch (kind) {
            case "cast" -> chr.checkAndSetSkillCooltime(skillId, attack, use, SkillUseSource.SkillUseRequest);
            case "attack" -> {
                attack.skillId = skillId;
                chr.checkAndSetSkillCooltime(skillId, attack, use, SkillUseSource.AttackUseRequest);
            }
            case "shootobj" -> chr.checkAndSetSkillCooltime(skillId, attack, use, SkillUseSource.ShootObjCreateRequest);
            case "grenade" -> chr.checkAndSetSkillCooltime(skillId, attack, use, SkillUseSource.ThrowGrenadeRequest);
            default -> chr.startCooldownsOn(skillId, SkillCooldownStart.Trigger.valueOf(kind));
        }
    }

    private static byte[] bytes(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return out;
    }

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static byte[] withoutClockSlack(byte[] ours, byte[] gms) {
        if (ours.length != gms.length) {
            return ours;
        }
        int ourMs = ByteBuffer.wrap(ours).order(ByteOrder.LITTLE_ENDIAN).getInt(MS_OFFSET);
        int gmsMs = ByteBuffer.wrap(gms).order(ByteOrder.LITTLE_ENDIAN).getInt(MS_OFFSET);
        if (ourMs <= gmsMs && gmsMs - ourMs <= CLOCK_SLACK_MS) {
            byte[] out = ours.clone();
            ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).putInt(MS_OFFSET, gmsMs);
            return out;
        }
        return ours;
    }

    @Test
    public void everyTriggerKindSendsTheGmsBytes() throws IOException {
        int rows = 0;
        for (String line : Files.readAllLines(ROWS, StandardCharsets.UTF_8)) {
            String[] f = line.split("\t", -1);
            if (line.startsWith("#") || f.length < 4 || f[0].equals("trigger")) {
                continue;
            }
            rows++;
            String kind = f[0];
            int skillId = Integer.parseInt(f[1]);
            Assume.assumeTrue("needs the skill data", SkillData.getSkillInfoById(skillId) != null);
            sent.clear();
            Char chr = character();
            if (kind.equals("none")) {
                learn(chr, skillId, SkillData.getSkillInfoById(skillId).getMaxLevel());
                request(chr, "cast", skillId);
                Assert.assertEquals(kind + " " + skillId, 0, sent.size());
                continue;
            }
            int key = Integer.parseInt(f[2]);
            byte[] gms = bytes(f[3].trim());
            int ms = ByteBuffer.wrap(gms).order(ByteOrder.LITTLE_ENDIAN).getInt(MS_OFFSET);
            learn(chr, key, levelWithCooldown(key, ms));
            if (skillId != key) {
                learn(chr, skillId, SkillData.getSkillInfoById(skillId).getMaxLevel());
            }
            request(chr, kind, skillId);
            Assert.assertEquals(kind + " " + skillId + ": packets", 1, sent.size());
            Assert.assertEquals(kind + " " + skillId, hex(gms), hex(withoutClockSlack(sent.get(0), gms)));
            for (String other : new String[]{"cast", "attack", "prepare", "release"}) {
                if (!other.equals(kind) && SkillCooldownStart.skips(skillId, SkillCooldownStart.Trigger.valueOf(other))) {
                    sent.clear();
                    Char fresh = character();
                    learn(fresh, key, levelWithCooldown(key, ms));
                    request(fresh, other, skillId);
                    Assert.assertEquals(other + " of " + skillId + " starts nothing", 0, sent.size());
                }
            }
        }
        Assert.assertTrue("no golden rows", rows >= 7);
    }
}
