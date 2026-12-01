package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Shine Pass configuration packet (Out 2886: UI router 0x144989100 -> 0x1405e9a50 -> 0x1405e9940).
 */
public final class ShinePassPacket {

    public static final int TYPE_SHINE_PASS = 3;
    public static final int DEFAULT_LEVEL_COUNT = 15;
    public static final int DEFAULT_COMPLETE_COUNT = 9;
    public static final int DEFAULT_FASHION_COUNT = 14;
    public static final int DEFAULT_TIME_GIFT_COUNT = 4;
    public static final int QUEST_PROGRESS_ID = 600541;
    public static final int QUEST_LEVEL_REWARDS_ID = 600542;
    public static final int QUEST_PASS_COMPLETE_TIME_ID = 600543;
    public static final int QUEST_FASHION_REWARDS_ID = 600543;

    private enum Flag {
        INACTIVE(0),
        ACTIVE(1);

        private final int code;

        Flag(int code) {
            this.code = code;
        }

        int code() {
            return code;
        }
    }

    /** Active configuration payload for Shine Pass (client type 3). */
    public record Config(
            Instant start,
            Instant end,
            int levelCount,
            int completeCount,
            int fashionCount,
            int timeGiftCount,
            int questProgressId,
            int questLevelRewardsId,
            int questPassCompleteTimeId,
            int questFashionRewardsId,
            int dailyTimeCapSec,
            List<Long> timeGiftThresholdsSec,
            int bonusExpPct,
            int bonusDropPct) {

        public Config {
            Objects.requireNonNull(start, "start");
            Objects.requireNonNull(end, "end");
            Objects.requireNonNull(timeGiftThresholdsSec, "timeGiftThresholdsSec");
            timeGiftThresholdsSec = List.copyOf(timeGiftThresholdsSec);
        }

        /** Standard v272.3 Shine Pass config using the client's fixed counts and quest IDs. */
        public static Config forShinePass(Instant start, Instant end, int dailyTimeCapSec,
                                          List<Long> timeGiftThresholdsSec, int bonusExpPct, int bonusDropPct) {
            return new Config(start, end, DEFAULT_LEVEL_COUNT, DEFAULT_COMPLETE_COUNT, DEFAULT_FASHION_COUNT,
                    DEFAULT_TIME_GIFT_COUNT, QUEST_PROGRESS_ID, QUEST_LEVEL_REWARDS_ID,
                    QUEST_PASS_COMPLETE_TIME_ID, QUEST_FASHION_REWARDS_ID, dailyTimeCapSec,
                    timeGiftThresholdsSec, bonusExpPct, bonusDropPct);
        }
    }

    private ShinePassPacket() {
    }

    /** Sends flag=0 to mark Shine Pass inactive on the client. */
    public static OutPacket inactive() {
        return write(Flag.INACTIVE, null);
    }

    /** Sends flag=1 along with the full Shine Pass dates, thresholds, and bonus percentages. */
    public static OutPacket config(Config config) {
        return write(Flag.ACTIVE, Objects.requireNonNull(config, "config"));
    }

    private static OutPacket write(Flag flag, Config config) {
        OutPacket out = new OutPacket(OutHeader.SHINE_PASS_CONFIG);
        out.encodeInt(TYPE_SHINE_PASS);
        out.encodeInt(flag.code());
        if (flag == Flag.ACTIVE) {
            out.encodeFT(FileTime.fromEpochMillis(config.start().toEpochMilli()));
            out.encodeFT(FileTime.fromEpochMillis(config.end().toEpochMilli()));
            out.encodeInt(config.levelCount());
            out.encodeInt(config.completeCount());
            out.encodeInt(config.fashionCount());
            out.encodeInt(config.timeGiftCount());
            out.encodeInt(config.questProgressId());
            out.encodeInt(config.questLevelRewardsId());
            out.encodeInt(config.questPassCompleteTimeId());
            out.encodeInt(config.questFashionRewardsId());
            out.encodeInt(config.dailyTimeCapSec());
            List<Long> thresholds = config.timeGiftThresholdsSec();
            out.encodeInt(thresholds.size());
            for (long sec : thresholds) {
                out.encodeLong(sec);
            }
            out.encodeInt(config.bonusExpPct());
            out.encodeInt(config.bonusDropPct());
        }
        return out;
    }
}
