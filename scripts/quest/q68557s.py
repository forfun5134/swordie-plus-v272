# 68557 [Sengoku Warriors] Athena Pierce's Promise - start
KANNA = 9131016
ATHENA = 9131012
PARAM = 36
BOWMAN_SCHOOL_SCENE = 874010038

def say(speaker, text, first=False):
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.setParam(PARAM)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

say(KANNA, "#face0#I spoke with one of the #rBlack Wing...leaders#k? ", True)
say(KANNA, "#face0#He confirmed a meeting with #rAkechi#k.")
say(ATHENA, "#face1#That is bizarre... Why go to another organization?")
say(KANNA, "#face0#Is it so strange? The #bSengoku Warriors#k are also searching for allies. In #rNobunaga's#k case, he likely seeks to expand his dominion to encompass your land as well.")
say(ATHENA, "#face1#I don't know much about your enemies, but anybody that teams up with the #rBlack Wings#k is a threat to Maple World.")
say(ATHENA, "#face1#I can't just sit by and watch idly while the #rBlack Wings#k gather their strength.")
say(ATHENA, "#face1##b#h0##k, if our enemies are joining forces, it's only right that we combine our power to overcome them.")
say(ATHENA, "#face2#I promise you my support as a citizen of Maple World.")
say(KANNA, "#face0#Thank you. I believe our paths were destined to cross, #bAthena Pierce#k.")
say(KANNA, "#face0#You will find my people to be powerful allies. I swear it. I will send word to the #bSengoku Warriors#k right away.")
say(ATHENA, "#face2#There are many other forces in Maple World fighting against the Black Wings and the Black Mage, as well.")
say(ATHENA, "#face2#The #bCygnus Knights#k of Ereve, the #bResistance#k of Edelstein... You should meet them when you have the chance.")
say(KANNA, "#face0#Understood.")
sm.startQuestNoCheck(parentID)
sm.completeQuest(parentID)
sm.warp(BOWMAN_SCHOOL_SCENE)
sm.dispose()
