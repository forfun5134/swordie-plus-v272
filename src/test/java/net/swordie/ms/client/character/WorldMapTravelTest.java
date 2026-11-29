package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.enums.FieldOption;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.MessageType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.item.ItemHandlerModule;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

public class WorldMapTravelTest {
    @Rule public StandInDatabase db=new StandInDatabase();
    @Test public void rentalAndRockBypassFreeCooldownButExpiryDoesNot() {
        assertEquals(WorldMapTravel.Entitlement.PREMIUM,WorldMapTravel.eligibility(true,false,300_000,0));
        assertEquals(WorldMapTravel.Entitlement.PREMIUM,WorldMapTravel.eligibility(false,true,300_000,0));
        assertEquals(WorldMapTravel.Entitlement.COOLDOWN,WorldMapTravel.eligibility(false,false,300_000,299_999));
        assertEquals(WorldMapTravel.Entitlement.FREE,WorldMapTravel.eligibility(false,false,300_000,300_000));
    }
    @Test public void stageOneRockWorksUntilExpiryWithoutAcceptingLimitedRockFamily() {
        Char chr=WorldTestUtil.player(WorldType.Reboot);
        Item rock=new Item(5040015,1,-1,FileTime.fromEpochMillis(100_000),InvType.CASH,true,Item.Type.ITEM);
        rock.setQuantity(1);chr.getCashInventory().setItems(new ArrayList<>(List.of(rock)));
        assertTrue(WorldMapTravel.hasValidRock(chr,99_999));
        assertFalse(WorldMapTravel.hasValidRock(chr,100_000));
        rock.setDateExpire(FileTime.MAX_TIME());
        assertTrue(WorldMapTravel.hasValidRock(chr,100_000));
        rock.setItemId(5044007);
        assertFalse(WorldMapTravel.hasValidRock(chr,100_000));
    }
    @Test public void verifiedRentalPriceRejectsArbitraryDurations() {
        assertEquals(5_200_000,WorldMapTravel.rentalPrice(1440));
        assertEquals(25_000_000,WorldMapTravel.rentalPrice(10080));
        assertEquals(100_000_000,WorldMapTravel.rentalPrice(44640));
        assertEquals(-1,WorldMapTravel.rentalPrice(-1));
        assertEquals(-1,WorldMapTravel.rentalPrice(Integer.MAX_VALUE));
    }
    @Test public void rentalExtendsRemainingDurationAndRestartsExpiredDuration() {
        assertEquals(86_500_000L,WorldMapTravel.extendedUntil(100_000,0,1440));
        assertEquals(86_600_000L,WorldMapTravel.extendedUntil(100_000,200_000,1440));
    }
    @Test public void everyWorldTypeGetsWorldMapTravel() {
        for(WorldType type:WorldType.values()) {
            Char chr=WorldTestUtil.player(type);chr.setUserId(90002);
            assertTrue(type.name(),WorldMapTravel.owned(chr));
        }
        Char other=WorldTestUtil.player(WorldType.Normal);other.setUserId(90002);
        other.setAccount(new Account(201,other.getWorld().getWorldId().getVal()+1));
        assertFalse(WorldMapTravel.owned(other));
    }
    @Test public void normalWorldRentalIsChargedLikeHeroic() {
        Char chr=WorldTestUtil.player(WorldType.Normal);chr.setUserId(90002);
        chr.getAvatarData().getCharacterStat().setMoney(5_199_999);
        assertEquals(WorldMapTravel.RentalResult.INSUFFICIENT_MESOS,WorldMapTravel.purchaseRental(chr,1440));
        assertEquals(5_199_999,chr.getMoney());
        assertEquals(WorldMapTravel.RentalResult.INVALID_OFFER,WorldMapTravel.purchaseRental(chr,-1));
    }
    private void destinationCheck(WorldType type,long fieldLimit,int quest,boolean allowed) {
        var fromInfo=new FieldInfo(100000000);fromInfo.setTown(true);
        var toInfo=new FieldInfo(100000001);toInfo.setTown(true);
        toInfo.setFieldLimit(fieldLimit);toInfo.setQrLimit(quest);
        var from=new Field(100000000){@Override public net.swordie.ms.loaders.containerclasses.FieldInfo getInfo(){return fromInfo;}};
        var to=new Field(100000001){@Override public net.swordie.ms.loaders.containerclasses.FieldInfo getInfo(){return toInfo;}};
        from.setChannelField(true);to.setChannelField(true);
        Char template=WorldTestUtil.player(type);
        Char chr=new Char(){
            @Override public net.swordie.ms.world.World getWorld(){return template.getWorld();}
            @Override public net.swordie.ms.world.field.Field getOrCreateFieldByCurrentInstanceType(int id){return to;}
        };
        chr.setAvatarData(template.getAvatarData());chr.setAccount(template.getAccount());chr.setField(from);
        chr.setQuestManager(new QuestManager(chr));
        var fields=FieldData.getWorldMapFields();boolean added=!fields.contains(to.getId());
        if(added)fields.add(to.getId());
        try{assertEquals(allowed,ItemHandlerModule.teleportRockDestination(chr,to.getId())!=null);}
        finally{if(added)fields.remove(Integer.valueOf(to.getId()));}
    }
    @Test public void restrictedDestinationCannotBeReachedEvenWhenItIsATown() {
        destinationCheck(WorldType.Reboot,FieldOption.TeleportItemLimit.getVal(),0,false);
    }
    @Test public void questLockedDestinationRemainsLocked() {destinationCheck(WorldType.Reboot,0,37620,false);}
    @Test public void interactiveDestinationPolicyRemainsUnchanged() {destinationCheck(WorldType.Normal,0,37620,true);}
    @Test public void inheritedRentalWireLayoutRemainsStable(){
        var response=new InPacket(UserLocal.hyperRockPriceList(new int[][]{{1440,5200000},{10080,25000000},{44640,100000000}}).getData());
        assertEquals(1587,response.decodeShort());assertEquals(3,response.decodeInt());
        for(int[] row:new int[][]{{1440,5200000},{10080,25000000},{44640,100000000}}){assertEquals(row[0],response.decodeInt());assertEquals(0,response.decodeInt());assertEquals(row[1],response.decodeInt());}
        assertEquals(0,response.getUnreadAmount());
        for(boolean success:new boolean[]{false,true}){
            var result=new InPacket(UserLocal.hyperRockBuyResult(success,success?1440:0).getData());
            assertEquals(1588,result.decodeShort());assertEquals(success?0:1,result.decodeInt());assertEquals(success?1440:0,result.decodeInt());assertEquals(0,result.getUnreadAmount());
        }
    }
    @Test public void travelRecordNamesTheRentalOnlyWhileOneWasBought() {
        // A free move writes only "can", 5 minutes on
        String free=WorldMapTravel.travelRecord(0,0);
        assertTrue(free.startsWith("can="));
        assertFalse(free.contains("time="));
        assertTrue(WorldMapTravel.travelRecord(0,86_400_000).contains(";time="));
    }
    @Test public void moveNoticeNamesTheMapWithoutItsStreet() {
        // MESSAGE 11 "You will be teleported to Nameless Town."
        StringData.getMapStrings().put(450001000,"Arcane River : Nameless Town");
        List<byte[]> sent=new ArrayList<>();
        Char chr=new Char(){@Override public void write(OutPacket p){sent.add(p.getData());}};
        WorldMapTravel.noticeMove(chr,450001000);
        assertEquals(1,sent.size());
        var in=new InPacket(sent.get(0));
        assertEquals(OutHeader.MESSAGE.getValue(),in.decodeShort());
        assertEquals(MessageType.SYSTEM_MESSAGE.getVal(),in.decodeByte());
        assertEquals("You will be teleported to Nameless Town.",in.decodeString());
        assertEquals(0,in.getUnreadAmount());
    }
}
