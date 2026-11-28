package net.swordie.ms.client.character.items;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Every weapon's attack speed and movement Speed in Character.wz reach the item data, and Speed leaves in the equip packet
 * under bit 10 (the tooltip's "Speed +19" on the Arcane Umbra and Genesis weapons).
 */
public class WeaponSpeedDataTest {

    private static final Pattern ATTACK_SPEED = Pattern.compile("<int name=\"attackSpeed\" value=\"(-?[0-9]+)\"");
    private static final Pattern INC_SPEED = Pattern.compile("<int name=\"incSpeed\" value=\"(-?[0-9]+)\"");

    private static String infoOf(Path file) throws Exception {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static int first(Pattern p, String text) {
        Matcher m = p.matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    @Test
    public void everyWeaponKeepsItsWzAttackSpeedAndSpeed() throws Exception {
        GameDataAssume.wz();
        org.junit.Assume.assumeTrue("no equips.dat in " + ServerConstants.DAT_DIR, Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "equips.dat")));
        Path dir = Path.of(ServerConstants.WZ_DIR, "Character.wz", "Weapon");
        List<String> bad = new ArrayList<>();
        int speedItems = 0;
        int boostItems = 0;
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                String name = file.getFileName().toString();
                if (!name.endsWith(".img.xml") || !Character.isDigit(name.charAt(0))) {
                    continue;
                }
                int id = Integer.parseInt(name.substring(0, name.indexOf('.')));
                String info = infoOf(file);
                int wzBoost = first(ATTACK_SPEED, info);
                // 1502/1512 are gathering tools: their incSpeed is the gathering speed, not an equip stat
                int wzSpeed = id / 1000 == 1502 || id / 1000 == 1512 ? 0 : first(INC_SPEED, info);
                EquipItemInfo data = ItemData.getEquipInfoById(id);
                if (data == null) {
                    if (wzBoost != 0 || wzSpeed != 0) {
                        bad.add(id + " missing from the item data");
                    }
                    continue;
                }
                if (data.getAttackSpeed() != wzBoost) {
                    bad.add(id + " attackSpeed " + data.getAttackSpeed() + " wz " + wzBoost);
                }
                if (wzSpeed != 0 && data.getiSpeed() != wzSpeed) {
                    bad.add(id + " speed " + data.getiSpeed() + " wz " + wzSpeed);
                }
                if (wzSpeed != 0) {
                    speedItems++;
                    Equip equip = new Equip();
                    equip.setType(Item.Type.EQUIP);
                    equip.setItemId(id);
                    equip.setiSpeed(data.getiSpeed());
                    OutPacket out = new OutPacket();
                    equip.encode(out);
                    ByteBuffer b = ByteBuffer.wrap(out.getData()).order(ByteOrder.LITTLE_ENDIAN);
                    if (b.getInt(19) != (1 << 10) || b.getShort(23) != wzSpeed) {
                        bad.add(id + " packet mask " + Integer.toHexString(b.getInt(19)) + " speed " + b.getShort(23));
                    }
                }
                if (wzBoost != 0) {
                    boostItems++;
                }
            }
        }
        Assert.assertTrue("weapons with Speed: " + speedItems, speedItems > 30);
        Assert.assertTrue("weapons with attack speed: " + boostItems, boostItems > 1000);
        Assert.assertEquals(bad.size() + " mismatches, first: " + bad.stream().limit(60).toList(), 0, bad.size());
    }
}
