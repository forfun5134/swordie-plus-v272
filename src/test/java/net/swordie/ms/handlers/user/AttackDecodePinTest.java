package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.SkillData;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Real v272 attack requests (the smallest one of each attack kind, skill and target count), decoded by the attack
 * handler: every AttackInfo and MobAttackInfo field and what is left unread, folded into one digest, pinned before
 * handleAttack's decoding was split.
 */
public class AttackDecodePinTest {

    private static final int MAX_DEPTH = 3;

    private static final class Decoded extends RuntimeException {
    }

    private static void dump(StringBuilder out, Object o, int depth) throws IllegalAccessException {
        if (o == null || o instanceof Number || o instanceof Boolean || o instanceof Character || o instanceof String
                || o instanceof Enum<?>) {
            out.append(o);
            return;
        }
        if (o.getClass().isArray()) {
            out.append('[');
            for (int i = 0; i < Array.getLength(o); i++) {
                dump(out, Array.get(o, i), depth);
                out.append(',');
            }
            out.append(']');
            return;
        }
        if (o instanceof Collection<?> c) {
            out.append('[');
            for (Object e : c) {
                dump(out, e, depth);
                out.append(',');
            }
            out.append(']');
            return;
        }
        if (depth >= MAX_DEPTH || !o.getClass().getName().startsWith("net.swordie.ms") || o instanceof Char
                || o instanceof Client) {
            out.append(o.getClass().getSimpleName());
            return;
        }
        out.append('{');
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                f.setAccessible(true);
                out.append(f.getName()).append('=');
                dump(out, f.get(o), depth + 1);
                out.append(' ');
            }
        }
        out.append('}');
    }

    @Test
    public void realAttackRequestsDecodeAsBefore() throws Exception {
        List<String> lines = Files.readAllLines(Path.of("src/test/resources/attack-requests-272.tsv"));
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("ATTACK_PIN_DUMP");
        StringBuilder all = new StringBuilder();
        Char chr = Mockito.mock(Char.class);
        Client client = Mockito.mock(Client.class);
        Char handling = Mockito.mock(Char.class);
        Mockito.when(chr.getClient()).thenReturn(client);
        Mockito.when(client.getChr()).thenReturn(handling);
        Mockito.when(handling.getField()).thenThrow(new Decoded());
        Deque<AttackInfo> fresh = new ArrayDeque<>();
        for (int i = 0; i < 2 * lines.size(); i++) {
            fresh.add(new AttackInfo());
        }
        try (MockedConstruction<AttackInfo> made = Mockito.mockConstruction(AttackInfo.class,
                Mockito.withSettings().defaultAnswer(Answers.CALLS_REAL_METHODS), (mock, context) -> {
                    AttackInfo real = fresh.pop();
                    for (Field f : AttackInfo.class.getDeclaredFields()) {
                        if (!Modifier.isStatic(f.getModifiers())) {
                            f.setAccessible(true);
                            f.set(mock, f.get(real));
                        }
                    }
                })) {
            for (String line : lines) {
                String[] parts = line.split("\t");
                InHeader header = InHeader.valueOf(parts[0]);
                InPacket in = new InPacket(HexFormat.of().parseHex(parts[1]));
                StringBuilder out = new StringBuilder(parts[0]).append(':');
                try {
                    AttackHandler.handleAttack(chr, in, header);
                    out.append("not handed on");
                } catch (Decoded d) {
                    dump(out, made.constructed().get(made.constructed().size() - 1), 0);
                } catch (RuntimeException e) {
                    out.append(e.getClass().getSimpleName());
                }
                out.append(" unread ").append(in.getUnreadAmount()).append('\n');
                digest.update(out.toString().getBytes(StandardCharsets.UTF_8));
                all.append(out);
            }
        }
        if (dumpPath != null) {
            Files.writeString(Path.of(dumpPath), all);
        }
        assertEquals(SkillData.getSkillInfoById(SHOOT_OBJECT_SKILL) != null ? PINNED_WITH_SKILL_DATA : PINNED,
                lines.size() + " " + HexFormat.of().formatHex(digest.digest()));
    }

    private static final String PINNED = "160 ad62b7a4233b2acee9584931f6086613aa5d1205f1401861c3ad963e300f571d";
    /**
     * With skill data the decode also reads the shoot object (id, end point, byte) of the skills whose Skill.wz entry
     * names one (SkillConstants.isShootObj): 80013201 and two HEXA Mo Xuan attacks in these requests.
     */
    private static final String PINNED_WITH_SKILL_DATA = "160 b5e0ab842e191a4045ee87a4f54e8474c1bf227cab67246825a42cbdc7b5d760";
    private static final int SHOOT_OBJECT_SKILL = 80013201;
}
