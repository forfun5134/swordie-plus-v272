# Boss waiting rooms (Map.wz onUserEnter g_reset): the boss to prepare for and the buff notice
POPUP_MS = 2000
MALEFIC_STAR_POPUP_MS = 10000
MALEFIC_STAR_ROOM = 410031900
BOSS_NAMES = {
    270051400: "#bPink Bean#k",
    262031400: "Commander #bHilla#k",
    160080000: "#bGuardian Angel Slime#k",
    160080100: "#bGuardian Angel Slime#k",
    350069600: "Commander #bLotus#k",
    350069700: "Commander #bLotus#k",
    350069800: "Commander #bLotus#k",
    220080400: "#bPapulatus#k",
    271041500: "#bCygnus#k",
    105201000: "#bVon Bon#k",
    105201100: "#bPierre#k",
    105201200: "#bCrimson Queen#k",
    105201300: "#bVellum#k",
    410031100: "Apostle #bLimbo#k",
    410030000: "#bChosen Seren#k",
    450020300: "Commander #bWill#k",
    450020800: "Commander #bVerus Hilla#k",
    450020900: "Commander #bVerus Hilla#k",
    450020000: "Commander #bLucid#k",
    450020100: "Commander #bLucid#k",
    450021000: "Guard Captain #bDarknell#k",
    450021200: "#bBlack Mage#k",
    450020600: "Giant Monster #bGloom#k",
    410031500: "#bFirst Adversary#k",
    410030700: "Apostle #bKaling#k",
    410031300: "Apostle #bBaldrix#k",
    401060400: "Commander #bMagnus#k",
    350160500: "Commander #bDamien#k",
    350160600: "Commander #bDamien#k",
    211042500: "#bZakum#k"
}
NOTICE = "You've entered the Boss Waiting Map. All buffs, except toggle skills and skills registered as an Auto Buff Skill, will be removed, and skill cooldowns will be temporarily reset. When you are ready, use the portal or NPC to move to the Boss Battle Map."
field = sm.getFieldID()
if field == MALEFIC_STAR_ROOM:
    sm.addPopUpSay(0, MALEFIC_STAR_POPUP_MS, "Prepare to battle the #rMalefic Star#k by using the Orb of Brilliant Delusion to gain the #bpower to dispel illusions#k.", "")
    sm.systemMessage(NOTICE)
elif field in BOSS_NAMES:
    sm.addPopUpSay(0, POPUP_MS, "Prepare to battle " + BOSS_NAMES[field] + ".", "")
    sm.systemMessage(NOTICE)
sm.dispose()
