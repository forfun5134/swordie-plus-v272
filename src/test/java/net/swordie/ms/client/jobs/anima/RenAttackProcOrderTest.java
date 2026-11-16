package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RenPlumSwordEx;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RenSpiritSwordExStack;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.SpiritAwakeningStack;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The order of the packets an attack makes Ren send: the chain result, Spirit Strike, the final attack request,
 * Raining Blossoms, the divine strike, the blossom strike (272 End Bosses.txt 18:36:21.156: EXT 161141001, FAR, EXT
 * 161140007, EXT 400011150, BONUS_ATTACK, TSS). Over the whole log Spirit Strike comes before the request 152 times of
 * 155 and Raining Blossoms after it 241 of 241. Spirit Strike follows only Storm and Dancing Annihilation there (937 of
 * 937), the request only skills with a Skill.wz finalAttack node, and the Wish Unending count's reset comes before the
 * stat set (117 of 120 blasts, e.g. 18:36:26.233).
 */
public class RenAttackProcOrderTest {

    private static final int HIT_MOB = 1;
    private static final int CERTAIN = 100;
    private static final int STRIKES_LEFT = 5;
    private static final int REN_WEAPON = 1215000;
    private static final int WISH_COUNT = 8;

    private static final int HEADER_BYTES = Short.BYTES;

    private Char chr;
    private Ren ren;
    private List<Integer> extraSkillMains;

    @Before
    public void aRenWithEveryProcReady() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        Set<Integer> known = Set.of(Ren.HEXA_SPIRIT_STRIKE, Ren.RAINING_BLOSSOMS, Ren.HEXA_RAINING_BLOSSOMS,
                Ren.HEXA_SERPENT_FANG, Ren.HEXA_WISH_UNENDING, Ren.SERPENT_BLESSING);
        when(chr.hasSkill(anyInt())).thenAnswer(call -> known.contains((Integer) call.getArgument(0)));
        when(chr.getSkillStatValue(any(SkillStat.class), anyInt())).thenAnswer(call -> {
            SkillStat stat = call.getArgument(0);
            if (stat == SkillStat.prop) {
                return CERTAIN;
            }
            return stat == SkillStat.y && (Integer) call.getArgument(1) == Ren.HEXA_WISH_UNENDING ? WISH_COUNT : 0;
        });
        Item weapon = mock(Item.class);
        when(weapon.getItemId()).thenReturn(REN_WEAPON);
        when(chr.getEquippedItemByBodyPart(any(BodyPart.class))).thenReturn(weapon);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        when(chr.getField()).thenReturn(mock(Field.class));
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        tsm.putCharacterStatValue(SpiritAwakeningStack, new Option(STRIKES_LEFT, Ren.SOUL_IMMEASURABLE, 0), true);
        tsm.putCharacterStatValue(RenPlumSwordEx, new Option(0, Ren.THOUSAND_BLOSSOM_FLURRY_EX, 0), true);
        tsm.putCharacterStatValue(RenSpiritSwordExStack, new Option(WISH_COUNT - 1, Ren.HEXA_WISH_UNENDING, 0), true);
        tsm.sendSetStatPacket();
        ren = new Ren(chr);
        when(chr.getJobHandler()).thenReturn(ren);
    }

    private List<Integer> sentAfterAHit(int skillId) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        MobAttackInfo mob = new MobAttackInfo();
        mob.mobId = HIT_MOB;
        attack.mobAttackInfo = new ArrayList<>(List.of(mob));
        org.mockito.Mockito.clearInvocations(chr);
        ren.hitProcs(attack);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        extraSkillMains = sent.getAllValues().stream()
                .filter(p -> p.getHeader() == OutHeader.REGISTER_EXTRA_SKILL.getValue())
                .map(p -> ByteBuffer.wrap(p.getData(), HEADER_BYTES, Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).getInt())
                .toList();
        return sent.getAllValues().stream().map(OutPacket::getHeader).toList();
    }

    private static List<Integer> headers(OutHeader... headers) {
        return Stream.of(headers).map(h -> (int) h.getValue()).toList();
    }

    @Test
    public void theRequestComesAfterSpiritStrikeAndBeforeTheOtherProcs() {
        List<Integer> sent = sentAfterAHit(Ren.PLUM_BLOSSOM_SWORD_SLICE);
        List<Integer> expected = headers(OutHeader.REGISTER_EXTRA_SKILL, OutHeader.FINAL_ATTACK_REQUEST,
                OutHeader.REGISTER_EXTRA_SKILL, OutHeader.REGISTER_EXTRA_SKILL, OutHeader.USER_BONUS_ATTACK_REQUEST);
        Assert.assertEquals(expected, sent.subList(0, expected.size()));
    }

    @Test
    public void aFinalImugiTechniqueMakesNoSpiritStrikeAndResetsTheWishCountBeforeTheStats() {
        List<Integer> sent = sentAfterAHit(Ren.HEXA_YEARS_UNCOUNTED);
        List<Integer> expected = headers(OutHeader.SKILL_CHAIN_RESULT, OutHeader.REGISTER_EXTRA_SKILL,
                OutHeader.FINAL_ATTACK_REQUEST, OutHeader.REGISTER_EXTRA_SKILL, OutHeader.REGISTER_EXTRA_SKILL,
                OutHeader.USER_BONUS_ATTACK_REQUEST, OutHeader.TEMPORARY_STAT_RESET, OutHeader.TEMPORARY_STAT_SET);
        Assert.assertEquals(expected, sent);
    }

    @Test
    public void serpentsFangMakesNoRequestAndNoProc() {
        List<Integer> sent = sentAfterAHit(Ren.HEXA_SERPENT_FANG);
        for (int header : headers(OutHeader.FINAL_ATTACK_REQUEST, OutHeader.REGISTER_EXTRA_SKILL,
                OutHeader.USER_BONUS_ATTACK_REQUEST)) {
            Assert.assertFalse(sent.contains(header));
        }
    }

    @Test
    public void bladeOfTheUnboundHeartSwordsMakeNoRequestAndNoSpiritStrike() {
        List<Integer> sent = sentAfterAHit(Ren.BLADE_OF_THE_UNBOUND_HEART);
        Assert.assertFalse(sent.contains((int) OutHeader.FINAL_ATTACK_REQUEST.getValue()));
        Assert.assertEquals(List.of(Ren.HEXA_WISH_UNENDING_BLAST, Ren.SOUL_IMMEASURABLE), extraSkillMains);
    }
}
