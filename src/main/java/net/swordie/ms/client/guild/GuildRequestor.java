package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;

import javax.persistence.Column;
import javax.persistence.Transient;
import java.util.Objects;

/**
 * Created on 3/21/2018.
 */
public class GuildRequestor {
    private int id;

    private int charID;
    @Transient
    private Char chr;
    private String name;
    private int job;
    private int level;
    @Column(name = "loggedIn")
    private boolean online;
    private String introduction;

    public GuildRequestor() {
    }

    public GuildRequestor(Guild guild, Char chr, String introduction) {
        this.chr = chr;
        this.introduction = introduction;
        updateInfoFromChar(chr);
    }

    public void updateInfoFromChar(Char chr) {
        setName(chr.getName());
        setCharID(chr.getId());
        setJob(chr.getJob());
        setLevel(chr.getLevel());
        setOnline(chr.isOnline());
    }

    public Char getChr() {
        return chr;
    }

    public void setChr(Char chr) {
        this.chr = chr;
    }

    /** 272 0x1408d1670: the asking account's group, as GuildMember: one character, the main one. */
    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(getCharID());
        outPacket.encodeString(getIntroduction() == null ? "" : getIntroduction());
        outPacket.encodeInt(GuildMember.CHARACTERS_PER_MEMBER);
        outPacket.encodeInt(getCharID());
        outPacket.encodeByte(true);
        outPacket.encodeInt(getCharID());
        outPacket.encodeString(getName());
        outPacket.encodeInt(getJob());
        outPacket.encodeInt(getLevel());
        outPacket.encodeByte(isOnline());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GuildRequestor that = (GuildRequestor) o;
        return charID == that.charID;
    }

    @Override
    public int hashCode() {
        return Objects.hash(charID);
    }

    public int getCharID() {
        return charID;
    }

    public void setCharID(int charID) {
        this.charID = charID;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getJob() {
        return job;
    }

    public void setJob(int job) {
        this.job = job;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public boolean isOnline() {
        return online;
    }

    public String getIntroduction() {
        return introduction;
    }

    public void setIntroduction(String introduction) {
        this.introduction = introduction;
    }
}

