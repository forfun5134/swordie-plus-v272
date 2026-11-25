package net.swordie.ms.handlers.item;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** Zero wears its own cash outfit on Beta (1500-1513, female) beside Alpha's (male). */
public class ZeroBetaCashEquipTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int ZERO = 10112;
    private static final int ALPHA_OVERALL = 1050999;
    private static final int BETA_OVERALL = 1051944;
    private static final int ALPHA_TOP = 1040999;
    private static final int BETA_TOP = 1041999;
    private static final int BETA_BOTTOM = 1061999;

    private final Map<Integer, EquipItemInfo> previous = new HashMap<>();
    private final List<String> offenses = new ArrayList<>();

    @Before
    public void setUp() {
        for (int id : new int[]{ALPHA_OVERALL, BETA_OVERALL, ALPHA_TOP, BETA_TOP, BETA_BOTTOM}) {
            EquipItemInfo info = new EquipItemInfo();
            info.setItemId(id);
            info.setCash(true);
            previous.put(id, ItemData.equips.put(id, info));
        }
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    @After
    public void tearDown() {
        previous.forEach((id, info) -> {
            if (info == null) {
                ItemData.equips.remove(id);
            } else {
                ItemData.equips.put(id, info);
            }
        });
    }

    private Char chr(int job, int gender) {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public Union getUnion() {
                return null;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        AvatarLook alpha = new AvatarLook(true);
        alpha.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(alpha);
        AvatarLook beta = new AvatarLook(true);
        beta.setEarStyle(EarStyle.Normal);
        beta.setGender(1);
        beta.setZeroBetaLook(true);
        chr.getAvatarData().setZeroAvatarLook(beta);
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(105);
        chr.setUser(new User());
        chr.getUser().setOffenseManager(new OffenseManager(true) {
            @Override
            public void addOffense(String msg) {
                offenses.add(msg);
            }
        });
        chr.setAccount(new Account(205, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(job);
        chr.getAvatarData().getCharacterStat().setGender(gender);
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return chr;
    }

    private static Equip bagged(Char chr, int itemId, int slot) {
        Equip e = new Equip();
        e.setItemId(itemId);
        e.setQuantity(1);
        e.setType(Item.Type.EQUIP);
        e.setCash(true);
        e.setBagIndex(slot);
        e.setInvType(InvType.DEC);
        chr.getDecInventory().addItem(e);
        return e;
    }

    private static Equip wear(Char chr, int itemId, int bag, BodyPart slot) {
        Equip e = bagged(chr, itemId, bag);
        InventoryHandler.moveSlot(chr, InvType.DEC, (short) bag, (short) -slot.getVal(), 1);
        return e;
    }

    @Test
    public void betaWearsACashOverallWhileAlphaWearsAnother() {
        for (int gender : new int[]{2, 0}) {
            Char chr = chr(ZERO, gender);
            Equip alpha = wear(chr, ALPHA_OVERALL, 1, BodyPart.CPBTop);
            Equip beta = wear(chr, BETA_OVERALL, 2, BodyPart.ZeroOverall);

            assertSame(alpha, chr.getEquippedInventory().getItemBySlot(BodyPart.CPBTop.getVal()));
            assertSame(beta, chr.getEquippedInventory().getItemBySlot(BodyPart.ZeroOverall.getVal()));
            assertTrue(chr.getAvatarData().getZeroAvatarLook().getHairEquips().contains(BETA_OVERALL));
            assertFalse(chr.getAvatarData().getAvatarLook().getHairEquips().contains(BETA_OVERALL));
            assertTrue(chr.getAvatarData().getAvatarLook().getHairEquips().contains(ALPHA_OVERALL));
        }
    }

    @Test
    public void betaWearsACashTopWhileAlphaWearsAnother() {
        Char chr = chr(ZERO, 0);
        wear(chr, ALPHA_TOP, 1, BodyPart.CPBTop);
        Equip beta = wear(chr, BETA_TOP, 2, BodyPart.ZeroTop);

        assertSame(beta, chr.getEquippedInventory().getItemBySlot(BodyPart.ZeroTop.getVal()));
        assertTrue(chr.getAvatarData().getZeroAvatarLook().getHairEquips().contains(BETA_TOP));
    }

    @Test
    public void eachFormKeepsToItsOwnGender() {
        Char chr = chr(ZERO, 2);
        Equip male = wear(chr, ALPHA_TOP, 1, BodyPart.ZeroTop);
        Equip female = wear(chr, BETA_TOP, 2, BodyPart.CPBTop);

        assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.ZeroTop.getVal()));
        assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.CPBTop.getVal()));
        assertSame(male, chr.getDecInventory().getItemBySlot(1));
        assertSame(female, chr.getDecInventory().getItemBySlot(2));
    }

    @Test
    public void anOverallOnBetaTakesOffBetasBottom() {
        Char chr = chr(ZERO, 2);
        chr.setField(new Field(100000000));
        Equip skirt = wear(chr, BETA_BOTTOM, 1, BodyPart.ZeroBottom);
        assertSame(skirt, chr.getEquippedInventory().getItemBySlot(BodyPart.ZeroBottom.getVal()));

        wear(chr, BETA_OVERALL, 2, BodyPart.ZeroOverall);

        assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.ZeroBottom.getVal()));
        assertSame(skirt, chr.getDecInventory().getItemBySlot(skirt.getBagIndex()));
    }

    @Test
    public void onlyZeroHasBetasSlots() {
        Char chr = chr(212, 1);
        Equip overall = wear(chr, BETA_OVERALL, 1, BodyPart.ZeroOverall);

        assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.ZeroOverall.getVal()));
        assertSame(overall, chr.getDecInventory().getItemBySlot(1));
        assertEquals(List.of("Invalid position to equip 1051944! Possible: [5, 105, 1203, 1307], got -1505."), offenses);
    }
}
