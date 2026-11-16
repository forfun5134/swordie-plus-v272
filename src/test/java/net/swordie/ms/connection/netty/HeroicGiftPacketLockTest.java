package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class HeroicGiftPacketLockTest {
    private static final Object mobMonitor=new Object();
    private static CountDownLatch packetEntered;
    public static void attack(Char chr,InPacket packet) {
        packetEntered.countDown();
        synchronized(mobMonitor) { /* mirrors Mob.addDamage/setHp after finding the mob */ }
    }
    @Test public void packetCannotHoldGiftLockWhileWaitingForAScheduledMobDeath() throws Exception {
        var handler=new ChannelHandler(false);var channel=new EmbeddedChannel(handler);
        var client=new Client(channel,new byte[4],new byte[4]);
        client.setChr(new Char(){@Override public String getName(){return "LockProbe";}});
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        var field=ChannelHandler.class.getDeclaredField("handlers");field.setAccessible(true);
        var handlers=(Map<InHeader,Method>)field.get(null);var header=InHeader.USER_CHAT;
        var old=handlers.put(header,getClass().getMethod("attack",Char.class,InPacket.class));
        var schedulerEntered=new CountDownLatch(1);packetEntered=new CountDownLatch(1);
        var pool=Executors.newFixedThreadPool(2);
        try {
            var scheduled=pool.submit(()->{
                synchronized(mobMonitor) {
                    schedulerEntered.countDown();assertTrue(packetEntered.await(3,TimeUnit.SECONDS));
                    // A timeout diagnoses the inversion without leaving two permanently deadlocked test threads.
                    boolean acquired=CharacterMutation.LOCK.tryLock(500,TimeUnit.MILLISECONDS);
                    if(acquired)try {new Item().setQuantity(1);}finally{CharacterMutation.LOCK.unlock();}
                    return acquired;
                }
            });
            assertTrue(schedulerEntered.await(3,TimeUnit.SECONDS));
            var packet=pool.submit(()->{short op=header.getValue();handler.channelRead0(channel.pipeline().context(handler),new InPacket(new byte[]{(byte)op,(byte)(op>>8)}));});
            assertTrue("Packet lock inverted with the scheduled mob monitor",scheduled.get(5,TimeUnit.SECONDS));
            packet.get(5,TimeUnit.SECONDS);
        } finally {
            if(old==null)handlers.remove(header);else handlers.put(header,old);
            pool.shutdownNow();channel.pipeline().remove(handler);channel.finishAndReleaseAll();
        }
    }
}
