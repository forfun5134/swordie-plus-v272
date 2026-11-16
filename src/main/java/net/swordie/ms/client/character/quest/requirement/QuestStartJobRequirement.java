package net.swordie.ms.client.character.quest.requirement;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.loaders.DatSerializable;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.HashSet;
import java.util.Set;

/**
 * Created on 3/2/2018.
 */
public class QuestStartJobRequirement implements QuestStartRequirement {
    private Set<Short> jobReq;
    private boolean excluded;

    public QuestStartJobRequirement() {
        this.jobReq = new HashSet<>();
    }

    public Set<Short> getJobReq() {
        return jobReq;
    }

    public void addJobReq(short job) {
        getJobReq().add(job);
    }

    /** @return whether the listed jobs are the ones that can't take the quest (Quest.wz editByBlacklist) */
    public boolean isExcluded() {
        return excluded;
    }

    public void setExcluded(boolean excluded) {
        this.excluded = excluded;
    }

    @Override
    public boolean hasRequirements(Char chr) {
        if (excluded) {
            return !getJobReq().contains(chr.getJob());
        }
        // the 6th job quests (38601+) list each class's job id + 1: the character after its 5th job
        return getJobReq().contains(chr.getJob()) || (getJobReq().contains((short) (chr.getJob() + 1))
                && chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST));
    }

    @Override
    public void write(RandomAccessFile dos) throws IOException {
        dos.writeShort(getJobReq().size());
        for(short s : getJobReq()) {
            dos.writeShort(s);
        }
        dos.writeBoolean(excluded);
    }

    @Override
    public DatSerializable load(RandomAccessFile dis) throws IOException {
        QuestStartJobRequirement qsjr = new QuestStartJobRequirement();
        short size = dis.readShort();
        for (int i = 0; i < size; i++) {
            qsjr.addJobReq(dis.readShort());
        }
        qsjr.setExcluded(dis.readBoolean());
        return qsjr;
    }
}
