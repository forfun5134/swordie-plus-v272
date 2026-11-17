package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.life.modules.FamiliarHandlerModule;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class FamiliarExtractTest {

    private static final int TEMPLATE = 100100;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<Integer> sent = new ArrayList<>();

    private Char player() {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket.getHeader());
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.FAMILIAR_POINTS,
                new Quest(QuestConstants.FAMILIAR_POINTS, QuestStatus.Started));
        chr.getFamiliarCodexManager().setFamiliars(new HashSet<>());
        return chr;
    }

    private Familiar familiar(Char chr, int id) {
        Familiar f = new Familiar(TEMPLATE, "", chr, 0);
        f.setId(id);
        chr.addFamiliar(f);
        return f;
    }

    private static InPacket extractRequest(int... ids) {
        OutPacket request = new OutPacket();
        for (int id : ids) {
            request.encodeInt(id);
        }
        return new InPacket(request.getData());
    }

    /** GMS answers an extract with the removed records and the result only; the client adds the points itself. */
    @Test
    public void extractSendsTheRecordsAndTheResultAndKeepsThePoints() {
        Char chr = player();
        var codex = chr.getFamiliarCodexManager();
        codex.setFamPoints(20);
        int gained = familiar(chr, 1).getFamPointsValue() + familiar(chr, 2).getFamPointsValue();
        sent.clear();

        FamiliarHandlerModule.handleFamiliarExtract(chr, 2, extractRequest(1, 2));

        assertEquals(List.of((int) OutHeader.FAMILIAR_ADD_RESULT.getValue(), (int) OutHeader.FAMILIAR_MODIFY_RESULT.getValue()),
                sent);
        assertEquals(20 + gained, codex.getFamPoints());
        assertEquals(0, codex.getFamiliars().size());
    }

    @Test
    public void aFamiliarListedTwiceInOneExtractGivesItsPointsOnce() {
        Char chr = player();
        var codex = chr.getFamiliarCodexManager();
        int gained = familiar(chr, 1).getFamPointsValue();

        FamiliarHandlerModule.handleFamiliarExtract(chr, 3, extractRequest(1, 1, 1));

        assertEquals(gained, codex.getFamPoints());
    }
}
