package net.swordie.ms.tools;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.client.character.quest.requirement.QuestStartCompletionRequirement;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.field.Field;

import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Replays the requests of one logged flow through the real handlers and scripts with no server: `FlowHarness spec out`.
 * Spec lines (tab separated): FLOW; SETUP job level fieldId charId; QUEST id status(0-2) [qr value];
 * C2S HEADER hex [settle ms]; a [npc:id] inside the hex stands for the object id of that NPC in the character's field.
 * The output has BEGIN n, INFO n text, STEP n i HEADER, PKT n i SELF|OTHER opcode payload-hex, ERR n i text and END n lines.
 */
public final class FlowHarness {

    private static final String HANDLER_DIR = "src/main/java/net/swordie/ms/handlers";
    private static final String SOURCE_ROOT = "src/main/java/";
    private static final int DEFAULT_SETTLE_MS = 500;
    private static final int MAX_WAIT_MS = 6000;
    private static final int POLL_MS = 25;
    private static final Pattern NPC_TOKEN = Pattern.compile("\\[npc:(\\d+)]");
    private static final Map<InHeader, Method> HANDLERS = new EnumMap<>(InHeader.class);

    private FlowHarness() {
    }

    private static void loadHandlers() throws Exception {
        try (Stream<Path> files = Files.walk(Path.of(HANDLER_DIR))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String rel = Path.of(SOURCE_ROOT).relativize(file).toString().replace('\\', '.').replace('/', '.');
                Class<?> clazz;
                try {
                    clazz = Class.forName(rel.substring(0, rel.length() - ".java".length()));
                } catch (Throwable t) {
                    continue;
                }
                for (Method m : clazz.getMethods()) {
                    Handler h = m.getAnnotation(Handler.class);
                    if (h == null) {
                        continue;
                    }
                    if (h.op() != InHeader.NO) {
                        HANDLERS.put(h.op(), m);
                    }
                    for (InHeader o : h.ops()) {
                        HANDLERS.put(o, m);
                    }
                }
            }
        }
    }

    private static String substitute(String hex, Field field) {
        Matcher m = NPC_TOKEN.matcher(hex);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            int template = Integer.parseInt(m.group(1));
            Integer oid = null;
            for (Life life : field.getLifes().values()) {
                if (life instanceof Npc && life.getTemplateId() == template) {
                    oid = life.getObjectId();
                    break;
                }
            }
            if (oid == null) {
                throw new IllegalStateException("no NPC " + template + " in field " + field.getId());
            }
            m.appendReplacement(sb, HexFormat.of().formatHex(new byte[]{(byte) (int) oid, (byte) (oid >> 8),
                    (byte) (oid >> 16), (byte) (oid >> 24)}));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static void invoke(Method method, Char chr, InHeader header, byte[] request) throws Throwable {
        InPacket in = new InPacket(request);
        try {
            Class<?> first = method.getParameterTypes()[0];
            if (method.getParameterCount() == 3) {
                method.invoke(null, chr, in, header);
            } else if (first == Client.class) {
                method.invoke(null, chr.getClient(), in);
            } else {
                method.invoke(null, chr, in);
            }
        } catch (InvocationTargetException e) {
            throw e.getCause() == null ? e : e.getCause();
        }
    }

    /** packets come from the handler and from script threads: wait until nothing new has arrived for the settle time */
    private static void settle(List<String> sink, int settleMs) throws InterruptedException {
        long start = System.currentTimeMillis();
        int seen = -1;
        long quietSince = start;
        while (System.currentTimeMillis() - start < MAX_WAIT_MS) {
            int now = sink.size();
            if (now != seen) {
                seen = now;
                quietSince = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - quietSince >= settleMs) {
                return;
            }
            Thread.sleep(POLL_MS);
        }
    }

    private static void run(int n, List<String[]> lines, PrintStream out) {
        List<String> sink = new CopyOnWriteArrayList<>();
        out.println("BEGIN\t" + n);
        int step = 0;
        Char chr = null;
        for (String[] f : lines) {
            try {
                switch (f[0]) {
                    case "SETUP" -> {
                        int fieldId = Integer.parseInt(f[3]);
                        chr = CastHarness.newChar(Integer.parseInt(f[4]), Integer.parseInt(f[2]), sink, "SELF");
                        chr.setJob(Integer.parseInt(f[1]));
                        AvatarLook look = new AvatarLook(true);
                        look.setEarStyle(EarStyle.values()[0]);
                        chr.getAvatarData().setAvatarLook(look);
                        for (String lazy : new String[]{"friends", "matrixRecords", "stolenSkills", "chosenSkills", "firstEnterRewards", "ignoredItems"}) {
                            CastHarness.presetLazy(chr, lazy, ConcurrentHashMap.newKeySet());
                        }
                        for (String lazy : new String[]{"funcKeyMap", "macros", "matrixSlots"}) {
                            CastHarness.presetLazy(chr, lazy, new CopyOnWriteArrayList<>());
                        }
                        Channel channel = mock(Channel.class);
                        Map<Integer, Field> fields = new ConcurrentHashMap<>();
                        when(channel.getField(anyInt())).thenAnswer(inv -> fields.computeIfAbsent(inv.getArgument(0), id -> {
                            Field made = FieldData.getFieldCopyById(id, true);
                            if (made != null) {
                                made.setChannelInstance(channel);
                            }
                            return made;
                        }));
                        when(chr.getClient().getChannelInstance()).thenReturn(channel);
                        Field field = channel.getField(fieldId);
                        if (field == null) {
                            throw new IllegalStateException("no field " + fieldId);
                        }
                        chr.setField(field);
                        field.getChars().add(chr);
                        out.println("INFO\t" + n + "\tjob=" + chr.getJob() + " level=" + f[2] + " field=" + fieldId
                                + " npcs=" + field.getLifes().values().stream().filter(l -> l instanceof Npc).count());
                    }
                    case "QUEST" -> {
                        Quest q = new Quest(Integer.parseInt(f[1]), QuestStatus.values()[Integer.parseInt(f[2])]);
                        if (f.length > 3) {
                            q.setQrValue(f[3]);
                        }
                        chr.getQuestManager().addQuest(q);
                    }
                    case "PREREQ" -> {
                        var qi = QuestData.getQuestInfoById(Integer.parseInt(f[1]));
                        var reqs = f[2].equals("end") ? qi.getQuestCompleteRequirements() : qi.getQuestStartRequirements();
                        for (var r : reqs) {
                            if (r instanceof QuestStartCompletionRequirement c && chr.getQuestManager().getQuestById(c.getQuestID()) == null) {
                                chr.getQuestManager().addQuest(new Quest(c.getQuestID(), QuestStatus.values()[c.getQuestStatus()]));
                            }
                        }
                    }
                    case "ITEM" -> {
                        var item = ItemData.getItemDeepCopy(Integer.parseInt(f[1]));
                        item.setQuantity(Integer.parseInt(f[3]));
                        item.setBagIndex(Integer.parseInt(f[2]));
                        chr.addItemToInventory(item.getInvType(), item, true);
                    }
                    case "WARP" -> {
                        step++;
                        sink.clear();
                        out.println("STEP	" + n + "	" + step + "	WARP");
                        chr.warp(Integer.parseInt(f[1]));
                        settle(sink, DEFAULT_SETTLE_MS);
                        for (String line : new ArrayList<>(sink)) {
                            out.println("PKT	" + n + "	" + step + "	" + line);
                        }
                    }
                    case "C2S" -> {
                        step++;
                        sink.clear();
                        out.println("STEP\t" + n + "\t" + step + "\t" + f[1]);
                        Method method = HANDLERS.get(InHeader.valueOf(f[1]));
                        if (method == null) {
                            out.println("ERR\t" + n + "\t" + step + "\tno handler for " + f[1]);
                            continue;
                        }
                        byte[] request = HexFormat.of().parseHex(substitute(f[2], chr.getField()));
                        try {
                            invoke(method, chr, InHeader.valueOf(f[1]), request);
                        } catch (Throwable t) {
                            out.println("ERR\t" + n + "\t" + step + "\t" + t.getClass().getSimpleName() + ": " + t.getMessage()
                                    + " @ " + CastHarness.where(t));
                        }
                        settle(sink, f.length > 3 && !f[3].isBlank() && Integer.parseInt(f[3]) > 0 ? Integer.parseInt(f[3]) : DEFAULT_SETTLE_MS);
                        for (String line : new ArrayList<>(sink)) {
                            out.println("PKT\t" + n + "\t" + step + "\t" + line);
                        }
                    }
                    default -> {
                    }
                }
            } catch (Throwable t) {
                out.println("ERR\t" + n + "\t" + step + "\t" + t.getClass().getSimpleName() + ": " + t.getMessage() + " @ "
                        + CastHarness.where(t));
                if (f[0].equals("SETUP")) {
                    break;
                }
            }
        }
        out.println("END\t" + n);
    }

    public static void main(String[] args) throws Exception {
        List<String> all = Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8);
        loadHandlers();
        var assigner = Item.class.getDeclaredField("idAssigner");
        assigner.setAccessible(true);
        assigner.set(null, mock(IdAssigner.class));
        ScriptManagerImpl.warmUp();
        List<List<String[]>> flows = new ArrayList<>();
        List<String[]> cur = null;
        for (String line : all) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t", -1);
            if (f[0].equals("FLOW")) {
                cur = new ArrayList<>();
                flows.add(cur);
            } else if (cur != null) {
                cur.add(f);
            }
        }
        try (PrintStream out = new PrintStream(Files.newOutputStream(Path.of(args[1])), false, StandardCharsets.UTF_8)) {
            int n = 0;
            for (List<String[]> flow : flows) {
                run(n++, flow, out);
                out.flush();
            }
        }
        System.exit(0);
    }
}
