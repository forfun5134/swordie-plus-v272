# Operation Ultima (window 1794, button 2008 "Enter Ultimapolis" / Story): the prompt GMS shows
# (2026-11-26 capture 12:54:38.207, npc 9064001: "Hear me out first. (* You must advance the [Operation Ultima]
# Hard-Fought Intel quest through the Quest Notifier first.)"). Chapter 1 itself is not scripted yet.
StoryNpc = 9064001

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(StoryNpc)
sm.sendNext("Hear me out first.")
sm.sendSayOkay("#r(* You must advance the #b[Operation Ultima] Hard-Fought Intel#k quest through the "
               "#bQuest Notifier#k first.)#k")
