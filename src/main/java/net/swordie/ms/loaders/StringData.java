package net.swordie.ms.loaders;

import net.swordie.ms.constants.LookIds;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.loaders.containerclasses.SkillStringInfo;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.util.*;

/**
 * Created on 1/11/2018.
 */
public class StringData {
    public static Map<Integer, SkillStringInfo> skillString = new HashMap<>();
    public static Map<Integer, String> itemStrings = new HashMap<>();
    public static Map<Integer, String> itemDescs = new HashMap<>();
    public static Map<Integer, String> hairStrings = new HashMap<>();
    public static Map<Integer, String> faceStrings = new HashMap<>();
    public static Map<Integer, String> mapStrings = new HashMap<>();
    public static Map<Integer, String> mobStrings = new HashMap<>(); // name + health
    public static Map<Integer, String> npcStrings = new HashMap<>();
    public static Map<Integer, String> questStrings = new HashMap<>();

    private static final Logger log = LogManager.getRootLogger();
    private static final String ITEM_DESCS_FILE = "/itemDescs.dat";

    public static Map<Integer, String> getItemStrings() {
        return itemStrings;
    }

    /** @return the item's description as plain text, or an empty string when it has none */
    public static String getItemDesc(int id) {
        return itemDescs.getOrDefault(id, "");
    }

    public static Map<Integer, String> getMapStrings() {
        return mapStrings;
    }

    public static Map<Integer, String> getMobStrings() {
        return mobStrings;
    }

    public static Map<Integer, String> getNpcStrings() {
        return npcStrings;
    }

    public static Map<Integer, String> getQuestStrings() {
        return questStrings;
    }

    public static void loadItemStringsFromWz() {
        log.info("Started loading item strings from wz.");
        long start = System.currentTimeMillis();
        String[] files = new String[]{"Cash", "Consume", "Eqp", "Ins", "Pet", "Etc"};
        WzFile file = new WzFile(ServerConstants.WZ_DIR + "/String.wz");
        for (String fileDir : files) {
            WzObject<?, ?> topNode = file.getChild(fileDir + ".img");

            if (fileDir.equalsIgnoreCase("etc")) {
                WzObject<?, ?> etcNode = topNode.getChild("Etc");
                for (WzObject<?, ?> itemIdNode : etcNode) {
                    readItemString(itemIdNode);
                }
            } else if (fileDir.equalsIgnoreCase("eqp")) {
                WzObject<?, ?> eqpNode = topNode.getChild("Eqp");
                for (WzObject<?, ?> catNode : eqpNode) {
                    for (WzObject<?, ?> itemIdNode : catNode) {
                        readItemString(itemIdNode);
                    }
                }
            } else {
                for (WzObject<?, ?> itemIdNode : topNode) {
                    readItemString(itemIdNode);
                }
            }
        }
        log.info(String.format("Loaded item strings from wz in %dms.", System.currentTimeMillis() - start));
    }

    private static void readItemString(WzObject<?, ?> itemIdNode) {
        int id = Integer.parseInt(itemIdNode.getName());
        WzObject<?, ?> nameNode = itemIdNode.getChild("name");
        if (nameNode == null) {
            return;
        }
        itemStrings.put(id, nameNode.toString().trim()); // some names have stray spaces/newlines
        WzObject<?, ?> descNode = itemIdNode.getChild("desc");
        if (descNode != null) {
            String desc = ItemDescText.plain(descNode.toString());
            if (!desc.isEmpty()) {
                itemDescs.put(id, desc);
            }
        }
    }

    public static void loadSkillStringsFromWz() {
        log.info("Started loading skill strings from wz.");
        long start = System.currentTimeMillis();

        WzFile file = new WzFile(ServerConstants.WZ_DIR + "/String.wz");
        WzObject<?, ?> topNode = file.getChild("Skill.img");
        for (WzObject<?, ?> idNode : topNode) {
            int id = Integer.parseInt(idNode.getName());
            SkillStringInfo ssi = new SkillStringInfo();
            ssi.setName((idNode.getChild("name", "")).toString().trim());
            ssi.setDesc((idNode.getChild("desc", "")).toString());
            WzObject<?, ?> hNode = idNode.getChild("h");
            if (hNode == null) {
                hNode = idNode.getChild("h1", "");
            }
            ssi.setH(hNode.toString());
            skillString.put(id, ssi);
        }
        log.info(String.format("Loaded skill strings in %dms.", System.currentTimeMillis() - start));
    }

    public static void loadMobStringsFromWz() {
        log.info("Started loading mob strings from wz.");
        long start = System.currentTimeMillis();
        WzFile file = new WzFile(ServerConstants.WZ_DIR + "/String.wz");
        WzObject<?, ?> topNode = file.getChild("Mob.img");
        for (WzObject<?, ?> idNode : topNode) {
            int id = Integer.parseInt(idNode.getName());
            getMobStrings().put(id, idNode.getChild("name", "UNK").toString().trim());
        }
        log.info(String.format("Loaded mob strings in %dms.", System.currentTimeMillis() - start));
    }

    public static void loadNpcStringsFromWz() {
        log.info("Started loading npc strings from wz.");
        long start = System.currentTimeMillis();
        WzFile file = new WzFile(ServerConstants.WZ_DIR + "/String.wz");
        WzObject<?, ?> topNode = file.getChild("Npc.img");
        for (WzObject<?, ?> idNode : topNode) {
            int id = Integer.parseInt(idNode.getName());
            getNpcStrings().put(id, idNode.getChild("name", "UNK").toString().trim());
        }
        log.info(String.format("Loaded npc strings in %dms.", System.currentTimeMillis() - start));
    }

    public static void loadMapStringsFromWz() {
        log.info("Started loading map strings from wz.");
        long start = System.currentTimeMillis();
        WzFile file = new WzFile(ServerConstants.WZ_DIR + "/String.wz");
        WzObject<?, ?> topNode = file.getChild("Map.img");
        for (WzObject<?, ?> regionNode : topNode) {
            for (WzObject<?, ?> idNode : regionNode) {
                int id = Integer.parseInt(idNode.getName());
                getMapStrings().put(id, String.format("%s : %s",
                        idNode.getChild("streetName", "UNK").toString().trim(),
                        idNode.getChild("mapName", "UNK").toString().trim()
                ));
            }
        }
        log.info(String.format("Loaded map strings in %dms.", System.currentTimeMillis() - start));
    }

    private static void loadQuestStringsFromWz() {
        log.info("Started loading quest strings from wz.");
        long start = System.currentTimeMillis();

        WzFile file = new WzFile(ServerConstants.WZ_DIR + "/Quest.wz");
        WzObject<?, ?> topNode = file.getChild("QuestInfo.img");

        for (WzObject<?, ?> idNode : topNode) {
            int id = Integer.parseInt(idNode.getName());
            getQuestStrings().put(id, idNode.getChild("name", "UNK").toString().trim());
        }

        log.info(String.format("Loaded quest strings in %dms.", System.currentTimeMillis() - start));

    }

    /** Default NPC dialogue made from the game data, read by ScriptManagerImpl.getNpcDefaultLines. */
    public static final String NPC_DEFAULT_LINES_FILE = ServerConstants.DAT_DIR + "/strings/npc_default_lines.txt";
    private static final java.util.regex.Pattern NPC_DEFAULT_LINE_KEY = java.util.regex.Pattern.compile("d\\d+");

    /**
     * Writes the default dialogue of every NPC (String.wz/Npc.img d0, d1, ... in data order) to
     * {@link #NPC_DEFAULT_LINES_FILE} as "npc id TAB text" lines, line breaks written as \n. Written to a temp file
     * first, so a reader never sees half a file.
     */
    public static void saveNpcDefaultLines() {
        long start = System.currentTimeMillis();
        WzObject<?, ?> topNode = new WzFile(ServerConstants.WZ_DIR + "/String.wz").getChild("Npc.img");
        if (topNode == null) {
            log.error("String.wz/Npc.img not found: no default NPC dialogue written.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("# NPC default dialogue: <npc id><TAB><line>, from String.wz/Npc.img (d0, d1, ...).\n");
        sb.append("# Made from the game data by the server; a real script for an NPC takes priority.\n");
        int count = 0;
        for (WzObject<?, ?> idNode : topNode) {
            int id;
            try {
                id = Integer.parseInt(idNode.getName().trim());
            } catch (NumberFormatException e) {
                continue;
            }
            for (WzObject<?, ?> lineNode : idNode) {
                if (!NPC_DEFAULT_LINE_KEY.matcher(lineNode.getName()).matches()) {
                    continue;
                }
                String text = String.valueOf(lineNode.toString())
                        .replace("\\r\\n", "\\n")
                        .replace("\r\n", "\\n")
                        .replace("\n", "\\n")
                        .replace("\r", "\\n");
                if (text.isBlank()) {
                    continue;
                }
                sb.append(id).append('\t').append(text).append('\n');
                count++;
            }
        }
        File file = new File(NPC_DEFAULT_LINES_FILE);
        File tmp = new File(file.getPath() + ".tmp");
        try {
            java.nio.file.Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
            java.nio.file.Files.writeString(tmp.toPath(), sb, java.nio.charset.StandardCharsets.UTF_8);
            java.nio.file.Files.move(tmp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("Could not write " + file.getPath(), e);
            return;
        }
        log.info(String.format("Wrote %d default NPC lines in %dms.", count, System.currentTimeMillis() - start));
    }

    public static Map<Integer, SkillStringInfo> getSkillString() {
        return skillString;
    }

    public static void generateDatFiles() {
        log.info("Started generating string data.");
        long start = System.currentTimeMillis();
        loadSkillStringsFromWz();
        loadItemStringsFromWz();
        loadMobStringsFromWz();
        loadNpcStringsFromWz();
        loadMapStringsFromWz();
        loadQuestStringsFromWz();
        saveSkillStrings(ServerConstants.DAT_DIR + "/strings");
        saveItemStrings(ServerConstants.DAT_DIR + "/strings");
        saveMobStrings(ServerConstants.DAT_DIR + "/strings");
        saveNpcStrings(ServerConstants.DAT_DIR + "/strings");
        saveMapStrings(ServerConstants.DAT_DIR + "/strings");
        saveQuestStrings(ServerConstants.DAT_DIR + "/strings");
        saveNpcDefaultLines();
        log.info(String.format("Completed generating string data in %dms.", System.currentTimeMillis() - start));
        start = System.currentTimeMillis();
        generateTextFiles();
        log.info(String.format("Completed generating string text files from data in %dms.", System.currentTimeMillis() - start));
    }

    private static void saveQuestStrings(String dir) {
        Util.makeDirIfAbsent(dir);
        File file = new File(dir + "/quests.dat");
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file))) {
            dataOutputStream.writeInt(questStrings.size());
            for (Map.Entry<Integer, String> entry : questStrings.entrySet()) {
                int id = entry.getKey();
                String name = entry.getValue();
                dataOutputStream.writeInt(id);
                dataOutputStream.writeUTF(name);
            }
        } catch (IOException e) {
            log.error("StringData.saveQuestStrings", e);
        }
    }

    private static void saveSkillStrings(String dir) {
        Util.makeDirIfAbsent(dir);
//        String fileDir = dir + "/skills";
//        Util.makeDirIfAbsent(fileDir);
        File file = new File(dir + "/skills.dat");
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file))) {
            dataOutputStream.writeInt(getSkillString().size());
            for (Map.Entry<Integer, SkillStringInfo> entry : getSkillString().entrySet()) {
                int id = entry.getKey();
                SkillStringInfo ssi = entry.getValue();
                dataOutputStream.writeInt(id);
                dataOutputStream.writeUTF(ssi.getName() == null ? "" : ssi.getName());
                dataOutputStream.writeUTF(ssi.getDesc());
                dataOutputStream.writeUTF(ssi.getH());
            }
        } catch (IOException e) {
            log.error("StringData.saveSkillStrings", e);
        }
    }

    public static void loadSkillStrings() {
        long start = System.currentTimeMillis();
        File file = new File(ServerConstants.DAT_DIR + "/strings/skills.dat");
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                int id = dataInputStream.readInt();
                SkillStringInfo ssi = new SkillStringInfo();
                ssi.setName(dataInputStream.readUTF());
                ssi.setDesc(dataInputStream.readUTF());
                ssi.setH(dataInputStream.readUTF());
                getSkillString().put(id, ssi);
            }
        } catch (IOException e) {
            log.error("StringData.loadSkillStrings", e);
        }
        log.info(String.format("Loaded skill strings from data file in %dms.", System.currentTimeMillis() - start));
    }

    private static void saveItemStrings(String dir) {
        Util.makeDirIfAbsent(dir);
        File file = new File(dir + "/items.dat");
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file))) {
            dataOutputStream.writeInt(itemStrings.size());
            for (Map.Entry<Integer, String> entry : itemStrings.entrySet()) {
                int id = entry.getKey();
                String ssi = entry.getValue();
                dataOutputStream.writeInt(id);
                dataOutputStream.writeUTF(ssi);
            }
        } catch (IOException e) {
            log.error("StringData.saveItemStrings", e);
        }
        File descFile = new File(dir + ITEM_DESCS_FILE);
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(descFile))) {
            dataOutputStream.writeInt(itemDescs.size());
            for (Map.Entry<Integer, String> entry : itemDescs.entrySet()) {
                dataOutputStream.writeInt(entry.getKey());
                dataOutputStream.writeUTF(entry.getValue());
            }
        } catch (IOException e) {
            log.error("StringData.saveItemStrings (descriptions)", e);
        }
    }

    private static void loadItemDescs() {
        File file = new File(ServerConstants.DAT_DIR + "/strings" + ITEM_DESCS_FILE);
        if (!file.exists()) {
            log.warn("No item descriptions data file; item searches show no descriptions until the strings are regenerated.");
            return;
        }
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                int id = dataInputStream.readInt();
                itemDescs.put(id, dataInputStream.readUTF());
            }
        } catch (IOException e) {
            log.error("StringData.loadItemDescs", e);
        }
    }

    public static void loadItemStrings() {
        long start = System.currentTimeMillis();
        File file = new File(ServerConstants.DAT_DIR + "/strings/items.dat");
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                int id = dataInputStream.readInt();
                String name = dataInputStream.readUTF();
                itemStrings.put(id, name);
                if (LookIds.isFace(id)) {
                    faceStrings.put(id, name);
                } else if (LookIds.isHair(id)) {
                    hairStrings.put(id, name);
                }
            }
        } catch (IOException e) {
            log.error("StringData.loadItemStrings", e);
        }
        loadItemDescs();
        log.info(String.format("Loaded item strings from data file in %dms.", System.currentTimeMillis() - start));
    }

    public static void loadQuestStrings() {
        long start = System.currentTimeMillis();
        File file = new File(ServerConstants.DAT_DIR + "/strings/quests.dat");
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                int id = dataInputStream.readInt();
                String name = dataInputStream.readUTF();
                questStrings.put(id, name);
            }
        } catch (IOException e) {
            log.error("StringData.loadQuestStrings", e);
        }
        log.info(String.format("Loaded quest strings from data file in %dms.", System.currentTimeMillis() - start));
    }

    private static void saveMobStrings(String dir) {
        Util.makeDirIfAbsent(dir);
        File file = new File(dir + "/mobs.dat");
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file))) {
            dataOutputStream.writeInt(getMobStrings().size());
            for (Map.Entry<Integer, String> entry : getMobStrings().entrySet()) {
                int id = entry.getKey();
                String name = entry.getValue();
                dataOutputStream.writeInt(id);
                dataOutputStream.writeUTF(name);
            }
        } catch (IOException e) {
            log.error("StringData.saveMobStrings", e);
        }
    }

    public static void loadMobStrings() {
        long start = System.currentTimeMillis();
        File file = new File(ServerConstants.DAT_DIR + "/strings/mobs.dat");
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                int id = dataInputStream.readInt();
                String name = dataInputStream.readUTF();
                getMobStrings().put(id, name);
            }
        } catch (IOException e) {
            log.error("StringData.loadMobStrings", e);
        }
        log.info(String.format("Loaded mob strings from data file in %dms.", System.currentTimeMillis() - start));
    }

    private static void saveNpcStrings(String dir) {
        Util.makeDirIfAbsent(dir);
        File file = new File(dir + "/npcs.dat");
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file))) {
            dataOutputStream.writeInt(getNpcStrings().size());
            for (Map.Entry<Integer, String> entry : getNpcStrings().entrySet()) {
                int id = entry.getKey();
                String name = entry.getValue();
                dataOutputStream.writeInt(id);
                dataOutputStream.writeUTF(name);
            }
        } catch (IOException e) {
            log.error("StringData.saveNpcStrings", e);
        }
    }

    public static void loadNpcStrings() {
        long start = System.currentTimeMillis();
        File file = new File(ServerConstants.DAT_DIR + "/strings/npcs.dat");
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                int id = dataInputStream.readInt();
                String name = dataInputStream.readUTF();
                getNpcStrings().put(id, name);
            }
        } catch (IOException e) {
            log.error("StringData.loadNpcStrings", e);
        }
        log.info(String.format("Loaded npc strings from data file in %dms.", System.currentTimeMillis() - start));
    }

    private static void saveMapStrings(String dir) {
        Util.makeDirIfAbsent(dir);
        File file = new File(dir + "/maps.dat");
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file))) {
            dataOutputStream.writeInt(getMapStrings().size());
            for (Map.Entry<Integer, String> entry : getMapStrings().entrySet()) {
                int id = entry.getKey();
                String name = entry.getValue();
                dataOutputStream.writeInt(id);
                dataOutputStream.writeUTF(name);
            }
        } catch (IOException e) {
            log.error("StringData.saveMapStrings", e);
        }
    }

    public static void loadMapStrings() {
        long start = System.currentTimeMillis();
        File file = new File(ServerConstants.DAT_DIR + "/strings/maps.dat");
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                int id = dataInputStream.readInt();
                String name = dataInputStream.readUTF();
                getMapStrings().put(id, name);
            }
        } catch (IOException e) {
            log.error("StringData.loadMapStrings", e);
        }
        log.info(String.format("Loaded item strings from data file in %dms.", System.currentTimeMillis() - start));
    }

    public static void main(String[] args) {
        generateDatFiles();
    }


    public static SkillStringInfo getSkillStringById(int id) {
        return getSkillString().getOrDefault(id, null);
    }

    public static String getItemStringById(int id) {
        return getItemStrings().getOrDefault(id, null);
    }

    public static String getMobStringById(int id) {
        return getMobStrings().getOrDefault(id, null);
    }

    public static String getNpcStringById(int id) {
        return getNpcStrings().getOrDefault(id, null);
    }

    public static String getMapStringById(int id) {
        return getMapStrings().getOrDefault(id, null);
    }

    /** @return a map's own name, without its street ("Victoria Road : Henesys" -> "Henesys"), or null */
    public static String getMapNameById(int id) {
        String name = getMapStringById(id);
        if (name == null) {
            return null;
        }
        int i = name.lastIndexOf(" : ");
        return i >= 0 ? name.substring(i + 3).trim() : name.trim();
    }

    public static String getQuestStringById(int id) {
        return getQuestStrings().getOrDefault(id, null);
    }

    public static Map<Integer, String> getItemStringByName(String query, boolean exact) {
        return searchStringMap(itemStrings, query, exact);
    }

    public static Map<Integer, String> getQuestStringByName(String query) {
        return searchStringMap(questStrings, query, false);
    }

    public static Map<Integer, String> getMobStringByName(String query) {
        return searchStringMap(getMobStrings(), query, false);
    }

    public static Map<Integer, String> getNpcStringByName(String query) {
        return searchStringMap(getNpcStrings(), query, false);
    }

    public static Map<Integer, String> getMapStringByName(String query) {
        return searchStringMap(getMapStrings(), query, false);
    }

    public static Map<Integer, String> getHairStringByName(String query) {
        return searchStringMap(hairStrings, query, false);
    }

    public static Map<Integer, String> getFaceStringByName(String query) {
        return searchStringMap(faceStrings, query, false);
    }

    private static Map<Integer, String> searchStringMap(Map<Integer, String> source, String query, boolean exact) {
        Map<Integer, String> res = new HashMap<>();
        if (source == null) {
            return res;
        }
        if (query == null || query.isEmpty()) {
            return res;
        }
        query = query.toLowerCase();

        for (Map.Entry<Integer, String> entry : source.entrySet()) {
            Integer id = entry.getKey();
            String name = entry.getValue();
            if (id == null || name == null) {
                continue;
            }

            String ssName = name.toLowerCase();
            if (exact && ssName.equals(query)) {
                    res.put(id, name);
            } else if (!exact && ssName.contains(query)) {
                res.put(id, name);
            }
        }
        return res;
    }

    public static Map<Integer, SkillStringInfo> getSkillStringByName(String query) {
        Map<Integer, SkillStringInfo> res = new HashMap<>();
        for (Map.Entry<Integer, SkillStringInfo> entry : StringData.getSkillString().entrySet()) {
            int id = entry.getKey();
            SkillStringInfo ssi = entry.getValue();
            if (ssi.getName() == null) {
                continue;
            }
            String ssName = ssi.getName().toLowerCase();
            if (ssName.contains(query)) {
                res.put(id, ssi);
            }
        }
        return res;
    }

    public static void load() {
        loadItemStrings();
        loadSkillStrings();
        loadMobStrings();
        loadNpcStrings();
        loadMapStrings();
        loadQuestStrings();
    }

    public static void generateTextFiles() {
        // big hack, but that's okay
        load();
        StringBuilder sb = new StringBuilder();
        TreeMap<Integer, SkillStringInfo> sortedSkillTree = new TreeMap<>(Comparator.comparingInt(Integer::intValue));
        List<Map<Integer, String>> mapList = new ArrayList<>();
        mapList.add(getMobStrings());
        mapList.add(getNpcStrings());
        mapList.add(getMapStrings());
        String[] names = new String[]{"Mob", "Npc", "Map"};
        sortedSkillTree.putAll(getSkillString());
        for (Map.Entry<Integer, SkillStringInfo> entry : sortedSkillTree.entrySet()) {
            sb.append(entry.getKey()).append(" - ").append(entry.getValue().getName()).append("\r\n");
        }
        try (PrintWriter pw = new PrintWriter(new FileWriter(new File(ServerConstants.RESOURCES_DIR + "/Skill.txt")))) {
            pw.println(sb.toString());
        } catch (IOException e) {
            log.error("StringData.generateTextFiles", e);
        }
        TreeMap<Integer, String> sortedTree = new TreeMap<>(Comparator.comparingInt(Integer::intValue));
        int i = 0;
        for (Map<Integer, String> map : mapList) {
            sb = new StringBuilder();
            sortedTree.clear();
            sortedTree.putAll(map);
            String fileName = names[i++] + ".txt";
            for (Map.Entry<Integer, String> entry : sortedTree.entrySet()) {
                sb.append(entry.getKey()).append(" - ").append(entry.getValue()).append("\r\n");
            }
            try (PrintWriter pw = new PrintWriter(new FileWriter(new File(ServerConstants.RESOURCES_DIR + "/" + fileName)))) {
                pw.println(sb.toString());
            } catch (IOException e) {
                log.error("StringData.generateTextFiles", e);
            }
        }
        names = new String[]{"Eqp", "Use", "Ins", "Etc", "Cash"};
        mapList.clear();
        for (int j = 0; j < names.length; j++) {
            mapList.add(new TreeMap<>(Comparator.comparingInt(Integer::intValue)));
        }
        for (Map.Entry<Integer, String> entry : itemStrings.entrySet()) {
            // put them into buckets, one bucket per item category
            mapList.get(Math.max(0, entry.getKey() / 1000000 - 1)).put(entry.getKey(), entry.getValue()); // hardcode-ok
        }
        i = 0;
        for (Map<Integer, String> map : mapList) {
            sb = new StringBuilder();
            String fileName = names[i++] + ".txt";
            for (Map.Entry<Integer, String> entry : map.entrySet()) {
                sb.append(entry.getKey()).append(" - ").append(entry.getValue()).append("\r\n");
            }
            try (PrintWriter pw = new PrintWriter(new FileWriter(new File(ServerConstants.RESOURCES_DIR + "/" + fileName)))) {
                pw.println(sb.toString());
            } catch (IOException e) {
                log.error("StringData.generateTextFiles", e);
            }
        }
    }


    // Male
    // 20000 ~ 20999
    // 25000 ~ 25999
    // 50000 ~ 50999

    // Female
    // 21000 ~ 21999
    // 24000 ~ 24999
    // 51000 ~ 51999

    // Unisex / Event
    // 23000 ~ 23999
    // 26000 ~ 26999
    // 27000 ~ 27999
    // 28000 ~ 28999
    public static List<Integer> getFaces(int start, int end) {
        List<Integer> faces = new ArrayList<>();
        for (int i = start; i < end; i++) {
            if (itemStrings.containsKey(i)) {
                faces.add(i);
            }
        }
        return faces;
    }


    // Male
    // 30000 ~ 30999  Henesys
    // 33000 ~ 33999  Kerning
    // 35000 ~ 35999  Orbis
    // 36000 ~ 36999  Ludi
    // 40000 ~ 40999  Edelstein
    // 43000 ~ 43999  MuLung
    // 45000 ~ 45999  Ariant
    // 46000 ~ 46999  Amoria

    // Female
    // 31000 ~ 31999  Henesys
    // 34000 ~ 34999  Kerning
    // 37000 ~ 37999  Orbis
    // 38000 ~ 38999  Ludi
    // 41000 ~ 41999  Edelstein
    // 44000 ~ 44999  MuLung
    // 47000 ~ 47999  Ariant
    // 48000 ~ 48999  Amoria

    // Unisex / Event
    // 32000 ~ 32999  Royal
    // 39000 ~ 39999  Royal
    // 42000 ~ 42999  Royal
    public static List<Integer> getHairs(int start, int end) {
        List<Integer> hairs = new ArrayList<>();
        for (int i = start; i < end; i += 10) {
            if (itemStrings.containsKey(i)) {
                hairs.add(i);
            }
        }
        return hairs;
    }
}
