package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.union.ChampionRaidField;
import net.swordie.ms.client.character.union.ChampionRaidResult;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Champion raid's UNION_CHAMPION_RAID_RESULT and CHAMPION_RAID_FIELD packets. */
public class ChampionRaidGoldenTest {

    @Test
    public void raidResults() {
        assertBytes("8E02 00000000", ContentPacket.championRaidResult(ChampionRaidResult.open()));
        assertBytes("8E02 01000000 00000000", ContentPacket.championRaidResult(ChampionRaidResult.reset()));
        assertBytes("8E02 03000000", ContentPacket.championRaidResult(ChampionRaidResult.tagTimer()));
        assertBytes("8E02 04000000 01000000 02000000 03000000 04000000", ContentPacket.championRaidResult(ChampionRaidResult.config(1, 2, 3, 4)));
        assertBytes("8E02 06000000 02000000 05000000 00000000", ContentPacket.championRaidResult(ChampionRaidResult.swap(2, 5)));
        assertBytes("8E02 07000000", ContentPacket.championRaidResult(ChampionRaidResult.swapDone()));
        assertBytes("8E02 08000000 03000000", ContentPacket.championRaidResult(ChampionRaidResult.timeOver(3)));
        assertBytes("8E02 09000000 00000000", ContentPacket.championRaidResult(ChampionRaidResult.pause(0)));
        assertBytes("8E02 0A000000 2A000000 18FCFFFF", ContentPacket.championRaidResult(ChampionRaidResult.time(42, -1000)));
    }

    @Test
    public void raidField() {
        assertBytes("0F09 00000000 01000000 02000000 00000000 00000000", ContentPacket.championRaidField(ChampionRaidField.stage(1, 2)));
        assertBytes("0F09 01000000 02000000 2C010000 00000000", ContentPacket.championRaidField(ChampionRaidField.progress(2, 300, 0)));
    }
}
