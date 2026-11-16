package net.swordie.ms.connection.packet;

import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SkillUseEffectFieldsTest {

    private static final int RECOVERY = 1001;
    private static final int FLECHE_RETOUR = 24141505;
    private static final int FLECHE_RETOUR_BYTES = 25;

    private static int length(int skillId) {
        return UserPacket.effect(Effect.skillUse(skillId, 1, 1, 0)).getData().length;
    }

    @Test
    public void everyListedSkillCarriesItsFieldsAfterThePlainEffect() {
        int plain = length(RECOVERY);
        int rows = 0;
        for (DataTable.Row row : DataTable.read("skill-use-effect-fields").rows()) {
            int bytes = 0;
            for (int width : row.ints("fields")) {
                assertTrue(row.str("name") + ": a field is a byte or an int", width == 1 || width == 4);
                bytes += width;
            }
            assertEquals(row.str("name"), plain + bytes, length(row.i("skillId")));
            rows++;
        }
        assertTrue("rows", rows >= 20);
    }

    @Test
    public void flecheRetourReadsItsDataFieldsThenItsOwn() {
        assertEquals(length(RECOVERY) + FLECHE_RETOUR_BYTES, length(FLECHE_RETOUR));
    }
}
