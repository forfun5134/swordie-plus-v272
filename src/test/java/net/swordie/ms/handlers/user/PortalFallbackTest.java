package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.PortalType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** A portal whose script is missing never skips a script gate, and the missing script is still reported. */
public class PortalFallbackTest {

    private static final int HERE = 123450000;
    private static final int BEYOND = 123460000;
    private static final String SCRIPT = "pt_go" + BEYOND;

    private final List<String> missing = new ArrayList<>();
    private final ServerHooks.Hooks hook = new ServerHooks.Hooks() {
        @Override
        public void onScriptMissing(Char chr, ScriptType type, String name) {
            missing.add(type + "/" + name);
        }
    };
    private FieldInfo here;

    @Before
    public void setUp() {
        here = new FieldInfo(HERE);
        FieldData.getFields().put(HERE, here);
        FieldData.getFields().put(BEYOND, new FieldInfo(BEYOND));
        ServerHooks.register(hook);
    }

    @After
    public void tearDown() {
        FieldData.getFields().remove(HERE);
        FieldData.getFields().remove(BEYOND);
        ServerHooks.unregister(hook);
    }

    private static Portal portal(int id, PortalType type, int targetMap, String script) {
        return new Portal(id, type, "p" + id, targetMap, "", 0, 0, 0, 0, script, false, false, 0);
    }

    private Portal scripted() {
        Portal p = portal(1, PortalType.PortalScript, GameConstants.NO_MAP_ID, SCRIPT);
        here.addPortal(p);
        return p;
    }

    @Test
    public void aMapIdInTheScriptNameAloneLeadsNowhere() {
        assertEquals(0, PortalFallback.ruleTarget(here, scripted(), SCRIPT));
    }

    @Test
    public void aMapIdInTheScriptNameLeadsThereWhenAPlainPortalDoes() {
        Portal p = scripted();
        here.addPortal(portal(2, PortalType.PortalVisible, BEYOND, ""));
        assertEquals(BEYOND, PortalFallback.ruleTarget(here, p, SCRIPT));
    }

    @Test
    public void aScriptedPortalToThatMapIsNoPlainLink() {
        Portal p = scripted();
        here.addPortal(portal(2, PortalType.PortalScript, BEYOND, "gate" + BEYOND));
        assertEquals(0, PortalFallback.ruleTarget(here, p, SCRIPT));
    }

    @Test
    public void touchPortalsAreLeftAlone() {
        Portal p = portal(1, PortalType.PortalCollisionScript, BEYOND, SCRIPT);
        here.addPortal(p);
        assertEquals(0, PortalFallback.ruleTarget(here, p, SCRIPT));
    }

    @Test
    public void theNoMapIdIsNoTarget() {
        Portal p = portal(1, PortalType.PortalScript, GameConstants.NO_MAP_ID, "goOut");
        assertEquals(0, PortalFallback.ruleTarget(here, p, "goOut"));
    }

    @Test
    public void aMoveOnStillReportsTheMissingScript() {
        here.addPortal(portal(2, PortalType.PortalVisible, BEYOND, ""));
        Field beyond = new Field(BEYOND);
        Field[] warpedTo = new Field[1];
        Char chr = player(beyond, warpedTo);
        assertTrue(PortalFallback.handle(chr, scripted(), SCRIPT));
        assertEquals(beyond, warpedTo[0]);
        assertEquals(List.of("Portal/" + SCRIPT), missing);
    }

    @Test
    public void aPortalWithItsScriptRunsTheScript() {
        Field[] warpedTo = new Field[1];
        Char chr = player(new Field(BEYOND), warpedTo);
        String existing = "inZephi";
        Portal p = portal(1, PortalType.PortalScript, BEYOND, existing);
        assertFalse(PortalFallback.handle(chr, p, existing));
        assertNull(warpedTo[0]);
        assertTrue(missing.isEmpty());
    }

    private Char player(Field beyond, Field[] warpedTo) {
        Field field = new Field(HERE) {
            @Override
            public FieldInfo getInfo() {
                return here;
            }
        };
        Char chr = new Char() {
            @Override
            public Field getField() {
                return field;
            }

            @Override
            public Field getOrCreateFieldByCurrentInstanceType(int fieldID) {
                return fieldID == BEYOND ? beyond : null;
            }

            @Override
            public void warp(Field toField, Portal toPortal) {
                warpedTo[0] = toField;
            }

            @Override
            public ScriptManagerImpl getScriptManager() {
                return new ScriptManagerImpl(this);
            }

            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        return chr;
    }
}
