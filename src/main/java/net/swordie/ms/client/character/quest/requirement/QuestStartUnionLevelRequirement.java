package net.swordie.ms.client.character.quest.requirement;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.loaders.DatSerializable;

import java.io.IOException;
import java.io.RandomAccessFile;

public class QuestStartUnionLevelRequirement implements QuestStartRequirement {

    private int level;

    public QuestStartUnionLevelRequirement(int level) {
        this.level = level;
    }

    public QuestStartUnionLevelRequirement() {

    }

    public int getLevel() {
        return level;
    }

    @Override
    public boolean hasRequirements(Char chr) {
        return meets(chr.getAccount());
    }

    public boolean meets(Account acc) {
        return acc != null && acc.getUnion() != null && acc.getUnion().getUnionLevel() >= level;
    }

    @Override
    public void write(RandomAccessFile dos) throws IOException {
        dos.writeInt(level);
    }

    @Override
    public DatSerializable load(RandomAccessFile dis) throws IOException {
        return new QuestStartUnionLevelRequirement(dis.readInt());
    }
}
