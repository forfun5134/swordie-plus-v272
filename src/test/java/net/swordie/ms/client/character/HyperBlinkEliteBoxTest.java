package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * The Elite Boss's Rare Treasure Chest (2433834, Item.wz tradeBlock=1) in the Hat's Might of the Elite Boss mission, as
 * GMS v272 drops it: a drop of its own owned by the character that the pet picks up, the item lasting 24 hours from the
 * drop (gms-1115-v272-bowmaster 1355 Channel 1 15:01:20.052 DROP_ENTER_FIELD, owner the character, pet pick-up 1,
 * expiry 2026-11-16 23:01:19 UTC; 15:01:24.372 PET_DROP_PICK_UP_REQUEST and 15:01:24.414 the chest in the Use
 * inventory). Before, the untradable chest only faded away on the ground.
 */
public class HyperBlinkEliteBoxTest {

    private static final int RARE_TREASURE_CHEST = 2433834;
    private static final int OWNER = 1000003;

    @Test
    public void theChestStaysOnTheGroundForItsOwnerForADay() {
        Field hat = new Field(HyperBlink.FIELD) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }
        };
        Char chr = new Char();
        chr.setId(OWNER);
        Item chest = new Item();
        chest.setItemId(RARE_TREASURE_CHEST);
        chest.setQuantity(1);
        LocalDateTime before = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);

        Drop drop = HyperBlinkMissions.dropEliteBossBox(hat, chr, new Position(257, 2), chest);

        assertSame(drop, hat.getLifeByObjectID(drop.getObjectId()));
        assertEquals(OWNER, drop.getOwnerID());
        assertTrue(drop.canBePickedUpByPet());
        LocalDateTime expires = chest.getDateExpire().toLocalDateTime();
        Duration left = Duration.between(before, expires);
        assertTrue(left.compareTo(Duration.ofHours(HyperBlinkMissions.ELITE_BOSS_BOX_HOURS)) >= 0);
        assertTrue(left.compareTo(Duration.ofHours(HyperBlinkMissions.ELITE_BOSS_BOX_HOURS).plusMinutes(1)) < 0);
    }
}
