package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.field.DarknellFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.boss.darknell.DarknellElitePattern;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Guard Captain Darknell (maplestorywiki.net, GMS):
 * <ul>
 *     <li>Corrupted Warriors are summoned continuously (10b HP Normal, 30b Hard).</li>
 *     <li>Elite Bosses attack from the field: no mob spawns, the client draws each attack from WILL_USE_SKILL
 *     (darknell-elite-patterns.tsv).</li>
 * </ul>
 * Darknell's own attacks (slashes, charge, slam, pillars of light, meteors, Ultimate Sword Technique) are his skills
 * in the game data.
 */
public class DarknellInstanceHelper extends BossMechanicsHelper {

    private static final int MAX_WARRIORS = 6;
    private static final int ENTRY_NOTICE_MS = 5000; // GMS
    // GMS: the first elite attack about 7.5 s after Darknell appears, then one every 5.0-6.5 s (Hard: 1 or 2 at once)
    private static final long ELITE_FIRST_MS = 7500;
    private static final long ELITE_INTERVAL_MS = 5000;
    private static final int ELITE_INTERVAL_JITTER_MS = 1500;
    private static final int CORRUPTED_WARRIOR_MOB = 8645003;
    private static final int CORRUPTED_WARRIOR_HARD_MOB = 8645069;

    @Override
    protected Set<Integer> getBossIds() {
        return Set.of(BossConstants.DARKNELL_NORMAL, BossConstants.DARKNELL_HARD);
    }

    private int warriorId() {
        return isHardMode() ? CORRUPTED_WARRIOR_HARD_MOB : CORRUPTED_WARRIOR_MOB;
    }

    @Override
    protected void startMechanics() {
        bossNotice(WeatherEffNoticeType.Darknell,
                "Guard Captain Darknell: As long as my army stands, you will not trouble my master!", ENTRY_NOTICE_MS);
        every(8000, () -> {
            if (countAlive(warriorId()) < MAX_WARRIORS) {
                spawnAdd(warriorId(), randomGround(), 0);
            }
        });
        scheduleElitePatterns(ELITE_FIRST_MS);
    }

    private void scheduleElitePatterns(long delayMs) {
        later(delayMs, () -> {
            sendElitePatterns();
            scheduleElitePatterns(ELITE_INTERVAL_MS + Util.getRandom(ELITE_INTERVAL_JITTER_MS));
        });
    }

    private void sendElitePatterns() {
        Mob boss = getBoss();
        List<Char> chars = getLivingChars();
        Field field = getField();
        if (boss == null || chars.isEmpty() || field == null) {
            return;
        }
        List<DarknellElitePattern.Template> templates = new ArrayList<>(DarknellElitePattern.templates().values());
        int count = isHardMode() && Util.getRandomBool() ? 2 : 1;
        List<DarknellElitePattern> patterns = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Char target = Util.getRandomFromCollection(chars);
            patterns.add(DarknellElitePattern.roll(Util.getRandomFromCollection(templates), boss.getObjectId(),
                    target.getId(), target.getPosition(), this::randomGround));
        }
        field.broadcastPacket(DarknellFieldPacket.elitePatterns(patterns));
    }
}
