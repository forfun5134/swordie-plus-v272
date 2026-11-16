# Maple Administrator (9010000), in most towns. He opens the server's menu (the same as @menu): travel, shops, bosses,
# guides and more, and shows the onboarding checklist and the next steps for new players.
from net.swordie.ms.client.character import MenuModule
from net.swordie.ms.client.character import NewPlayerModule
from net.swordie.ms.handlers.script import QuestHandler
from net.swordie.ms.loaders import QuestData
try:
    from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ
except ImportError:
    SJ = None

GUILD_CASTLE = 66651
castleStarted = False
sm.setSpeakerID(9010000)
if SJ is not None and sm.hasQuestCompleted(SJ.NEW_AGE) and not sm.hasQuestCompleted(SJ.NEW_POWER):
    # [6th Job] A New Power: the 6th job, then the goddess's lesson on the HEXA Matrix
    execfile("scripts/quest/_sixthjob.py")
    sm.startQuest(SJ.NEW_POWER)
    newPowerScene()
    SJ.advance(chr)
    newPowerEffects()
    sm.completeQuest(SJ.NEW_POWER)
    hexaMatrixOffer()
else:
    sixth = SJ is not None and SJ.eligible(chr)
    guild = chr.getGuild()
    castle = (guild is not None and guild.isGuildMaster(chr) and not sm.hasQuest(GUILD_CASTLE)
              and not sm.hasQuestCompleted(GUILD_CASTLE))
    done = NewPlayerModule.getStepsDone(chr)
    total = NewPlayerModule.getStepCount()
    # "What should I do next?" can be switched off by the server (builds without the switch: always on)
    suggest = not hasattr(NewPlayerModule, "isNextHelperOn") or NewPlayerModule.isNextHelperOn(chr)
    text = "Hi #h0#! How can I help?\r\n\r\n" \
           "#L0##bOpen the menu#k#l\r\n"
    if suggest:
        text += "#L1##bWhat should I do next?#k#l\r\n"
    text += "#L2##bOnboarding checklist#k  ({}/{})#l".format(done, total)
    if sixth:
        text += "\r\n#L3##b[6th Job] The Barrier Between Worlds#k#l"
    sel = sm.sendNext(text)
    if sel == 0:
        MenuModule.openAfterMenu(chr, "menu")
    elif sel == 1 and suggest:
        NewPlayerModule.markStep(chr, "menu")
        steps = NewPlayerModule.getNextSteps(chr)
        lines = "#e#bWhat should I do next?#k#n\r\n\r\n"
        for i in range(steps.size()):
            lines += "- " + steps.get(i)[0] + "\r\n"
        if steps.size() == 0:
            lines += "You're all set!\r\n"
        lines += "\r\n#dType @next to go straight to any of these.#k"
        sm.sendSayOkay(lines)
    elif sel == 2:
        sm.sendSayOkay(NewPlayerModule.getChecklistText(chr))
    elif sel == 3 and sixth:
        if sm.sendAskYesNo("The worlds are merging, and an unfamiliar Erda has appeared at the #bBarrier Between Worlds#k. Shall I send you there?"):
            SJ.enter(chr)
    elif sel == 4 and castle:
        sm.dispose(False)
        QuestHandler.openQuestScript(chr, QuestData.getQuestInfoById(GUILD_CASTLE), True, 9010000)
        castleStarted = True
if not castleStarted:
    sm.dispose()
