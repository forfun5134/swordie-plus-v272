package net.swordie.ms.world.field.instance.instancehelper;
import net.swordie.ms.connection.netty.FieldGateMode;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.fieldeffect.FieldEffectType;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.Assert.*;
public class MapleTourInstanceHelperTest {
    private boolean gateWasHold;
    @org.junit.Before public void gateOnHold(){gateWasHold=FieldGateMode.INSTANCE.isHold();FieldGateMode.INSTANCE.setHold(true);}
    @org.junit.After public void gateRestore(){FieldGateMode.INSTANCE.setHold(gateWasHold);}

    private Mob mob(int objectId) {var mob=new Mob(9601420);mob.setObjectId(objectId);return mob;}
    private EmbeddedChannel connect(Field field) {
        var chr=new Char();chr.setId(9);chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setName("TourClearTest");
        var channel=new EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,new byte[4],new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        chr.setClient(client);client.setChr(chr);client.setFieldTestGate(true);field.getChars().add(chr);
        return channel;
    }
    private void assertClear(EmbeddedChannel channel,byte[] seed) {
        ByteBuf frame=channel.readOutbound();assertNotNull("Last monster must send CLEAR through the real QA gate",frame);
        try {
            frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
            MapleCrypto.encInit(seed[0],body,true);MapleCrypto.getNewIv(seed);
            var packet=new InPacket(body);
            assertEquals(OutHeader.FIELD_EFFECT.getValue(),packet.decodeShort());
            assertEquals(FieldEffectType.ScreenAutoLetterBox.getVal(),packet.decodeByte());
            assertEquals("monsterPark/clear",packet.decodeString());
            assertEquals(0,packet.decodeInt());assertEquals(-1,packet.decodeInt());
            assertEquals(0,packet.getUnreadAmount());
        } finally {frame.release();}
    }
    @Test public void eachStageAnnouncesClearOnceOnlyAfterItsLastTrackedMonsterThroughQaGate() {
        var helper=new MapleTourInstanceHelper(9,UUID.randomUUID());
        for(int id:new int[]{867150000,867150015,867150030,867150045,867150060,867150075}) {
            var field=new Field(id);var channel=connect(field);
            try {
                var first=mob(1);var last=mob(2);
                helper.onMobDeath(field,first);assertNull(channel.readOutbound());
                helper.onMobSpawn(field,first);helper.onMobSpawn(field,last);
                helper.onMobDeath(field,mob(99));helper.onMobDeath(field,first);
                assertNull("No CLEAR or rewards while a tracked monster remains",channel.readOutbound());
                helper.onMobDeath(field,last);assertClear(channel,new byte[4]);
                helper.onMobDeath(field,last);helper.onMobDeath(field,first);helper.onMobDeath(field,mob(99));
                assertNull("No repeated CLEAR or premature completion reward",channel.readOutbound());
                var unverified=new OutPacket(OutHeader.MESSAGE);unverified.encodeByte(127);
                field.getChars().get(0).getClient().write(unverified);
                assertNull("Unverified packets must remain blocked",channel.readOutbound());
            } finally {channel.finishAndReleaseAll();}
        }
    }
    @Test public void concurrentLastDeathsCannotAnnounceClearTwice() throws Exception {
        var helper=new MapleTourInstanceHelper(9,UUID.randomUUID());var field=new Field(867150000);
        var channel=connect(field);var pool=Executors.newFixedThreadPool(2);
        try {
            var first=mob(1);var last=mob(2);helper.onMobSpawn(field,first);helper.onMobSpawn(field,last);
            var go=new CountDownLatch(1);
            var a=pool.submit(()->{go.await();helper.onMobDeath(field,first);return null;});
            var b=pool.submit(()->{go.await();helper.onMobDeath(field,last);return null;});
            go.countDown();a.get(5,TimeUnit.SECONDS);b.get(5,TimeUnit.SECONDS);channel.runPendingTasks();
            assertClear(channel,new byte[4]);assertNull(channel.readOutbound());
        } finally {pool.shutdownNow();channel.finishAndReleaseAll();}
    }
    @Test public void onlyTrackedDeathsOnTheCurrentStageAuthorizeItsOwner(){
        var field=new Field(867150000);var chr=new Char(){@Override public Field getField(){return field;}};chr.setId(9);
        var run=UUID.randomUUID();var helper=new MapleTourInstanceHelper(9,run);
        assertFalse(helper.provesStage(chr,run,1));
        var first=new Mob(9601420);first.setObjectId(1);var second=new Mob(9601420);second.setObjectId(2);
        helper.onMobSpawn(field,first);helper.onMobSpawn(field,second);helper.onMobDeath(field,first);
        assertFalse(helper.provesStage(chr,run,1));helper.onMobDeath(new Field(867150015),second);assertFalse(helper.provesStage(chr,run,1));
        helper.onMobDeath(field,second);assertTrue(helper.provesStage(chr,run,1));
        assertFalse(helper.provesStage(chr,run,2));assertFalse(helper.provesStage(chr,UUID.randomUUID(),1));chr.setId(10);assertFalse(helper.provesStage(chr,run,1));
        assertFalse(helper.canRespawnMobs(field));assertFalse(helper.usesField(867149000));
    }
}
