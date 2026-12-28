package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.character.GrowthDefinition;
import com.valuetodays.rpgnext.core.event.EventDefinition.CommitFlags;
import com.valuetodays.rpgnext.core.event.EventDefinition.ItemChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.LearnSkill;
import com.valuetodays.rpgnext.core.event.EventDefinition.MoneyChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.Recovery;
import com.valuetodays.rpgnext.core.event.EventDefinition.ResourceChange;
import com.valuetodays.rpgnext.core.event.ResourceTransactionSpec;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Goods;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.content.ResourceTransactionPreparation.*;
import static org.junit.jupiter.api.Assertions.*;

class ResourceTransactionPreparationTest {
    private static final SkillDefinition BASIC = skill("basic");
    private static final SkillDefinition FIRST = skill("study_first");
    private static final SkillDefinition SECOND = skill("study_second");
    private static final Equipment GEAR = new Equipment("gear", "Test gear", Slot.ARMOR,
        Attributes.ZERO, Set.of());
    private static final CharacterState HERO = member("char_a");
    private static final CharacterState COMPANION = member("char_b");
    private static final BattleContent BATTLE = battle(Map.of(BASIC.id(), BASIC, FIRST.id(), FIRST, SECOND.id(), SECOND));
    private static final InventoryContent ITEMS = items(Map.of(
        "manual", new Goods("manual", "Test manual", false),
        "reward", new Goods("reward", "Test reward", false),
        "gear", GEAR,
        "quest", new Goods("quest", "Test quest item", true)));
    private static final CommitFlags FLAGS = new CommitFlags(Map.of("done", false), Map.of("done", true));

    private static SkillDefinition skill(String id) {
        return new SkillDefinition(id, id, 1, SkillDefinition.Effect.DAMAGE, 2);
    }

    private static CharacterState member(String id) {
        var growth = new GrowthDefinition(id, id, true, List.of(
            new GrowthDefinition.Level(0, new Attributes(20, 10, 4, 2, 3), List.of(BASIC))));
        return CharacterState.start(growth, 1);
    }

    private static BattleContent battle(Map<String, SkillDefinition> skills) {
        return new BattleContent(HERO.growth(), Map.of(),
            List.of(new BattleContent.Companion(COMPANION.growth(), 1, "joined")), skills);
    }

    private static InventoryContent items(Map<String, ItemDefinition> definitions) {
        return new InventoryContent(definitions, Inventory.empty(), Map.of(), Map.of());
    }

    private static State state(long silver, Map<String, Integer> counts) {
        return new State(silver, new Inventory(counts), Map.of("char_a", HERO, "char_b", COMPANION), Set.of("char_a"));
    }

    private static MoneyChange money(boolean gain, long amount) {
        return new MoneyChange(gain, amount, null);
    }

    private static ItemChange item(boolean gain, String id, int quantity) {
        return new ItemChange(gain, id, quantity, null);
    }

    private static LearnSkill learn(String target, SkillDefinition skill) {
        return new LearnSkill(target, skill.id(), null);
    }

    private static Result prepare(State state, ResourceChange... operations) {
        return ResourceTransactionPreparation.prepare(new ResourceTransactionSpec(List.of(operations), null), state, ITEMS, BATTLE);
    }

    private static void rejected(Reason reason, ResourceChange operation, Result result) {
        var failure = assertInstanceOf(Rejected.class, result);
        assertEquals(reason, failure.reason());
        assertEquals(operation, failure.operation());
    }

    @Test void feesRewardsAndMultipleSkillsProduceOnlyAnImmutableProjection() {
        var state = new State(20, new Inventory(Map.of("manual", 1)), Map.of("char_a", HERO, "char_b", COMPANION),
            Set.of("char_a", "char_b"));
        var operations = new ArrayList<ResourceChange>(List.of(
            item(true, "reward", 3), learn("char_a", FIRST), money(false, 20),
            item(false, "manual", 1), learn("char_a", SECOND), learn("char_b", FIRST)));
        var spec = new ResourceTransactionSpec(operations, FLAGS);
        operations.clear();
        assertEquals(6, spec.operations().size());
        assertThrows(UnsupportedOperationException.class, () -> spec.operations().clear());
        var result = assertInstanceOf(Prepared.class, ResourceTransactionPreparation.prepare(spec, state, ITEMS, BATTLE));
        assertEquals(0, result.silver());
        assertEquals(Map.of("reward", 3), result.bag().counts());
        assertEquals(Map.of("char_a", HERO.learnSkill(FIRST).learnSkill(SECOND),
            "char_b", COMPANION.learnSkill(FIRST)), result.changedCharacters());
        assertThrows(UnsupportedOperationException.class, () -> result.changedCharacters().clear());
        assertEquals(20, state.silver());
        assertEquals(Map.of("manual", 1), state.bag().counts());
        assertEquals(Map.of("char_a", HERO, "char_b", COMPANION), state.characters());
        assertFalse(HERO.hasSkill(FIRST.id()));
        assertFalse(COMPANION.hasSkill(FIRST.id()));
    }

    @Test void missingFeesRejectEvenWhenRewardsAndLearningAreListedFirst() {
        var spend = money(false, 20);
        var take = item(false, "manual", 2);
        var state = state(19, Map.of("manual", 1));
        rejected(Reason.INSUFFICIENT_MONEY, spend,
            prepare(state, item(true, "reward", 2), learn("char_a", FIRST), spend));
        rejected(Reason.INSUFFICIENT_ITEM, take,
            prepare(state, item(true, "reward", 2), money(false, 10), take, learn("char_a", FIRST)));
        assertEquals(19, state.silver());
        assertEquals(Map.of("manual", 1), state.bag().counts());
        assertEquals(HERO, state.characters().get("char_a"));
    }

    @Test void overflowAndCapacityRejectWithoutPublishingEarlierFees() {
        var gain = money(true, 1);
        var state = state(Long.MAX_VALUE, Map.of("manual", 1, "reward", 99));
        rejected(Reason.MONEY_OVERFLOW, gain, prepare(state, item(false, "manual", 1), gain));
        var reward = item(true, "reward", 1);
        rejected(Reason.ITEM_CAPACITY, reward, prepare(state, money(false, 8), item(false, "manual", 1), reward));
        assertEquals(Long.MAX_VALUE, state.silver());
        assertEquals(Map.of("manual", 1, "reward", 99), state.bag().counts());
    }

    @Test void totalOwnershipIncludesDepartedEquipmentButPaymentOnlyUsesTheBag() {
        var departed = COMPANION.equip(GEAR);
        var state = new State(5, new Inventory(Map.of("gear", 98)), Map.of("char_a", HERO, "char_b", departed),
            Set.of("char_a"));
        var gain = item(true, "gear", 1);
        rejected(Reason.ITEM_CAPACITY, gain, prepare(state, money(false, 1), gain));
        var take = item(false, "gear", 99);
        rejected(Reason.INSUFFICIENT_ITEM, take, prepare(state, money(true, 1), take));
        var success = assertInstanceOf(Prepared.class, prepare(state, money(true, 1), item(false, "gear", 98)));
        assertTrue(success.bag().counts().isEmpty());
        assertEquals(6, success.silver());
        assertTrue(success.changedCharacters().isEmpty());
        assertEquals(departed, state.characters().get("char_b"));
        assertEquals(GEAR, departed.equipment().get(Slot.ARMOR));
        assertEquals(98, state.bag().count("gear"));
    }

    @Test void laterSkillFailureDoesNotLeakEarlierLearningAndFees() {
        var state = state(20, Map.of("manual", 1));
        var known = learn("char_a", BASIC);
        rejected(Reason.SKILL_ALREADY_KNOWN, known, prepare(state, money(false, 20), item(false, "manual", 1),
            learn("char_a", FIRST), known));
        var inactive = learn("char_b", SECOND);
        rejected(Reason.INACTIVE_CHARACTER, inactive, prepare(state, item(false, "manual", 1),
            learn("char_a", FIRST), inactive));
        var independentlyLearned = HERO.learnSkill(FIRST);
        var learnedState = new State(20, state.bag(), Map.of("char_a", independentlyLearned), Set.of("char_a"));
        var repeated = learn("char_a", FIRST);
        rejected(Reason.SKILL_ALREADY_KNOWN, repeated, prepare(learnedState, money(false, 20), repeated));
        assertEquals(20, learnedState.silver());
        assertEquals(independentlyLearned, learnedState.characters().get("char_a"));
        assertEquals(HERO, state.characters().get("char_a"));
        assertEquals(Map.of("manual", 1), state.bag().counts());
    }

    @Test void referenceErrorsAreDetectedEvenBeforeFeesAndQuestItemsAreExcluded() {
        var state = state(0, Map.of());
        var missingItem = item(true, "missing", 1);
        rejected(Reason.UNKNOWN_ITEM, missingItem, prepare(state, money(false, 20), missingItem));
        var quest = item(false, "quest", 1);
        rejected(Reason.QUEST_ITEM, quest, prepare(state, money(false, 20), quest));
        var missingCharacter = learn("char_missing", FIRST);
        rejected(Reason.UNKNOWN_CHARACTER, missingCharacter, prepare(state, money(false, 20), missingCharacter));
        var missingSkill = new LearnSkill("char_a", "missing", null);
        rejected(Reason.UNKNOWN_SKILL, missingSkill, prepare(state, money(false, 20), missingSkill));
        assertEquals(0, state.silver());
        assertTrue(state.bag().counts().isEmpty());
    }

    @Test void learnedSkillLimitRejectsTheEntireProjection() {
        var skills = new LinkedHashMap<>(BATTLE.skills());
        var hero = HERO;
        for (int i = 0; i < CharacterState.MAX_LEARNED_SKILLS - 1; i++) {
            var skill = skill("extra_" + i);
            skills.put(skill.id(), skill);
            hero = hero.learnSkill(skill);
        }
        var state = new State(20, Inventory.empty(), Map.of("char_a", hero), Set.of("char_a"));
        var last = learn("char_a", SECOND);
        var result = ResourceTransactionPreparation.prepare(new ResourceTransactionSpec(
            List.of(money(false, 20), learn("char_a", FIRST), last), null), state, ITEMS, battle(skills));
        rejected(Reason.SKILL_LIMIT_OR_CONFLICT, last, result);
        assertEquals(CharacterState.MAX_LEARNED_SKILLS - 1, state.characters().get("char_a").learnedSkills().size());
        assertFalse(state.characters().get("char_a").hasSkill(FIRST.id()));
        assertEquals(20, state.silver());
    }

    @Test void maximumCatalogAndBagBoundsUseFinalCountsAndMoneyMayReachLongMax() {
        var definitions = new LinkedHashMap<String, ItemDefinition>();
        var bag = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < Inventory.LIMIT; i++) {
            var id = "goods_" + i;
            definitions.put(id, new Goods(id, id, false));
            if (i < Inventory.LIMIT - 1) {
                bag.put(id, 1);
            }
        }
        var state = state(Long.MAX_VALUE - 1, bag);
        var catalog = items(definitions);
        var addLast = item(true, "goods_98", 99);
        var full = assertInstanceOf(Prepared.class, ResourceTransactionPreparation.prepare(
            new ResourceTransactionSpec(List.of(addLast, money(true, 1)), null), state, catalog, BATTLE));
        assertEquals(Long.MAX_VALUE, full.silver());
        assertEquals(Inventory.LIMIT, full.bag().counts().size());
        assertEquals(99, full.bag().count("goods_98"));
        var replace = assertInstanceOf(Prepared.class, ResourceTransactionPreparation.prepare(
            new ResourceTransactionSpec(List.of(addLast, item(false, "goods_0", 1)), null), state, catalog, BATTLE));
        assertEquals(98, replace.bag().counts().size());
        assertEquals(0, replace.bag().count("goods_0"));
        assertEquals(99, replace.bag().count("goods_98"));
        assertEquals(98, state.bag().counts().size());
        assertEquals(0, state.bag().count("goods_98"));
    }

    @Test void boundedSpecRejectsDuplicatesNettingNestedGuardsAndUnsupportedOperations() {
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(List.of(), FLAGS));
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(List.of(money(true, 1)), null));
        assertEquals(1, new ResourceTransactionSpec(List.of(money(true, 1)), FLAGS).operations().size());
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(List.of(money(true, 1), money(false, 1)), null));
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(
            List.of(item(true, "manual", 1), item(false, "manual", 1)), null));
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(
            List.of(learn("char_a", FIRST), learn("char_a", FIRST)), null));
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(
            List.of(new MoneyChange(false, 1, FLAGS), learn("char_a", FIRST)), null));
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(
            List.of(money(false, 1), new Recovery("char_a", 1, 0, false, false, null)), null));
        var operations = new ArrayList<ResourceChange>();
        for (int i = 0; i < ResourceTransactionSpec.MAX_OPERATIONS; i++) {
            operations.add(item(true, "goods_" + i, 1));
        }
        assertEquals(ResourceTransactionSpec.MAX_OPERATIONS, new ResourceTransactionSpec(operations, null).operations().size());
        operations.add(item(true, "overflow", 1));
        assertThrows(IllegalArgumentException.class, () -> new ResourceTransactionSpec(operations, null));
    }

    @Test void stateDefensivelyCopiesRosterAndRejectsInvalidInputs() {
        var roster = new LinkedHashMap<String, CharacterState>();
        roster.put("char_a", HERO);
        var party = new java.util.HashSet<>(Set.of("char_a"));
        var state = new State(0, Inventory.empty(), roster, party);
        roster.clear();
        party.clear();
        assertEquals(Map.of("char_a", HERO), state.characters());
        assertEquals(Set.of("char_a"), state.activeParty());
        assertThrows(UnsupportedOperationException.class, () -> state.characters().clear());
        assertThrows(UnsupportedOperationException.class, () -> state.activeParty().clear());
        assertThrows(IllegalArgumentException.class, () -> new State(-1, Inventory.empty(), Map.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new State(0, Inventory.empty(), Map.of(), Set.of("char_a")));
        assertThrows(IllegalArgumentException.class, () -> new State(0, Inventory.empty(), Map.of("char_b", HERO), Set.of()));
    }
}
