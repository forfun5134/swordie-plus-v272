package net.swordie.ms.handlers;

import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The lock table is read from resources/data: if it failed to load, no dropped or failed request would be unlocked. */
public class ClientRequestLockTableTest {

    @Test public void theRealTableLoadsWithEveryRow() {
        var table = DataTable.read("client-request-lock");
        assertTrue(table.rows().size() > 200);
        assertEquals(table.rows().size(), ClientRequestLock.size());
        for (var row : table.rows()) {
            int lock = row.i("lock");
            assertTrue("lock " + lock + " for " + row.i("op"), lock == 1 || lock == 2);
        }
    }

    @Test public void knownLockingRequestsAreInIt() {
        assertTrue(ClientRequestLock.isLocking(InHeader.USER_BAG_ITEM_USE_REQUEST.getValue()));
        assertTrue(ClientRequestLock.isLocking(InHeader.USER_FREE_MIRACLE_CUBE_ITEM_USE_REQUEST.getValue()));
        assertTrue(ClientRequestLock.isLocking(InHeader.USER_BONUS_MYSTICAL_CUBE_ITEM_USE_REQUEST.getValue()));
        assertTrue(ClientRequestLock.isLocking(InHeader.USER_BONUS_BRIGHT_CUBE_ITEM_USE_REQUEST.getValue()));
        assertTrue(ClientRequestLock.isLocking(InHeader.USER_PORTAL_AREA_REQUEST.getValue()));
        assertEquals(385, InHeader.USER_BAG_ITEM_USE_REQUEST.getValue());
        assertEquals(374, InHeader.USER_FREE_MIRACLE_CUBE_ITEM_USE_REQUEST.getValue());
        assertEquals(375, InHeader.USER_BONUS_MYSTICAL_CUBE_ITEM_USE_REQUEST.getValue());
    }
}
