package net.swordie.ms.client.character.skills.vmatrix;

import org.junit.Test;
import static org.junit.Assert.*;

public class V271MatrixTransactionsTest {
    @Test public void capIsCheckedBeforeConsumptionIncludingUnlockException(){
        assertEquals(9999,V271MatrixTransactions.pointsAfter(9998,1,1,false));
        assertEquals(-1,V271MatrixTransactions.pointsAfter(9999,1,1,false));
        assertEquals(9999,V271MatrixTransactions.pointsAfter(9999,15,1,true));
        assertEquals(-1,V271MatrixTransactions.pointsAfter(9999,15,2,true));
        assertEquals(-1,V271MatrixTransactions.pointsAfter(0,54,Integer.MAX_VALUE,false));
        assertEquals(-1,V271MatrixTransactions.pointsAfter(0,1,-1,false));
        assertEquals(-1,V271MatrixTransactions.pointsAfter(0,0,1,false));
    }
}
