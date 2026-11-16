package net.swordie.ms.client.character.info;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.field.WillFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.boss.will.WillInfection;
import net.swordie.ms.world.field.Field;

public class BossInfo {

    private static final int MOONLIGHT_MAX = 100;

    private final Char chr;

    // Will
    private int moonlight; // max = 100
    private long nextPossibleMoonlight;
    private long willPotionUseTime;
    private long webCleanseUntil;
    private int webCleanses;
    private Field moonlightField;
    private WillInfection willInfection;

    public BossInfo(Char chr) {
        this.chr = chr;
    }

    public int getMoonlight() {
        return moonlight;
    }

    public void setMoonlight(int moonlight) {
        this.moonlight = moonlight;
    }

    public long getNextPossibleMoonlight() {
        return nextPossibleMoonlight;
    }

    public void setNextPossibleMoonlight(long nextPossibleMoonlight) {
        this.nextPossibleMoonlight = nextPossibleMoonlight;
    }

    public void setMoonlightCooldown(int cooldownMs) {
        setNextPossibleMoonlight(System.currentTimeMillis() + cooldownMs);
        chr.write(WillFieldPacket.moonlightCooldown(cooldownMs));
    }

    public boolean canUseMoonlight(int phase) {
        return getNextPossibleMoonlight() <= System.currentTimeMillis() && getMoonlight() >= BossConstants.willMoonlightCost(phase);
    }

    public void addMoonlight(int amount) {
        setMoonlight(getMoonlight() + amount);
        if (getMoonlight() > MOONLIGHT_MAX) {
            setMoonlight(MOONLIGHT_MAX);
            // activate the button?
        } else if (getMoonlight() < 0) {
            setMoonlight(0);
        }

        chr.write(WillFieldPacket.moonlightStatus(getMoonlight()));
    }

    public boolean isMoonlightFor(Field field) {
        return moonlightField == field;
    }

    public void startMoonlight(Field field) {
        moonlightField = field;
        setMoonlight(0);
        setNextPossibleMoonlight(0);
    }

    public void reset() {
        setMoonlight(0);
        setNextPossibleMoonlight(0);
    }

    public boolean hasWebCleanse() {
        return webCleanses > 0 && System.currentTimeMillis() <= webCleanseUntil;
    }

    public void useWebCleanse() {
        webCleanses--;
    }

    public void onMoonlightUse(int phase) {
        webCleanseUntil = System.currentTimeMillis() + BossConstants.WILL_WEB_CLEANSE_WINDOW_MS;
        webCleanses = BossConstants.WILL_WEB_CLEANSES_PER_USE;
        addMoonlight(-BossConstants.willMoonlightCost(phase));
        int cooldownMs = BossConstants.willMoonlightCooldownMs(phase);
        if (cooldownMs > 0) {
            setMoonlightCooldown(cooldownMs);
        }
    }

    public void setWillPotionUseTime(long willPotionUseTime) {
        this.willPotionUseTime = willPotionUseTime;
    }

    public long getWillPotionUseTime() {
        return willPotionUseTime;
    }

    public WillInfection getWillInfection() {
        return willInfection;
    }

    public void setWillInfection(WillInfection willInfection) {
        this.willInfection = willInfection;
    }
}
