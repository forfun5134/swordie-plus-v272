package net.swordie.ms.handlers.social.module;

import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildSkill;
import net.swordie.ms.client.guild.HeroicGuildRules;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.world.WorldType;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

/** The two timers a Noblesse reset leaves, against GMS v272 guild data and the v272 client's reads. */
public class GuildNoblesseResetTimerTest {

    /**
     * (GUILD_RESULT, a Heroic guild's data): 91000045 and 91000046
     * level 1 with empty names, 91000045's time 23 hours before 91000046's.
     */
    private static final String GMS_TIMERS = "ED8C6C05" + "0100" + "003648433478DB01" + "0000" + "0000"
            + "EE8C6C05" + "0100" + "008EED0BF578DB01" + "0000" + "0000";
    private static final int ENTRY = 18, TIME_AT = 6;
    /** 2026-01-15 00:00 UTC, a day without a clock change. */
    private static final long RESET_AT = 1768435200000L;

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static long time(byte[] data, int entry) {
        return ByteBuffer.wrap(data, entry * ENTRY + TIME_AT, 8).order(ByteOrder.LITTLE_ENDIAN).getLong();
    }

    private static byte[] encodeTimersOfAReset() {
        Guild guild = new Guild(true);
        guild.setSkills(new HashMap<>());
        long now = RESET_AT;
        GuildSkill use = GuildModule.startResetTimer(guild, GuildModule.NOBLESSE_USE_COOLDOWN_SKILL,
                now + GuildModule.NOBLESSE_USE_COOLDOWN_MS);
        GuildSkill reset = GuildModule.startResetTimer(guild, GuildModule.NOBLESSE_RESET_COOLDOWN_SKILL,
                now + GuildModule.NOBLESSE_RESET_COOLDOWN_MS);
        OutPacket out = new OutPacket();
        for (GuildSkill timer : new GuildSkill[]{use, reset}) {
            out.encodeInt(timer.getSkillID());
            timer.encode(out);
        }
        return out.getData();
    }

    private static String withoutTimes(String hex) {
        return hex.substring(0, 2 * TIME_AT) + hex.substring(2 * (TIME_AT + 8), 2 * (ENTRY + TIME_AT))
                + hex.substring(2 * (ENTRY + TIME_AT + 8));
    }

    @Test
    public void aResetWritesBothTimerEntriesAsGms() {
        Assert.assertEquals(withoutTimes(GMS_TIMERS), withoutTimes(hex(encodeTimersOfAReset())));
    }

    /** 272 0x1460a53a0 refuses the four Noblesse skills until 91000045's time; 0x1460a5db0 the reset until 91000046's. */
    @Test
    public void theSkillsOpenTwentyThreeHoursBeforeTheNextResetAsGms() {
        byte[] gms = new byte[GMS_TIMERS.length() / 2];
        for (int i = 0; i < gms.length; i++) {
            gms[i] = (byte) Integer.parseInt(GMS_TIMERS.substring(2 * i, 2 * i + 2), 16);
        }
        byte[] ours = encodeTimersOfAReset();
        Assert.assertEquals(time(gms, 1) - time(gms, 0), time(ours, 1) - time(ours, 0));
    }

    @Test
    public void heroicGuildDataKeepsTheTimers() {
        Map<Integer, GuildSkill> skills = new HashMap<>();
        for (int id : new int[]{GuildModule.NOBLESSE_USE_COOLDOWN_SKILL, GuildModule.NOBLESSE_RESET_COOLDOWN_SKILL}) {
            GuildSkill timer = new GuildSkill();
            timer.setSkillID(id);
            timer.setLevel(1);
            skills.put(id, timer);
        }
        Assert.assertEquals(skills.keySet(), HeroicGuildRules.visibleSkills(WorldType.Reboot, skills).keySet());
    }
}
