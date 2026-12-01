# Ardentmill's east portal and the nearby farm entrance NPC: a choice of the open fields (map names only); the reasons
# a field is closed go to chat.
from net.swordie.ms.client.character import Professions
from net.swordie.ms.constants import SkillConstants

if sm.getFieldID() == Professions.ARDENTMILL:
    herb = sm.getMakingSkillLevel(SkillConstants.HERBALISM_SKILL) > 0
    mining = sm.getMakingSkillLevel(SkillConstants.MINING_SKILL) > 0
    choices = []
    maps = []
    if herb and (sm.hasQuest(3195) or sm.hasQuest(3196)):
        maps.append(Professions.HERB_LECTURE)
    if mining and (sm.hasQuest(3197) or sm.hasQuest(3198)):
        maps.append(Professions.MINING_LECTURE)
    kills = Professions.farmKills(chr) if herb or mining else 0
    farm_ready = chr.getLevel() >= 100 and kills >= Professions.FARM_KILL_REQUIREMENT
    farm_ready = farm_ready and (herb or mining) and Professions.hasFatigueRoom(chr, Professions.GATHER_FATIGUE)
    if farm_ready:
        for tier in range(4):
            maps.append(Professions.farmMap(tier))
    if maps:
        for i, field_id in enumerate(maps):
            choices.append("#L%d##m%d##l" % (i, field_id))
        choice = sm.sendNext("\r\n".join(choices))
        if 0 <= choice < len(maps):
            target = maps[choice]
            if Professions.isFarm(target):
                if (chr.getInstance() is None
                        and Professions.hasFatigueRoom(chr, Professions.GATHER_FATIGUE)
                        and Professions.farmKills(chr) >= Professions.FARM_KILL_REQUIREMENT):
                    sm.warpInstanceIn(target, 0)
                    if chr.getInstance() is not None and sm.getFieldID() == target:
                        # no time limit: v249 removes you when your Fatigue runs out (ReactorHandler)
                        Professions.populateFarm(chr.getField())
            else:
                sm.warp(target)
    elif not (herb or mining):
        chr.chatMessage("The Harvesting Farms need Herbalism or Mining.")
    elif kills < Professions.FARM_KILL_REQUIREMENT:
        chr.chatMessage("The Harvesting Farms open after defeating 1,000 monsters near your level today (%d/1,000)."
                        % kills)
    else:
        chr.chatMessage("You have no Fatigue left for the Harvesting Farms today.")
sm.dispose()
