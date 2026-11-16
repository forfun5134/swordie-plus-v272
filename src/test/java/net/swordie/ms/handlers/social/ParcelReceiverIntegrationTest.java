package net.swordie.ms.handlers.social;

import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** Duey delivers within one world, as GMS: a name in another world isn't found, so no parcel can cross worlds. */
public class ParcelReceiverIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private void character(int id, int world, String name) throws Exception {
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,name,level) VALUES(" + id + ",'" + name + "',10)",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + id + "," + world + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata) VALUES(" + id + "," + id + "," + id + "," + id + ")",
                "SET FOREIGN_KEY_CHECKS=1");
    }

    @Test
    public void aReceiverInAnotherWorldIsNotFound() throws Exception {
        character(91701, 1, "ParcelBera");
        character(91702, 45, "ParcelKronos");
        assertEquals(91701, ParcelHandler.receiver("ParcelBera", 1).id());
        assertEquals(91702, ParcelHandler.receiver("ParcelKronos", 45).accountId());
        assertNull(ParcelHandler.receiver("ParcelKronos", 1));
        assertNull(ParcelHandler.receiver("ParcelBera", 45));
    }
}
