package net.swordie.ms.connection.netty;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.social.minigame.FPSModeHandler;
import net.swordie.ms.handlers.user.JobSkillHandler;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A shot in FPS mode (Eagle Hunt, the Tower of Oz shooting floor) is In 492 on 272.3 and reaches FPSModeHandler.
 */
public class FpsShootHeaderTest {

    @Test
    public void shootAttackInFps() throws Exception {
        assertEquals(InHeader.SHOOT_ATTACK_IN_FPS_REQUEST, InHeader.getInHeaderByOp((short) 492));
        Handler handler = FPSModeHandler.class.getMethod("handleShootAttackInFPSRequest", Char.class, InPacket.class)
                .getAnnotation(Handler.class);
        assertNotNull(handler);
        assertEquals(InHeader.SHOOT_ATTACK_IN_FPS_REQUEST, handler.op());
    }

    /** Illium's Resonance beam reports what it touches once a second, In 1471 on 272.3. */
    @Test
    public void illiumResonanceLink() throws Exception {
        assertEquals(InHeader.ILLIUM_RESONANCE_LINK, InHeader.getInHeaderByOp((short) 1471));
        Handler handler = JobSkillHandler.class.getMethod("handleIlliumResonanceLink", Char.class, InPacket.class)
                .getAnnotation(Handler.class);
        assertNotNull(handler);
        assertEquals(InHeader.ILLIUM_RESONANCE_LINK, handler.op());
    }
}
