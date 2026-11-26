# A mount coupon: the item's mount skill, once. MOUNT: the mount's name in the chat lines.

MAPLE_ADMINISTRATOR = 9010000
NO_TEMPLATE = 0
INNER_SPEAKER = 3
INNER_PARAM = 4

skill = sm.getSkillByItem()
unavailable = sm.whyMountUnavailable(skill) if skill != 0 else None
if skill == 0:
    sm.chat("An Error occurred whilst trying to find the mount.")
elif unavailable is not None:
    sm.chat(unavailable)
elif sm.hasSkill(skill):
    sm.chat("You already have the '" + MOUNT + "' mount.")
elif sm.isRunOnPickup():
    # used as it is picked up: no dialog to wait on (one is not known on GMS)
    sm.giveSkill(skill)
    sm.chat("Successfully added the '" + MOUNT + "' mount.")
else:
    sm.consumeItem()
    sm.giveSkill(skill, 1, 0)
    sm.setSpeakerType(INNER_SPEAKER)
    sm.setSpeakerID(NO_TEMPLATE)
    sm.setParam(INNER_PARAM)
    sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
    sm.sendNext("You learned the #b#s %d# #q%d# #kskill!" % (skill, skill))
