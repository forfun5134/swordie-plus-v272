package net.swordie.ms.connection.packet;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.modules.CustomTitleModule;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.jobs.jianghu.Lynn;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.events.SunnySunday;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.FieldCustom;
import net.swordie.ms.world.shop.cashshop.CashShop;
import net.swordie.ms.world.shop.cashshop.CashShop.CommodityOverride;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.swordie.ms.client.character.home.Home;

/**
 * Created on 12/14/2017.
 */
public class Stage {

    // sentinel: -1 where the client reads a signed int as "none"
    private static final int NONE = -1;

    // CStage::OnSetField fade-in type (2 = white fade-in)
    private static final byte WHITE_FADE_IN = 2;
    private static final boolean FIELD_FLAG_BEFORE_QUEST_NOTICE = true;


    public static OutPacket setField(Char chr, Field field, int channelId, boolean dev, int oldDriverID,
                                     boolean characterData, boolean usingBuffProtector, byte portal,
                                     boolean setWhiteFadeInOut, int mobStatAdjustRate, FieldCustom fieldCustom,
                                     boolean canNotifyAnnouncedQuest, int stackEventGauge) {
        // v265 layout from the reference tree (Stage.setField there)
        OutPacket outPacket = new OutPacket(OutHeader.SET_FIELD);

        outPacket.encodeFT(FileTime.currentTime());
        outPacket.encodeByte(false);
        outPacket.encodeInt(channelId - 1);
        outPacket.encodeByte(dev);
        outPacket.encodeInt(oldDriverID);

        outPacket.encodeByte(chr.nextFieldKey(characterData));
        outPacket.encodeInt(0); // field type when not characterData; unused
        outPacket.encodeInt(field.getInfo().getWidth());
        outPacket.encodeInt(Math.abs(field.getInfo().getHeight()));
        outPacket.encodeByte(characterData);
        // v271: CharacterData decoder selector (0 = the full decoder 0x1407c9950; else 0x1407c7880, another grammar)
        outPacket.encodeByte(0); // full decoder
        short notifierCheck = 0;
        outPacket.encodeShort(notifierCheck);
        if (notifierCheck > 0) {
            outPacket.encodeString(""); // pBlockReasonIter
            for (int i = 0; i < notifierCheck; i++) {
                outPacket.encodeString(""); // sMsg2
            }
        }

        if (characterData) {
            Random random = new SecureRandom();
            int s1 = random.nextInt();
            int s2 = random.nextInt();
            int s3 = random.nextInt();
            chr.setDamageCalc(new DamageCalc(chr, s1, s2, s3));
            outPacket.encodeInt(s1);
            outPacket.encodeInt(s2);
            outPacket.encodeInt(s3);


            // v271: only the sections whose v271 grammar is known (CharEncoder.encodeV271Minimal); the v265 full
            // encoder doesn't match the v271 client (item quantities, pets, equips, new F88, ...)
            CharEncoder.encodeV271Minimal(chr, outPacket);

            // logout event
            outPacket.encodeByte(true);
            outPacket.encodeByte(false);
            outPacket.encodeFT(FileTime.MIN_TIME());
            outPacket.encodeByte(false); // logout event flag
            outPacket.encodeFT(FileTime.MIN_TIME());
            outPacket.encodeFT(FileTime.MIN_TIME());
            outPacket.encodeInt(NONE); // logout event id
        } else {
            outPacket.encodeByte(usingBuffProtector);
            outPacket.encodeInt(field.getId());
            outPacket.encodeByte(portal);
            outPacket.encodeInt(chr.getAvatarData().getCharacterStat().getHp());
            // the map whose image the field is drawn from, 0 for the field's own (v271: kept at CharacterData +0x2a9,
            // handed to the field's load as +0x30, 0x143455470 loads it in place of the field id's). A Home uses it:
            // field 871200000 (fieldType 500) drawn from its Construction template's map, housingGrid included.
            outPacket.encodeInt(Home.mapImageFor(chr, field));
            outPacket.encodeByte(false); // has position (int x, int y)
        }

        var bool = false;
        outPacket.encodeByte(bool);
        if (bool) {
            // some kind of portal/positional stuff
            outPacket.encodeInt(0); // portal x
            outPacket.encodeInt(0); // portal y
        }

        // the reference tree always sends 2, 0 here (v232: white fade-in, slow fade-in); setWhiteFadeInOut is unmapped
        outPacket.encodeByte(WHITE_FADE_IN);
        outPacket.encodeByte(false);

        outPacket.encodeInt(mobStatAdjustRate);
        boolean hasFieldCustom = fieldCustom != null;
        outPacket.encodeByte(hasFieldCustom);
        if (hasFieldCustom) {
            fieldCustom.encode(outPacket);
        }

        outPacket.encodeByte(false); // is pvp map, deprecated
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(FIELD_FLAG_BEFORE_QUEST_NOTICE);
        outPacket.encodeByte(canNotifyAnnouncedQuest);

        encodeActorBuffer(chr, outPacket, characterData);

        outPacket.encodeByte(JobConstants.isExtendSpJob(chr.getJob()));
        outPacket.encodeLong(0); // extend SP job data
        outPacket.encodeInt(NONE); // extend SP reserved

        stackEventGauge = 0;
        outPacket.encodeByte(stackEventGauge > 0);
        if (stackEventGauge > 0) {
            outPacket.encodeInt(stackEventGauge);
        }

        // start new 199
        if (FieldConstants.isVonbonField(chr.getFieldID())) {
            int size = 0;
            outPacket.encodeByte(size);
            for (int i = 0; i < size; i++) {
                outPacket.encodeString(""); // portals?
            }
        }
        // end new 199

        // CUser::DecodeTextEquipInfo
        int size = 0;
        outPacket.encodeInt(size);
        for (int i = 0; i < size; i++) {
            outPacket.encodeInt(0); // text equip id
            outPacket.encodeString("");
        }
        // FreezeAndHotEventInfo::Decode
        outPacket.encodeByte(0); // nAccountType
        outPacket.encodeInt(0); // nAccountID
        // CUser::DecodeEventBestFriendInfo
        outPacket.encodeInt(0); // dwEventBestFriendAID

        outPacket.encodeByte(true);
        outPacket.encodeInt(NONE); // return map override
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(GameConstants.NO_MAP_ID);
        outPacket.encodeInt(GameConstants.NO_MAP_ID);
        outPacket.encodeString("");

        outPacket.encodeInt(CharEncoder.activeSkinId(chr.getActiveDamageSkin()));
        outPacket.encodeString("");
        outPacket.encodeString("");

        SunnySunday.encodeWindow(outPacket, chr);

        outPacket.encodeInt(0); // nUiOnLogin?
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // GMS: 0 (1 only on a few boss maps)
        outPacket.encodeInt(0); // v271 reads 4 4 1 4 here, then the int list

        outPacket.encodeInt(0); // int list

        CustomTitleModule.encodeCustomTitle(chr, outPacket, FileTime.currentTime()); // GMS: the current time

        return outPacket;
    }

    private static final int EXTRA_SYSTEM_KEY = 1 + new SecureRandom().nextInt(4095);
    static final String USER_CONTROLLER_SETTING = "test.fieldActorStream";

    /**
     * A length-prefixed actor object stream for the user's channel (see {@link ActorPacket}): a Kanna's actors, Lynn's
     * ALynnController, or else the AUserController. GMS carries the AUserController in every map change's SET_FIELD at
     * any level (every v272 GMS), not in the login one, and the guild window's Go to Guild Castle button calls it.
     */
    public static void encodeActorBuffer(Char chr, OutPacket outPacket, boolean characterData) {
        OutPacket buffer = new OutPacket();
        List<Integer> carried = new ArrayList<>();
        if (!Kanna.encodeFieldActorsFor(chr, buffer, characterData)
                && !Lynn.encodeFieldActorsFor(chr, buffer, characterData)
                && !(chr.getJobHandler() instanceof ActorOwner)
                && !characterData
                && ServerSettings.getBoolean(USER_CONTROLLER_SETTING, true)) {
            ActorPacket.encodeUserController(buffer, EXTRA_SYSTEM_KEY, chr.getUserId(), chr.getId(), false);
            carried.add(EXTRA_SYSTEM_KEY);
        }
        if (chr.getJobHandler() instanceof ActorOwner owner) {
            for (int id : owner.carriedActorIds()) {
                carried.add(id);
            }
        }
        outPacket.setActorNote(ActorNote.field(chr.getId(), carried.stream().mapToInt(Integer::intValue).toArray()));
        buffer.encodeInt(0); // end mark
        byte[] data = buffer.getData();
        outPacket.encodeInt(data.length);
        outPacket.encodeArr(data);
    }

    /** The object id of the character's own AUserController, whichever stream carried it. */
    public static int userControllerId(Char chr) {
        if (chr.getJobHandler() instanceof Kanna kanna) {
            return kanna.userControllerId();
        }
        if (chr.getJobHandler() instanceof Lynn lynn) {
            return lynn.userControllerId();
        }
        return EXTRA_SYSTEM_KEY;
    }

    public static OutPacket setAuctionField(Char chr) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_AUCTION_HOUSE_FIELD);

        // v271 (0x144120fe0): B8 time, CharacterData (0x1407c9950 mode 0, as SET_FIELD), nothing else
        outPacket.encodeFT(FileTime.fromDate(LocalDateTime.now()));
        CharEncoder.encodeV271Minimal(chr, outPacket);

        return outPacket;
    }

    private static void encodeLogoutEvent(OutPacket outPacket) {
        int idOrSomething = 0;
        outPacket.encodeInt(idOrSomething);
        if (idOrSomething > 0) {
            for (int i = 0; i < 3; i++) {
                // sub_9896B0 (dead path: documents the client format for a non-zero logout event count)
                outPacket.encodeInt(0); // nEventType
                outPacket.encodeInt(0); // nStartDate
                outPacket.encodeInt(0); // nEndDate
                outPacket.encodeString(""); // sName
                outPacket.encodeInt(0); // field 5
                outPacket.encodeInt(0); // field 6
                outPacket.encodeInt(0); // field 7
                outPacket.encodeInt(0); // field 8
                outPacket.encodeInt(0); // field 9
                outPacket.encodeInt(0); // field 10
                outPacket.encodeInt(0); // field 11
                outPacket.encodeLong(0); // field 12
                outPacket.encodeLong(0); // field 13
                outPacket.encodeLong(0); // field 14
                outPacket.encodeLong(0); // field 15
                outPacket.encodeInt(0); // field 16
                outPacket.encodeInt(0); // field 17
                outPacket.encodeInt(0); // field 18
                outPacket.encodeInt(0); // field 19
                outPacket.encodeShort(0); // field 20
                outPacket.encodeShort(0); // field 21
                outPacket.encodeShort(0); // field 22
                outPacket.encodeShort(0); // field 23
                outPacket.encodeShort(0); // field 24
                outPacket.encodeShort(0); // field 25
                outPacket.encodeInt(0); // field 26
                outPacket.encodeInt(0); // field 27
                outPacket.encodeInt(0); // field 28
                outPacket.encodeString(""); // sDesc
                outPacket.encodeInt(0); // field 30
                outPacket.encodeInt(0); // field 31
                outPacket.encodeInt(0); // field 32
                outPacket.encodeInt(0); // field 33
                outPacket.encodeByte(0); // field 34
                // if(a3 & 1 != 0) -> encode int + str + buf of size 0x18 (24). a3 is 0 when called from setField
                int size = 0;
                outPacket.encodeInt(size);
                for (int j = 0; j < size; j++) {
                    outPacket.encodeInt(0); // sub field 1
                    outPacket.encodeInt(0); // sub field 2
                    outPacket.encodeInt(0); // sub field 3
                    outPacket.encodeInt(0); // sub field 4
                    outPacket.encodeInt(0); // sub field 5
                    outPacket.encodeInt(0); // sub field 6
                    outPacket.encodeInt(0); // sub field 7
                    outPacket.encodeInt(0); // sub field 8
                    outPacket.encodeInt(0); // sub field 9
                }
            }
        }
    }

    public static OutPacket setCashShop(Char chr, CashShop cashShop, List<Integer> offSale) {
        return setCashShop(chr, cashShop, offSale, ChallengerPass.cashShopOverrides(chr));
    }

    public static OutPacket setCashShop(Char chr, CashShop cashShop, List<Integer> offSale,
                                        List<CommodityOverride> overrides) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_CASH_SHOP.getValue());

        // v271 (handler 0x144120c50): B8 time, CharacterData (0x1407c9950 mode 0, as SET_FIELD), CCashShop body
        outPacket.encodeFT(FileTime.currentTime());
        CharEncoder.encodeV271Minimal(chr, outPacket);
        cashShop.encodeV271(outPacket, offSale, overrides);

        return outPacket;
    }
}
