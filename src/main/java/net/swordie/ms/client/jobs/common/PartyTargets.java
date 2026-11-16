package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.util.Rect;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Who a party skill reaches. Both lists hold the caster and can be changed by the caller. */
public final class PartyTargets {

    private PartyTargets() {
    }

    /** the party members on the caster's map, or the caster alone when solo */
    public static List<Char> inField(Char chr) {
        Party party = chr.getParty();
        if (party == null) {
            List<Char> self = new ArrayList<>();
            self.add(chr);
            return self;
        }
        return party.getPartyMembersInField(chr);
    }

    /** the party members on the map standing inside rect (already placed); solo, the caster alone */
    public static List<Char> inRect(Char chr, Rect rect) {
        if (chr.getParty() == null) {
            return inField(chr);
        }
        return inField(chr).stream().filter(c -> rect.hasPositionInside(c.getPosition()))
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
