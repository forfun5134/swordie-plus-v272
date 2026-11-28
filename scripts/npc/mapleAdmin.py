# Maple Administrator (9010000), in most towns. He opens the server's menu (the same as @menu): travel, shops, bosses,
# guides and more, and shows the onboarding checklist and the next steps for new players. For a Zero taking part in
# Item Burning Plus he also applies the Ignitia set effect to the Lazuli and Lapis, and restores it after a scroll.
# While a run holds the 8-stage Item Burning Plus he signs a character up for it and opens its window.
from net.swordie.ms.client.character import MenuModule
from net.swordie.ms.client.character.events import IgnitiaEffects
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
    ignitia = sm.zeroIgnitiaOffer()
    burning = sm.canJoinItemBurning()
    burningWindow = not burning and sm.hasItemBurningWindow()
    text = "Hi #h0#! How can I help?\r\n\r\n" \
           "#L0##bOpen the menu#k#l\r\n"
    if suggest:
        text += "#L1##bWhat should I do next?#k#l\r\n"
    text += "#L2##bOnboarding checklist#k  ({}/{})#l".format(done, total)
    if sixth:
        text += "\r\n#L3##b[6th Job] The Barrier Between Worlds#k#l"
    if ignitia == IgnitiaEffects.ZeroOffer.APPLY:
        text += "\r\n#L5##b[Item Burning] Apply Ignitia to Lazuli and Lapis#k#l"
    elif ignitia == IgnitiaEffects.ZeroOffer.RESTORE:
        text += "\r\n#L6##b[Item Burning] Restore the Ignitia set effect#k#l"
    if burning:
        text += "\r\n#L7##b[Item Burning] Take part in Item Burning Plus#k#l"
    elif burningWindow:
        text += "\r\n#L8##b[Item Burning] Open the Item Burning Plus window#k#l"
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
    elif sel == 5 and ignitia == IgnitiaEffects.ZeroOffer.APPLY:
        if sm.sendAskYesNo("Use one #bChallenger Key#k to apply the #bIgnitia#k set effect to your Lazuli and Lapis?"):
            why = sm.applyZeroIgnitia()
            if why:
                sm.sendSayOkay(why)
    elif sel == 6 and ignitia == IgnitiaEffects.ZeroOffer.RESTORE:
        sm.restoreIgnitia()
        sm.sendSayOkay("Your Lazuli and Lapis carry the #bIgnitia#k set effect again.")
    elif sel == 7 and burning:
        if sm.sendAskYesNo("Take part in #bItem Burning Plus#k with this character? One character of your login can take part in each event."):
            why = sm.joinItemBurning()
            if why:
                sm.sendSayOkay(why)
            else:
                sm.sendSayOkay("Open the #bItem Burning Box#k in your Use tab to get your Challenger equipment.")
    elif sel == 8 and burningWindow:
        sm.openItemBurningWindow()
if not castleStarted:
    sm.dispose()
