package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.FamiliarData;
import java.util.*;

/** Explicit Heroic opt-in. Presets and Interactive worlds retain the convenience profile. */
public final class FamiliarPolicy {
    private FamiliarPolicy() {}
    public static boolean officialLike(Char chr) {
        return chr != null && chr.getWorld() != null && chr.getWorld().isReboot()
                && ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE);
    }
    /** The Summon Gauge drains while familiars are out, as on GMS; with the setting off it stays full. */
    public static boolean gaugeDrains(Char chr) {
        return officialLike(chr) || localGauge(chr);
    }
    /** Worlds without official-like familiars keep the draining gauge in memory and save it with the character. */
    public static boolean localGauge(Char chr) {
        return chr != null && chr.getWorld() != null && !officialLike(chr)
                && ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.FAMILIAR_SUMMON_GAUGE);
    }
    public static int experienceRequired(int level) {
        return switch (level) {
            case 1 -> 300; case 2 -> 600; case 3 -> 1200; case 4 -> 2400;
            case 5 -> 2600; case 6 -> 2800;
            default -> throw new IllegalArgumentException("Unsupported familiar EXP level");
        };
    }
    public static int summonSlots(Char chr) {
        if (!officialLike(chr)) return 3;
        var qm=chr.getQuestManager();
        if (qm.hasQuestCompleted(64996)) return 3;
        var first=qm.getQuestById(65456);
        // The old convenience profile used Started/famimax=1 for the second slot.
        if (qm.hasQuestCompleted(65456) || first!=null && first.getIntProperty("famimax")>0) return 2;
        return 1;
    }
    public static int completedBadges(Char chr) {
        return (int)FamiliarData.getBadgeIds().stream().filter(chr.getFamiliarCodexManager()::isBadgeComplete).count();
    }
    public static void projectBadgeEligibility(Char chr) {
        if(!officialLike(chr))return;
        int count=completedBadges(chr);var q=chr.getQuestManager().getOrCreateQuestById(506004);
        q.setProperty("slot2",count>=1?1:0);q.setProperty("slot3",count>=10?1:0);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }
    public static int[] filterSetup(Char chr,int[] selected) {
        int[] filtered=new int[3];Set<Integer> seen=new HashSet<>();
        int slots=summonSlots(chr);
        for(int i=0;selected!=null && i<Math.min(slots,selected.length);i++) {
            int id=selected[i];
            if(id>0 && chr.getFamiliarByID(id)!=null && seen.add(id)) filtered[i]=id;
        }
        return filtered;
    }
    /** The caller is Mob.die's once-only server death path, not a client attack flag. */
    public static void onKill(Char chr,net.swordie.ms.life.mob.Mob mob) {
        if(!officialLike(chr) || mob==null || !mob.isDead() || mob.getField()==null || mob.getField()!=chr.getField())return;
        CharacterMutation.LOCK.lock();
        try {
            if(CharacterMutation.isQuarantined(chr))return;
            var fcm=chr.getFamiliarCodexManager();if(fcm==null || !fcm.isFamiliarsSummoned() || fcm.getSummonGauge()<=0)return;
            for(var f:fcm.getActiveFamiliarsToSummon())if(!f.isMaxLv() && f.getField()==chr.getField()) {
                f.incLvExp(1);
                if(!f.doLevelUp(chr))chr.write(UserLocal.familiarAddResult(f,FamiliarModifiedMask.LvMaxExp.getVal()));
                else if(fcm.hasGaugeSession())FamiliarGauge.pulse(chr);
            }
        }finally{CharacterMutation.LOCK.unlock();}
    }
}
