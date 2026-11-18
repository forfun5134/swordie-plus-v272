package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.function.BiConsumer;

import static org.junit.Assert.assertEquals;

/** Real v272 attack requests the decoder used to stop short on, read to the end. */
public class AttackDecodeFixesTest {

    private static final int TRAILING_INT = 4;
    private static final int BULLET_BARRAGE_TARGET = 1110100;
    private static final int BULLET_BARRAGE_HITS = 7;

    private static final class Decoded extends RuntimeException {
    }

    static AttackInfo decode(InHeader header, String hex, int[] unread) throws ReflectiveOperationException {
        return decodeWith((chr, in) -> AttackHandler.handleAttack(chr, in, header), hex, unread);
    }

    private static AttackInfo decodeWith(BiConsumer<Char, InPacket> handler, String hex, int[] unread) {
        Char chr = Mockito.mock(Char.class);
        Client client = Mockito.mock(Client.class);
        Char handling = Mockito.mock(Char.class);
        Mockito.when(chr.getClient()).thenReturn(client);
        Mockito.when(client.getChr()).thenReturn(handling);
        Mockito.when(handling.getField()).thenThrow(new Decoded());
        AttackInfo[] fresh = {new AttackInfo(), new AttackInfo()};
        int[] next = {0};
        InPacket in = new InPacket(HexFormat.of().parseHex(hex));
        try (MockedConstruction<AttackInfo> made = Mockito.mockConstruction(AttackInfo.class,
                Mockito.withSettings().defaultAnswer(Answers.CALLS_REAL_METHODS), (mock, context) -> {
                    AttackInfo real = fresh[next[0]++];
                    for (Field f : AttackInfo.class.getDeclaredFields()) {
                        if (!Modifier.isStatic(f.getModifiers())) {
                            f.setAccessible(true);
                            f.set(mock, f.get(real));
                        }
                    }
                })) {
            try {
                handler.accept(chr, in);
            } catch (Decoded d) {
                unread[0] = in.getUnreadAmount();
                return made.constructed().get(made.constructed().size() - 1);
            }
        }
        throw new AssertionError("the attack was not handed on");
    }

    private static String request(String name) throws IOException {
        return Files.readString(Path.of("src/test/resources/attack-requests-fixes-272.tsv")).lines()
                .filter(l -> l.startsWith(name + "\t")).findFirst().orElseThrow().split("\t")[1];
    }

    @Test
    public void anOriginSkillMeleeRequestWithATypeZeroSkillUseEntry() throws Exception {
        int[] unread = new int[1];
        AttackInfo ai = decode(InHeader.USER_MELEE_ATTACK, request("origin-80003365"), unread);
        assertEquals(80003365, ai.skillId);
        assertEquals(1, ai.mobAttackInfo.size());
        assertEquals(15184664, ai.mobAttackInfo.get(0).mobId);
        assertEquals(8840014, ai.mobAttackInfo.get(0).templateID);
        assertEquals(TRAILING_INT, unread[0]);
    }

    @Test
    public void lethesMagicAttackSentAsAMeleeRequestReadsAsMagic() throws Exception {
        int[] unread = new int[1];
        AttackInfo ai = decode(InHeader.USER_MELEE_ATTACK, request("lethe-edict-rampage-192121007"), unread);
        assertEquals(192121007, ai.skillId);
        assertEquals(InHeader.USER_MAGIC_ATTACK, ai.inHeader);
        assertEquals(OutHeader.REMOTE_MAGIC_ATTACK, ai.attackHeader);
        assertEquals(TRAILING_INT, unread[0]);
    }

    @Test
    public void aBodyAttackReadsItsTargetsAsTheOtherAttacks() throws Exception {
        for (String name : new String[]{"bullet-barrage-body-400051006-one-mob", "bullet-barrage-body-400051006-two-mobs"}) {
            int[] unread = new int[1];
            AttackInfo ai = decodeWith((chr, in) -> AttackHandler.handleBodyAttack(chr.getClient(), in), request(name),
                    unread);
            assertEquals(400051006, ai.skillId);
            assertEquals(ai.mobCount, ai.mobAttackInfo.size());
            for (MobAttackInfo mai : ai.mobAttackInfo) {
                assertEquals(BULLET_BARRAGE_TARGET, mai.templateID);
                assertEquals(BULLET_BARRAGE_HITS, mai.damages.length);
            }
            assertEquals(0, unread[0]);
        }
    }

    @Test
    public void theLevelUpAttackOfABowmanComesAsAMeleeRequestWithItsTargets() throws Exception {
        int[] unread = new int[1];
        AttackInfo ai = decode(InHeader.USER_MELEE_ATTACK, request("levelup-80001770-bowmaster"), unread);
        assertEquals(SkillConstants.LEVEL_UP_DAMAGE_SKILL_ID, ai.skillId);
        assertEquals(InHeader.USER_MELEE_ATTACK, ai.inHeader);
        assertEquals(2, ai.mobAttackInfo.size());
        assertEquals(0, unread[0]);
    }
}
