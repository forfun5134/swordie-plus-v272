package net.swordie.ms.client.character.union;

import java.util.*;

/** One committed world-account revision, including the crystals used to calculate its free AP. */
public record AccountArtifactState(long revision,int level,int exp,int points,int freeAp,
                                  Map<Integer,Integer> missionProgress,Map<Integer,Crystal> crystals,
                                  String weekKey,String attendanceDay,int attendance,int mobCount) {
    public AccountArtifactState {
        missionProgress=Collections.unmodifiableMap(new TreeMap<>(missionProgress));
        crystals=Collections.unmodifiableMap(new TreeMap<>(crystals));
    }
    public record Crystal(int id,int level,List<Integer> skillIds,long expiresAt) {
        public Crystal {skillIds=List.copyOf(skillIds);}
        public Crystal withLevel(int value){return new Crystal(id,value,skillIds,expiresAt);}
        public Crystal withSkills(List<Integer> value){return new Crystal(id,level,value,expiresAt);}
        public Crystal withExpiry(long value){return new Crystal(id,level,skillIds,value);}
    }
}
