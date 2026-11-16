# 38130 How to Brew the Special Drink - start
PARAM_4 = 4
ARCHELON = 3005051
PARAM_16 = 16
PARAM_24 = 24
NOSTALGIC_DRIVE_IN_THEATER_3 = 410003110

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ARCHELON)
sm.sendNext("#h0#, Archelon needs your help.")
sm.setParam(PARAM_16)
if not sm.sendAskYesNo("(Archelon has something on his mind. I should see what it is.)"):
    sm.dispose()
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ARCHELON)
sm.sendNext("#h0#, the forgotten guests are coming. That won't do anything for the rep of Archelon's special drink, though.")
sm.sendSay("Complaints from guests are piling up.")
sm.sendSay("If the hotel is to prosper, a #bnew special recipe#k is needed.")
sm.setParam(PARAM_16)
sm.sendSay("A new recipe? ")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ARCHELON)
sm.sendSay("Yes. To capture the hearts of the guests who left such low ratings,\r\nwe need the #b#efriendship#n#k recipe.")
sm.setParam(PARAM_16)
sm.sendSay("I thought you said #bfriendship#k has no value?")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ARCHELON)
sm.sendSay("I did, and I stand by that. Metaphysical emotions have no logical value.")
sm.sendSay("However, a friendly relationship with new customers will prevent otherwise logical complaints.")
sm.sendSay("Friendly relationships make it difficult to show dissatisfaction.")
sm.setParam(PARAM_16)
sm.sendSay("(This really isn't the right lesson to be learning here!)")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ARCHELON)
sm.sendSay("#h0# understands the recipe of the #bheart#k. It then follows that you know the recipe for #bfriendship#k as well.")
sm.setParam(PARAM_24)
selection = sm.sendNext("(How can I explain friendship to Archelon?)#k\r\n\r\n#L0##bLet's use Rusty as an example.#k#l\r\n#L1##bDo you have...another friend, Archelon?#k#l")
if selection != 0:
    sm.dispose()
sm.setParam(PARAM_16)
sm.sendNext("Since you're friends with Rusty, that connection is friendship.")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ARCHELON)
sm.sendPrev("Rusty says Archelon is #bfamily#k. Family is different from friends. Thus, Rusty and Archelon have no friendship.")
sm.warp(NOSTALGIC_DRIVE_IN_THEATER_3)
sm.dispose()
