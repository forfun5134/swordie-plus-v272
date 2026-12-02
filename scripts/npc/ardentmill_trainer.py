# Shared flow for the five Ardentmill profession masters, as GMS 272.3 has it:
# a menu (explanation / learn); the explanation is one page; learning asks for 5,000 Mesos (yes/no), then the master's
# line, the level-up effect and the skill. A production master turns you away until you know its harvesting skill.
# Not seen on GMS (kept as before): what "no" or too few Mesos does, and picking Learn once you know the profession (level
# up when the Mastery is full, else Gere's shop or the Production window).
from net.swordie.ms.client.character import Professions
from net.swordie.ms.constants import SkillConstants
from net.swordie.ms.enums import UIType

LEARN_COST = Professions.LEARN_COST
MASTERS = {
    9031001: dict(  # Saffron, Herbalism
        menu="Hello. What can I help you with?\r\n\r\n#L0#Hear an explanation about #b#eHerbalism#n.#l\r\n"
             "#L1#Learn #eHerbalism#n.#k#l",
        explain="Herbalism is a skill for collecting herbs from harvesting farms. If you place the herbs collected in an "
                "oil bottle sold by #p9031007# and refine them, they become essential materials for alchemy.",
        ask="To learn #bHerbalism#k, you must pay #b5,000 Mesos#k. You sure you want to learn it?\r\n#b",
        learned="Good, you've successfully learned Herbalism. You can increase your level when your Mastery is full, "
                "so please come again.",
        effect="Effect/OnUserEff.img/professions/equip_product_levelup"),
    9031002: dict(  # Cole, Mining
        menu="Yes, I'm #bCole#k, the Master of Mining. What can I do for you?\r\n\r\n#L0##bHear an explanation about "
             "#eMining#n.#l\r\n#L1#Learn #eMining#n.#k#l",
        explain="Mining is a skill for collecting ores found throughout harvesting farms. If you place the ores "
                "collected in a mold sold by Nack and refine them, they become essential materials for adventuring gear "
                "and alchemy.",
        ask="Do you really want to learn #bMining#k? It'll cost you some money... #b5,000 Mesos#k, to be exact.\r\n#b",
        learned="Okay, them's the basics of Mining. Work on increasing your Mastery, and I'll teach you some new "
                "tricks.",
        effect="Effect/OnUserEff.img/professions/equip_product_levelup"),
    9031003: dict(  # Gere, Smithing
        menu="Yes, I'm #bGere#k, the Master of Smithing. What can I do for you?\r\n#L0#Hear an explanation about "
             "#b#eSmithing#n.#l\r\n#L1#Learn #eSmithing#n.#k#l",
        explain="Smithing is the art of forging the minerals and gems you get from Mining into durable armor and "
                "punishing weapons. I'll show you how to shape these raw materials into equipment you've never seen "
                "before.",
        ask="You want to learn #bSmithing#k? Show me how earnest you are by coughing up some dough!\r\nIt's #b 5,000 "
            "Mesos#k... Are you really ready to do this?\r\n#b",
        learned="To be honest, I didn't think you could learn Smithing. Well, you've only learned the most basic skill "
                "level. If you can manage to increase your Mastery, I can teach you more.",
        missing="How do you plan to learn Smithing if you don't even know the Mining Profession? Seek out #bCole#k, "
                "learn what he has to teach. Then maybe you will be ready.",
        effect="Effect/OnUserEff.img/professions/equip_product_levelup"),
    9031004: dict(  # Intaglio, Accessory Crafting
        menu="I, #bIntaglio#k, am an aficionado of precious jewels. I simply lose track of time as I admire these "
             "sparkling baubles. Hmm! Are you interested in jewels too? You don't seem like you do!\r\n#L0#Hear an "
             "explanation about #b#eAccessory Crafting#n.#l\r\n#L1#Learn #eAccessory Crafting#n.#k#l",
        explain="To learn about Accessory Crafting, you must first start by understanding the beauty of jewels, I could "
                "go on forever, but I'll keep this short...\r\nAccessory Crafting is simple. It's about polishing jewels "
                "and minerals to make them into accessories to bring out their true beauty. Through this process, their "
                "hidden powers are unleashed to make you stronger and more beautiful.",
        ask="Oh, you're ready to learn #bAccessory Crafting#k?\r\nSince you're so cute, I'll give you a discount. "
            "#b5,000 Mesos#k to become my student.\r\n#b",
        learned="Oh! Wonderful! And that's how you do Accessory Crafting. Practice, practice, practice, and when you've "
                "gained enough Mastery, I'll teach you some more.",
        missing="Oh, no. You simply MUST learn Mining from #bCole#k before I can teach you to be a Jeweler. He'll teach "
                "you how to get all the minerals and jewels you need to make shining, glowing accessories.",
        effect="Effect/OnUserEff.img/professions/acc_product_levelup"),
    9031005: dict(  # Ally, Alchemy
        menu="Hello, are you interested in Alchemy?\r\n#L0##bListen to an explanation about #eAlchemy#n.#l\r\n#L1#Learn "
             "#eAlchemy#n.#k#l",
        explain="Alchemy is the skill of making various potions using herb oil. You can make various potions that make "
                "you stronger, or restore HP and MP. You can also make other amazing potions that you've never "
                "experienced before.",
        ask="Do you really want to learn #bAlchemy#k? \r\nYou must pay #b5,000 Mesos#k to learn this Profession. \r\n#b",
        learned="Congratulations! You are now an Alchemist. Brew up some potions to increase your Mastery. When you're "
                "ready, I'll teach you something new.",
        missing="I can teach you Alchemy after you learn Herbalism. If you go to the right, you can learn Herbalism from "
                "#bSaffron#k, the Herbalism Master, who is putting herbs into a pot.",
        effect="Effect/OnUserEff.img/professions/alchemy_levelup"),
}
REQUIRED = {SkillConstants.SMITHING_CRAFT_SKILL: SkillConstants.MINING_SKILL,
            SkillConstants.ACCESSORY_CRAFT_SKILL: SkillConstants.MINING_SKILL,
            SkillConstants.ALCHEMY_CRAFT_SKILL: SkillConstants.HERBALISM_SKILL}

master = MASTERS[npc]
name = SkillConstants.getMakingSkillName(profession)
sm.setSpeakerID(npc)
pick = sm.sendNext(master["menu"])
if pick == 0:
    sm.sendNext(master["explain"])
elif pick == 1:
    level = sm.getMakingSkillLevel(profession)
    needed = REQUIRED.get(profession)
    if level > 0:
        # not seen on GMS: what the master says once you know the profession
        if level < Professions.maxLevel(profession) and sm.isAbleToLevelUpMakingSkill(profession):
            sm.makingSkillLevelUp(profession)
        elif npc == 9031003:
            sm.openShop(9031003)
        else:
            sm.openUI(UIType.MAKING_SKILL)
    elif needed is not None and sm.getMakingSkillLevel(needed) <= 0 and "missing" in master:
        sm.sendSayOkay(master["missing"])
    elif not Professions.canTrain(chr):
        chr.chatMessage("Professions open at Level 100 after the second job advancement and Grant's quest "
                        "\"The Professional\".")
    elif "ask" not in master:
        # a master without learn lines: the outcome goes to chat
        if Professions.learn(chr, profession):
            chr.chatMessage("You learned %s." % name)
    elif sm.sendAskYesNo(master["ask"]):
        if sm.getMesos() < LEARN_COST:
            chr.chatMessage("You don't have enough Mesos.")  # not seen on GMS
        else:
            sm.deductMesos(LEARN_COST)  # GMS: the Mesos go first, then the skill
            if Professions.learn(chr, profession):
                # GMS sends the effect right after the master's line; here before it, as the line waits for a click
                Professions.learnedEffect(chr, master["effect"])
                sm.sendNext(master["learned"])
            else:
                sm.giveMesos(LEARN_COST)
sm.dispose()
