# Trait Boost Potion (execfile'd by each potion script)
from net.swordie.ms.enums import Stat

MAPLE_ADMINISTRATOR = 9010000
TRAIT_EXP = 11040
TRAITS = {1: (Stat.charismaEXP, "Ambition"), 2: (Stat.senseEXP, "Empathy"), 3: (Stat.insightEXP, "Insight"),
          4: (Stat.willEXP, "Willpower"), 5: (Stat.craftEXP, "Diligence"), 6: (Stat.charmEXP, "Charm")}

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
choice = sm.sendNext("Select the Trait you want to develop!\r\n"
                     "#b#L1# Ambition   #kIncreases Enemy DEF Ignored, reduces death penalty duration#l\r\n"
                     "#b#L2#Empathy   #kIncreases Max MP / Buff Duration#l\r\n"
                     "#b#L3#Insight   #kIncreases Elemental Resistance ignored / Perception Rank#l\r\n"
                     "#b#L4#Willpower   #kIncreases Max HP / DEF / Status Resistance#l\r\n"
                     "#b#L5#Diligence   #kIncreases Scroll Success / Double Mastery Chance#l\r\n"
                     "#b#L6#Charm   #kUnlocks access to additional expressions#l")
if choice in TRAITS and sm.hasItem(parentID):
    stat, name = TRAITS[choice]
    chr.addTraitExp(stat, TRAIT_EXP, False)
    sm.consumeItem(parentID)
    sm.systemMessage("%s Improved (+%s)" % (name, "{:,}".format(TRAIT_EXP)))
