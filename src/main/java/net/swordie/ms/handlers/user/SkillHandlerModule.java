package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.Professions;
import net.swordie.ms.client.character.achievement.MapleAchievements;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipAttribute;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.MakingSkillType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.MakingSkillRecipe;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.util.Randomizer;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;

public class SkillHandlerModule {

    /** Client StringPool 0x3b51 (272). */
    private static final String ARDENTMILL_ONLY = "This can only be done inside of Ardentmill.";
    private static final int RECIPE_INDEX_RANGE = 10000;
    /** Recipe_9204 920490xx: extraction and synthesis, not made through the Production window. */
    private static final int FIRST_SPECIAL_ALCHEMY_RECIPE = 9000;

    protected static void handleMakeRecipe(Char chr, int recipeID) {
        if (chr != null && HeroicRules.blocksRecipe(HeroicRules.type(chr), recipeID)) {
            // Etc.wz reboot/blockMakingRecipe; no GMS or data names a client refusal, so the request just ends
            chr.dispose();
            return;
        }
        if (!Professions.canCraftHere(chr)) {
            chr.write(UserLocal.noticeMsg(ARDENTMILL_ONLY, true));
            return;
        }
        var recipe = SkillData.getRecipeById(recipeID);
        if (recipe == null || recipe.getTarget().isEmpty() || recipe.getIngredient().isEmpty()
                || (recipe.getReqSkillID() == SkillConstants.ALCHEMY_CRAFT_SKILL && recipeID % RECIPE_INDEX_RANGE >= FIRST_SPECIAL_ALCHEMY_RECIPE)) {
            chr.chatMessage("That recipe cannot be crafted.");
            return;
        }

        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            if (!recipe.isAbleToBeUsedBy(chr)) {
                return;
            }
            var ingredients = aggregateIngredients(recipe);
            if (ingredients == null || ingredients.isEmpty()) {
                chr.write(UserLocal.noticeMsg("That recipe has invalid ingredients.", true));
                return;
            }
            for (var material : ingredients.entrySet()) {
                if (!chr.hasItemCount(material.getKey(), material.getValue())) {
                    chr.write(UserLocal.noticeMsg("You need more materials.", true));
                    return;
                }
            }

            int skill = recipe.getReqSkillID();
            int level = chr.getMakingSkillLevel(skill);
            boolean success = skill == SkillConstants.HERBALISM_SKILL || skill == SkillConstants.MINING_SKILL
                    || Randomizer.nextInt(100) < MakingSkillRecipe.getSuccessProb(skill, recipe.getRecommendedSkillLevel(), level);
            MakingSkillRecipe.TargetElem target = null;
            Item crafted = null;
            if (success) {
                target = pickTarget(recipe);
                if (target == null || target.getItemID() <= 0 || target.getCount() <= 0) {
                    chr.write(FieldPacket.makingSkillResult(chr.getId(), recipeID, MakingSkillType.MakeRecipe,
                            MakingSkillType.Fail_Unknown, null, target, 0));
                    return;
                }
                crafted = ItemData.getItemDeepCopy(target.getItemID(), Randomizer.isSuccess(level * 2),
                        ServerFeatures.forCharacter(chr));
                if (crafted == null || (crafted instanceof Equip && target.getCount() != 1)) {
                    chr.write(FieldPacket.makingSkillResult(chr.getId(), recipeID, MakingSkillType.MakeRecipe,
                            MakingSkillType.Fail_Unknown, null, target, 0));
                    return;
                }
                // A recipe with weighted alternative outputs grants only the selected output.
                // Check its *full quantity* before spending ingredients, mesos, fatigue or a recipe use.
                if (!canHoldSelectedTarget(chr, target)) {
                    chr.write(UserLocal.noticeMsg("Please make space for the crafted item.", true));
                    return;
                }
                crafted.setQuantity(target.getCount());
                if (crafted instanceof Equip equip) {
                    equip.addAttribute(EquipAttribute.Crafted);
                    equip.setOwner(chr.getName());
                }
                if (recipe.getExpiredPeriod() > 0) {
                    crafted.setDateExpire(FileTime.fromLong(System.currentTimeMillis()
                            + (long) recipe.getExpiredPeriod() * 60 * 1000));
                }
            }

            if (recipe.getReqMeso() > 0) {
                chr.deductMoney(recipe.getReqMeso());
            }
            Professions.spendFatigue(chr, recipe.getIncFatigability());
            List<Tuple<Integer, Integer>> changes = new ArrayList<>();
            // A failed crafting attempt still uses the materials. Consume them for both
            // outcomes so retries cannot bypass the recipe's ingredient cost.
            for (var material : ingredients.entrySet()) {
                chr.consumeItem(material.getKey(), material.getValue());
                changes.add(new Tuple<>(material.getKey(), -material.getValue()));
            }
            // A scroll-limited recipe grants a number of crafting attempts, not
            // unlimited retries on failure. The validation above confirms a use remains.
            if (recipe.isNeedOpenItem()) {
                int uses = chr.getRemainRecipeUseCount(recipeID);
                if (uses > 1) {
                    chr.addSkill(recipeID, uses - 1, 1);
                } else {
                    chr.removeSkillAndSendPacket(recipeID);
                }
            }
            if (crafted != null) {
                chr.addItemToInventory(crafted);
                changes.add(new Tuple<>(crafted.getItemId(), crafted.getQuantity()));
            }

            int mastery = recipe.getIncProficiency(chr, success);
            chr.addMakingSkillProficiency(recipeID, mastery);
            MapleAchievements.onCraft(chr, recipeID, success);
            if (success) {
                chr.addTraitExp(SkillConstants.getIncStatByMakingSkill(skill), GameConstants.getTraitExpByMakingSkillLevel(level));
            }

            var result = success ? MakingSkillType.Success_Cool : MakingSkillType.Fail_Crafting;
            chr.getField().broadcastPacket(FieldPacket.makingSkillResult(chr.getId(), recipeID,
                    MakingSkillType.MakeRecipe, result, null, target, mastery));
            if (!changes.isEmpty()) {
                chr.write(UserPacket.effect(Effect.gainQuestItem(changes)));
            }
        } finally {
            CharacterMutation.unlock(locked);
        }
    }

    /**
     * Merge duplicate WZ material entries without overflowing int counts or silently
     * dropping negative requirements. Null means the recipe data is invalid.
     */
    static LinkedHashMap<Integer, Integer> aggregateIngredients(MakingSkillRecipe recipe) {
        var amounts = new LinkedHashMap<Integer, Integer>();
        if (recipe == null || recipe.getIngredient() == null) {
            return null;
        }
        for (var ingredient : recipe.getIngredient()) {
            if (ingredient == null || ingredient.getLeft() <= 0 || ingredient.getRight() < 0) {
                return null;
            }
            int count = ingredient.getRight();
            if (count == 0) {
                continue;
            }
            long sum = (long) amounts.getOrDefault(ingredient.getLeft(), 0) + count;
            if (sum > Integer.MAX_VALUE) {
                return null;
            }
            amounts.put(ingredient.getLeft(), (int) sum);
        }
        return amounts;
    }

    /** Only the selected weighted result requires an inventory slot, not every candidate. */
    static boolean canHoldSelectedTarget(Char chr, MakingSkillRecipe.TargetElem target) {
        return target != null && target.getItemID() > 0 && target.getCount() > 0
                && chr.canHold(target.getItemID(), target.getCount());
    }

    private static MakingSkillRecipe.TargetElem pickTarget(MakingSkillRecipe recipe) {
        var targets = recipe.getTarget();
        if (targets.size() == 1) {
            return targets.getFirst();
        }
        int total = targets.stream().mapToInt(target -> Math.max(0, target.getProbWeight())).sum();
        if (total <= 0) {
            return null;
        }
        int roll = Randomizer.nextInt(total);
        for (var target : targets) {
            roll -= Math.max(0, target.getProbWeight());
            if (roll < 0) {
                return target;
            }
        }
        return null;
    }

    protected static void extractItem(Char chr, int itemId, int itemPos) {
        if (!ItemConstants.isEquip(itemId)) {
            chr.chatMessage("You can only extract equips.");
            return;
        }
        var inventory = chr.getEquipInventory();
        var equip = (Equip) inventory.getItemBySlot(itemPos);
        var equipLevel = equip.getReqLevel();

        var reqLevel = GameConstants.getRequiredMakingSkillForExtraction(equipLevel);
        var slv = chr.getMakingSkillLevel(SkillConstants.ALCHEMY_CRAFT_SKILL);

        if (slv < reqLevel) {
            var name = StringData.getItemStringById(itemId);
            chr.chatMessage(String.format("Your Alchemy mastery isn't high enough to extract %s (requied: %d).", name, reqLevel));
            return;
        }

        if (chr.getEtcInventory().isFull()) {
            chr.chatMessage("Please make some more space in your ETC inventory.");
            return;
        }

        var itemToGet = GameConstants.getExtractionReward(equipLevel);
        var randQuant = Util.getRandom(1, Math.max(1, equipLevel / 20));

        chr.addItemToInventory(itemToGet, randQuant);
        chr.consumeItemFull(equip);
        net.swordie.ms.client.character.achievement.MapleAchievements.onExtract(chr);
    }
}
