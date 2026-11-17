package net.swordie.ms.handlers.life.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.familiar.FamiliarCodexManager;
import net.swordie.ms.client.character.familiar.FamiliarModifiedMask;
import net.swordie.ms.client.character.familiar.FamiliarModifiedType;
import net.swordie.ms.client.character.familiar.FamiliarPolicy;
import net.swordie.ms.client.character.familiar.FamiliarProgression;
import net.swordie.ms.connection.ClientText;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.life.Familiar;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Created on 4/24/2020.
 *
 * @author Asura
 */
public class FamiliarHandlerModule {

    private static final Logger log = LogManager.getLogger();

    // Familiar Handler Module
    public static void handleFamiliarExtract(Char chr, int size, InPacket inPacket) {

        List<Familiar> fams = new ArrayList<>();
        int famPoints = 0;
        for (int i = 0; i < size; i++) {
            Familiar f = chr.getFamiliarByID(inPacket.decodeInt());
            if (f != null && !f.isLocked() && !fams.contains(f)) { // a locked familiar stays
                fams.add(f);
                famPoints += f.getFamPointsValue();
            }
        }

        chr.getFamiliarCodexManager().removeFamiliars(fams);
        chr.getFamiliarCodexManager().addExtractedFamPoints(famPoints);
        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Extract, famPoints));
    }

    public static void handleFamiliarFuse(Char chr, int familiarId, InPacket inPacket) { // Fusing points by familiar -> Grade level
        if (FamiliarPolicy.officialLike(chr)) {
            if(inPacket.getUnreadAmount()<1)return;
            int count=Byte.toUnsignedInt(inPacket.decodeByte());
            if(count==0 || count>100 || inPacket.getUnreadAmount()!=count*4){chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Fuse,false));return;}
            long[] donors=new long[count];for(int i=0;i<count;i++)donors[i]=inPacket.decodeInt();
            var result=FamiliarProgression.fuse(chr,familiarId,donors);
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Fuse,result==FamiliarProgression.Result.SUCCESS));return;
        }
        FamiliarCodexManager cfm = chr.getFamiliarCodexManager();
        int size = inPacket.decodeByte();

        Familiar familiar = cfm.getFamiliarByID(familiarId);
        if (familiar == null) {
            return;
        }

        List<Familiar> fams = new ArrayList<>();
        int gradeExp = 0;
        for (int i = 0; i < size; i++) {
            int famId = inPacket.decodeInt(); // Familiar ID
            Familiar f = cfm.getFamiliarByID(famId);
            if (f != null && f != familiar && !f.isLocked()) { // not itself, not a locked one
                fams.add(f);
                gradeExp += f.getFusionValue();
            }
        }
        chr.getFamiliarCodexManager().removeFamiliars(fams);

        familiar.addGradeExp(gradeExp);

        chr.write(UserLocal.familiarAddResult(familiar, FamiliarModifiedMask.GradeExp.getVal()));
        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Fuse, true));
    }

    public static void handleFamiliarUpgrade(Char chr, int familiarId, InPacket inPacket) {
        if (FamiliarPolicy.officialLike(chr)) {
            var result=FamiliarProgression.rank(chr,familiarId);
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Upgrade,result==FamiliarProgression.Result.SUCCESS));return;
        }
        Familiar familiar = chr.getFamiliarByID(familiarId);
        if (familiar == null) { // a familiar that isn't (any longer) in the codex
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Upgrade, false));
            return;
        }

        boolean success = false;
        if (familiar.canGradeUp()) {
            success = familiar.doGradeUp(chr);
        }

        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Upgrade, success));
    }

    public static void handleFamiliarToggleLock(Char chr, int familiarId, InPacket inPacket) {
        Familiar f = chr.getFamiliarByID(familiarId);
        if (f != null) {
            f.setLocked(!f.isLocked());
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.ToggleLock, true));
            chr.write(UserLocal.familiarAddResult(f, FamiliarModifiedMask.Locked.getVal()));
        }
    }

    public static void handleFamiliarRename(Char chr, int familiarId, InPacket inPacket) {
        String name = ClientText.cut(inPacket.decodeString(), Familiar.NAME_BYTES);
        Familiar familiar = chr.getFamiliarByID(familiarId);
        if (familiar == null) { // a result for nothing (a null familiar packet)
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Rename, false));
            return;
        }
        familiar.setName(name);
        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.Rename, true));
        chr.write(UserLocal.familiarAddResult(familiar, FamiliarModifiedMask.Name.getVal()));
    }

    public static void handleFamiliarReleaseOption(Char chr, int familiarId, InPacket inPacket) {
        Familiar f = chr.getFamiliarByID(familiarId);
        if (f != null) {
            f.rerollPotentialLines(chr, ServerFeatures.forCharacter(chr));
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.ReleaseOption, true));
        }
    }


    // Badge Handler Module
    public static void handleBadgeModifyEquippedBadges(Char chr) {

    }
}
