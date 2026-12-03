package net.swordie.ms.events

import net.swordie.ms.client.character.ArcaneRiverSkipModule
import net.swordie.ms.client.character.AutoAbilityModule
import net.swordie.ms.client.character.AutoSkillPointModule
import net.swordie.ms.client.character.BurningModule
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.HeroicGiftClaims
import net.swordie.ms.client.character.HyperBlinkMissions
import net.swordie.ms.client.character.JobMedalModule
import net.swordie.ms.client.character.LevelUnlockModule
import net.swordie.ms.client.character.NewPlayerModule
import net.swordie.ms.client.character.OnboardingModule
import net.swordie.ms.client.character.PlusGiftBoxes
import net.swordie.ms.client.character.ProgressionLog
import net.swordie.ms.client.character.SwordieCoinRewards
import net.swordie.ms.client.character.TutorialModule
import net.swordie.ms.client.character.achievement.MapleAchievements
import net.swordie.ms.client.character.challenger.ChallengerMissions
import net.swordie.ms.client.character.events.LuxeSauna
import net.swordie.ms.client.character.events.ShinePass
import net.swordie.ms.client.character.home.HomeEpisodes
import net.swordie.ms.client.character.hyperstats.HyperStatsModule
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.client.character.skills.Option
import net.swordie.ms.client.character.skills.info.AttackInfo
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat
import net.swordie.ms.client.character.union.UnionStatResult
import net.swordie.ms.client.guild.GuildPointsModule
import net.swordie.ms.client.party.Party
import net.swordie.ms.connection.packet.CUIHandler
import net.swordie.ms.constants.GameConstants
import net.swordie.ms.life.Reactor
import net.swordie.ms.life.ReactorItemEvents
import net.swordie.ms.life.drop.Drop
import net.swordie.ms.life.mob.Mob
import net.swordie.ms.life.mob.boss.papulatus.PapulatusPhases
import net.swordie.ms.life.mob.boss.papulatus.PapulatusSealTime
import net.swordie.ms.life.mob.skill.MobSkillID
import net.swordie.ms.life.mob.skill.MobSkillModule
import net.swordie.ms.loaders.containerclasses.MobSkillInfo
import net.swordie.ms.util.Position
import net.swordie.ms.world.SeasonalEvents
import net.swordie.ms.world.field.Field
import net.swordie.ms.world.field.Portal
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory
import org.apache.logging.log4j.LogManager

/**
 * The server's event fan-out: every gameplay moment worth reacting to is funnelled through one static here, which
 * asks the running instance's helper (and, for a few of them, the seasonal event, the field event and the module that
 * owns the rule) to act on it.
 *
 * All of it is `@JvmStatic` because the call sites are all over the Java: `Events.onMobDeath(field, mob)` and friends.
 */
object Events {

    private val log = LogManager.getLogger()

    /** Event triggered when attacking. */
    @JvmStatic
    fun onAttack(chr: Char, attackInfo: AttackInfo) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onAttack(chr, attackInfo)
    }

    /** Event triggered when a skill is used. */
    @JvmStatic
    fun onSkillUse(chr: Char, skillId: Int, slv: Int) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onSkillUse(chr, skillId, slv)
    }

    /** Before an attack's damage is counted: the instance may take in or drop targets. */
    @JvmStatic
    fun onAttackTargets(chr: Char, attackInfo: AttackInfo) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onAttackTargets(chr, attackInfo)
    }

    /** The attack got past its skill checks (`Char.payForSkill`), before its damage is dealt. */
    @JvmStatic
    fun onAttackAccepted(chr: Char, attackInfo: AttackInfo) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onAttackAccepted(chr, attackInfo)
    }

    /** A shoot object went out (SHOOT_OBJECT_CREATE_REQUEST that passed the skill's checks). */
    @JvmStatic
    fun onShootObject(chr: Char, skillId: Int) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onShootObject(chr, skillId)
    }

    /**
     * Event triggered when a mob is damaged.
     *
     * @param attacker character that dealt the damage
     * @param mob mob that took the damage
     * @param damage total amount of damage done
     * @param oldHp mob's old HP
     * @param newHp mob's new HP
     */
    @JvmStatic
    fun onMobDamaged(attacker: Char?, mob: Mob, damage: Long, oldHp: Long, newHp: Long) {
        PapulatusPhases.onDamaged(mob)
        val field = mob.field
        var instanceHelper = InstanceHelperFactory.getHelperByInstance(field.instance)
        if (instanceHelper != null) {
            instanceHelper.onMobDamaged(attacker, mob, damage, oldHp, newHp)
        } else {
            instanceHelper = InstanceHelperFactory.getHelperByMob(mob)
            instanceHelper?.onMobDamaged(attacker, mob, damage, oldHp, newHp)
        }

        field.fieldEvent?.onMobDamaged(attacker, mob, damage, oldHp, newHp)

        if (newHp <= 0 && attacker != null && attacker.field != null) {
            attacker.field!!.fieldOwnershipManager!!.updateActiveChar(attacker) // Java: no null check here
        }
    }

    /** Event triggered when an item is looted. */
    @JvmStatic
    fun onItemLooted(chr: Char, item: Item, quantity: Int) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onItemLooted(chr, item, quantity)
    }

    /**
     * Event triggered when an item is dropped from inventory.
     *
     * @param position the drop's position
     */
    @JvmStatic
    fun onItemDropped(chr: Char, item: Item, quantity: Int, position: Position, drop: Drop) {
        // Items that reactors react to (the Haunted Mansion's Candle Chests)
        SeasonalEvents.onItemDropped(chr, item, position, drop)
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        if (instanceHelper != null) {
            instanceHelper.onItemDropped(chr, item, quantity, position, drop)
        } else {
            // The official item-drop reactors of normal maps (Reactor.wz; instances handle their own drops)
            ReactorItemEvents.onItemDropped(chr, item, quantity, position, drop) // @return whether it was handled, sic
        }
    }

    /** Event triggered when an item is dropped from a mob. */
    @JvmStatic
    fun onItemDroppedByMob(field: Field, quantity: Int, position: Position, drop: Drop) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(field.instance)
        instanceHelper?.onItemDroppedByMob(field, quantity, position, drop)
    }

    /** Event triggered when a fixed-move-direction mob hits its end point. */
    @JvmStatic
    fun onMobFixedMoveDirUpdate(mob: Mob) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(mob.field.instance)
        instanceHelper?.onMobFixedMoveDirUpdate(mob)
    }

    /** Event triggered when a mob has moved. */
    @JvmStatic
    fun onMobMove(mob: Mob) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(mob.field.instance)
        instanceHelper?.onMobMove(mob)
    }

    /** Event triggered when a mob uses a skill. */
    @JvmStatic
    fun onMobSkill(mob: Mob, msi: MobSkillInfo, msId: MobSkillID) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(mob.field.instance)
        instanceHelper?.onMobSkill(mob, msi, msId)
    }

    /** Event triggered when a player lands in a portal that sends PortalTeleportRequest. */
    @JvmStatic
    fun onPortalTeleportRequest(chr: Char, portal: Portal) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onPortalTeleportRequest(chr, portal)
    }

    /** Event triggered when a character dies. */
    @JvmStatic
    fun onChrDeath(chr: Char) {
        MobSkillModule.onChrDeath(chr)
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onChrDeath(chr)
    }

    /** Event triggered when a character gets hit. */
    @JvmStatic
    fun onChrHit(chr: Char, dmgAmount: Int) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onChrHit(chr, dmgAmount)
    }

    /** A monster's attack or skill hit the character (see `InstanceEvents.onChrHitByMob`). */
    @JvmStatic
    fun onChrHitByMob(chr: Char, mobTemplateId: Int, dmgAmount: Int) {
        onChrHitByMob(chr, mobTemplateId, -1, dmgAmount)
    }

    @JvmStatic
    fun onChrHitByMob(chr: Char, mobTemplateId: Int, attackIdx: Int, dmgAmount: Int) {
        val instance = chr.instance ?: return
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(instance)
        if (instanceHelper != null) {
            instanceHelper.onChrHitByMob(chr, mobTemplateId, dmgAmount)
            instanceHelper.onChrHitByMobAttack(chr, mobTemplateId, attackIdx, dmgAmount)
        }
    }

    /** Only the attack hook of [onChrHitByMob]: a server-played character's hit (fight gauges). */
    @JvmStatic
    fun onChrHitByMobAttack(chr: Char, mobTemplateId: Int, attackIdx: Int, dmgAmount: Int) {
        val instance = chr.instance ?: return
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(instance)
        instanceHelper?.onChrHitByMobAttack(chr, mobTemplateId, attackIdx, dmgAmount)
    }

    /** Event triggered when a mob dies. */
    @JvmStatic
    fun onMobDeath(field: Field, mob: Mob) {
        HomeEpisodes.onMobDeath(field, mob)
        PapulatusPhases.onDeath(mob)
        PapulatusSealTime.onMobDeath(field, mob)
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(field.instance)
        instanceHelper?.onMobDeath(field, mob)
    }

    /** Event triggered when a mob is spawned (via `Field#generateMobs`). */
    @JvmStatic
    fun onMobSpawn(field: Field, mob: Mob) {
        PapulatusPhases.onSpawn(mob)
        PapulatusSealTime.onMobSpawn(field, mob)
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(field.instance)
        instanceHelper?.onMobSpawn(field, mob)
    }

    /** Event triggered when a quick-time event succeeded. */
    @JvmStatic
    fun onQuickTimeEventSuccess(chr: Char) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onQuickTimeEventSuccess(chr)
    }

    /** Event triggered when the 'reactor activate by mob' packet is sent. */
    @JvmStatic
    fun onReactorRectInMob(chr: Char, mob: Mob, reactor: Reactor) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(chr.instance)
        instanceHelper?.onReactorRectInMob(chr, mob, reactor)
    }

    /** Event triggered when a party is disbanded. */
    @JvmStatic
    fun onPartyDisband(party: Party) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(party.instance)
        instanceHelper?.onPartyDisband(party)
    }

    /** Event triggered when a party is created. */
    @JvmStatic
    fun onPartyCreated(party: Party) {
        val instanceHelper = InstanceHelperFactory.getHelperByInstance(party.instance)
        instanceHelper?.onPartyCreated(party)
    }

    /**
     * The systems that follow a level-up, in order, once the levels, AP and SP are committed.
     *
     * @param autoAssign run Auto-Assign once for all the levels (an EXP level-up runs it per level)
     */
    @JvmStatic
    fun onLevelUp(chr: Char, startLevel: Int, level: Int, autoAssign: Boolean) {
        if (level <= startLevel) {
            return
        }
        HeroicGiftClaims.onLevelUp(chr, startLevel, level)
        if (autoAssign) {
            AutoAbilityModule.onLevelUp(chr)
            AutoSkillPointModule.onLevelUp(chr)
        }
        if (level >= HyperStatsModule.UNLOCK_LEVEL) {
            HyperStatsModule.refreshPointDisplay(chr)
        }
        LevelUnlockModule.check(chr)
        JobMedalModule.check(chr) // sic: returns the medal's quest id, which the Java called and dropped
        ArcaneRiverSkipModule.onLevelUp(chr, startLevel, level) // may offer to skip the Arcane River story
        HyperBlinkMissions.onLevelUp(chr, level)
        OnboardingModule.onLevelUp(chr, startLevel, level) // new-player tips at a few milestones
        NewPlayerModule.onLevelUp(chr, startLevel, level) // level milestones
        BurningModule.onLevelUp(chr, startLevel, level) // gift quests marked, hand-over to Burning Beyond
        GuildPointsModule.onLevelUp(chr, startLevel, level) // guild contribution
        MapleAchievements.onLevelUp(chr, startLevel, level)
        SwordieCoinRewards.onLevelUp(chr, startLevel, level) // coins at 200/250/260/270, once per account
        ChallengerMissions.onLevelUp(chr, startLevel, level)
        PlusGiftBoxes.onLevelUp(chr) // the stage boxes, once per account
        ShinePass.onLevelUp(chr, startLevel, level)
        ProgressionLog.onLevelUp(chr)
        val union = chr.union
        if (union != null) {
            try {
                if (union.isEligibleUnionChar(chr)) {
                    union.updateUnionBonuses(chr)
                    chr.write(CUIHandler.unionStatResult(UnionStatResult.memberUpdate(chr)))
                }
            } catch (e: Exception) {
                log.error("Could not update the Legion bonuses of " + chr.name, e)
            }
        }
    }

    /** Event triggered when a character warps or logs out (`newField == null`). */
    @JvmStatic
    fun onWarp(chr: Char, currentField: Field?, newField: Field?) {
        if (newField == null) {
            LuxeSauna.onDisconnect(chr) // a stay in the Luxe Sauna Room ends
        }
        chr.jobHandler?.onWarp(currentField, newField)

        // Field Ownership
        currentField?.fieldOwnershipManager?.removeActiveChar(chr)

        // QoL: remember visited towns for @go
        // Only real towns count: a town map that is its own return map, not a Free Market room or an event/tutorial map
        val info = if (newField == null) null else newField.info
        if (newField != null && newField.instance == null && info != null &&
            info.isTown && info.returnMap == newField.id &&
            newField.id < 900000000 && !GameConstants.isFreeMarketField(newField.id) && // hardcode-ok
            chr.questManager != null
        ) {
            val visited = chr.questManager!!.getHiddenRecord(GameConstants.VISITED_TOWNS_QR)
            val id = newField.id.toString()
            if (visited.isNullOrEmpty()) {
                chr.questManager!!.setHiddenRecord(GameConstants.VISITED_TOWNS_QR, id)
            } else if (!visited.split(",").contains(id)) {
                // quest records are stored in a varchar(255): forget the oldest towns when the list gets too long
                val towns = ArrayList(visited.split(","))
                towns.add(id)
                while (towns.size > 1 && towns.joinToString(",").length > 250) {
                    towns.removeAt(0)
                }
                chr.questManager!!.setHiddenRecord(GameConstants.VISITED_TOWNS_QR, towns.joinToString(","))
            }
            OnboardingModule.onEnterTown(chr, newField) // first town: welcome box
        }

        TutorialModule.onWarp(chr, newField)
        NewPlayerModule.onWarp(chr, newField) // onboarding checklist: Free Market

        if (currentField != null && currentField.instance != null &&
            (newField == null || newField.instance !== currentField.instance)
        ) {
            InstanceHelperFactory.getHelperByInstance(currentField.instance)?.onLeave(chr, currentField, newField)
        }

        if (newField != null) {
            InstanceHelperFactory.getHelperByInstance(newField.instance)?.onWarp(chr, currentField, newField)
            ShinePass.onFieldEnter(chr)
        }
    }

    @JvmStatic
    fun onRemoveCTS(chr: Char?, cts: CharacterTemporaryStat, option: Option) {
        chr?.jobHandler?.handleRemoveCTS(cts, option)
    }

    @JvmStatic
    fun onPutCTS(chr: Char?, cts: CharacterTemporaryStat, option: Option) {
        chr?.jobHandler?.handlePutCTS(cts, option)
    }
}
