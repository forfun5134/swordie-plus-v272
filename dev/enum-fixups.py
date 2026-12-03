"""Hand-written corrections for the net.swordie.ms.enums port.

The 59 enums with method bodies were generated from the Java by a one-off
converter and then finished by hand.  This script records what the mechanical
translation could not get right, so the result can be reproduced and reviewed:

    python3 dev/enum-fixups.py

Every rule is idempotent (running it twice is a no-op) and every rule is a
faithful translation of the Java source.  Anything the script prints as
"pattern not found" means the Kotlin no longer needs that rule, which is the
normal case once a file has been fixed by hand.

The Java sources are gone from src/main/java/net/swordie/ms/enums; see
docs/kotlin-toolchain.md for how the port was compiled and verified.
"""
import re

E = 'src/main/kotlin/net/swordie/ms/enums/'


def edit(name, pairs):
    p = E + name + '.kt'
    s = open(p).read()
    for a, b in pairs:
        if a not in s:
            print(f'!! {name}: pattern not found: {a[:60]!r}')
        s = s.replace(a, b)
    open(p, 'w').write(s)


edit('RuneType', [
    ('    fun getVal(): Byte = v\n', '    fun getVal(): Byte = v.toByte()\n'),
    ('    fun isInClient(): Boolean = val >= 0',
     '    fun isInClient(): Boolean = v >= 0'),
    ("""        fun spawnable(): List<RuneType>? = Arrays.stream(values()).filter(RuneType::isInClient).filter(rt -> rt != Contact)
                    .toList()""",
     """        fun spawnable(): List<RuneType> = values().filter { it.isInClient() && it != Contact }"""),
])

edit('ScrollStat', [
    ("""        fun getScrollStatByString(name: String): ScrollStat? = Arrays.stream(values()).filter(ss -> ss.toString().equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(null)""",
     """        fun getScrollStatByString(name: String): ScrollStat? = values().firstOrNull { it.name.equals(name, ignoreCase = true) }"""),
    ("""        fun getRandStats(): Array<EquipBaseStat> = arrayOf(iStr, iDex, iInt, iLuk, iMaxHP, iMaxMP, iPAD, iMAD, iDEF)""",
     """        fun getRandStats(): Array<EquipBaseStat> = arrayOf(
            EquipBaseStat.iStr, EquipBaseStat.iDex, EquipBaseStat.iInt, EquipBaseStat.iLuk,
            EquipBaseStat.iMaxHP, EquipBaseStat.iMaxMP, EquipBaseStat.iPAD, EquipBaseStat.iMAD, EquipBaseStat.iDEF,
        )"""),
    ('incSTR -> iStr', 'incSTR -> EquipBaseStat.iStr'),
    ('incDEX -> iDex', 'incDEX -> EquipBaseStat.iDex'),
    ('incINT -> iInt', 'incINT -> EquipBaseStat.iInt'),
    ('incLUK -> iLuk', 'incLUK -> EquipBaseStat.iLuk'),
    ('incPAD -> iPAD', 'incPAD -> EquipBaseStat.iPAD'),
    ('incMAD -> iMAD', 'incMAD -> EquipBaseStat.iMAD'),
    ('incPDD -> iDEF', 'incPDD -> EquipBaseStat.iDEF'),
    ('incMHP -> iMaxHP', 'incMHP -> EquipBaseStat.iMaxHP'),
    ('incMMP -> iMaxMP', 'incMMP -> EquipBaseStat.iMaxMP'),
    ('incSpeed, speed -> iSpeed', 'incSpeed, speed -> EquipBaseStat.iSpeed'),
    ('incJump -> iJump', 'incJump -> EquipBaseStat.iJump'),
    ('incReqLevel -> iReduceReq', 'incReqLevel -> EquipBaseStat.iReduceReq'),
])

# `(x & y) != 0` compares against the literal 0: the Java long/byte mix widens, Kotlin does not
edit('DBChar', [
    ('(mask & get()) != 0', '(mask and get()) != 0L'),
    ('(mask.get() & get()) != 0', '(mask.get() and get()) != 0L'),
])

edit('SpecStat', [
    ("""        fun getSpecStatByName(name: String): SpecStat = if ("int".equals(name, ignoreCase = true)) inte else Arrays.stream(values()).filter(ss -> ss.toString().equalsIgnoreCase(name.toLowerCase())). findFirst(). orElse(null)""",
     """        fun getSpecStatByName(name: String): SpecStat? =
            if ("int".equals(name, ignoreCase = true)) inte
            else values().firstOrNull { it.name.equals(name, ignoreCase = true) }"""),
])

edit('ItemGrade', [
    # `operator '==' cannot be applied to 'Short' and 'Int'` in the grade comparisons
    ('fun getGradeByVal(grade: Int): ItemGrade?', 'fun getGradeByVal(grade: Int): ItemGrade?'),
])

edit('CashItemType', [
    ("""        fun v271FromV272(type: Byte): Byte = if (type >= 0x36 && type <= 0x4c) (type - 1).toByte(); if (type == 0x78 || type == 0x7a) return (type - 7).toByte() else type""",
     """        fun v271FromV272(type: Byte): Byte = when {
            type >= 0x36 && type <= 0x4c -> (type - 1).toByte()
            type == 0x78 || type == 0x7a -> (type - 7).toByte()
            else -> type
        }"""),
])

# BaseStat keeps two static lists the Java fills once
b = E + 'BaseStat.kt'
t = open(b).read()
if 'val mainStats: List<BaseStat>' not in t:
    t = t.replace("""        @JvmStatic
        fun getMainStats(): List<BaseStat> = mainStats""",
"""        @JvmField
        val mainStats: List<BaseStat> = listOf(str, dex, inte, luk)

        @JvmStatic
        fun getMainStats(): List<BaseStat> = mainStats""")
    t = t.replace("""        @JvmStatic
        fun getMainStatsPerc(): List<BaseStat> = mainStatsR""",
"""        @JvmField
        val mainStatsR: List<BaseStat> = listOf(strR, dexR, intR, lukR)

        @JvmStatic
        fun getMainStatsPerc(): List<BaseStat> = mainStatsR""")
    open(b, 'w').write(t)

# BaseStat's `when (ctsArg)` arms were qualified one label short
b = E + 'BaseStat.kt'
t = open(b).read()
t = re.sub(r'^(\s+)((?:[A-Z]\w*, )*[A-Z]\w*)( -> )', lambda m: m.group(1) + ', '.join('CharacterTemporaryStat.' + x.strip() for x in m.group(2).split(',')) + m.group(3), t, flags=re.M)
open(b, 'w').write(t)

# imports the emitter cannot infer from the Java's single-type imports
IMPORTS = {
    'BaseStat': [
        'net.swordie.ms.client.character.skills.Option',
        'net.swordie.ms.client.character.skills.info.ToBaseStat',
        'net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat',
    ],
    'TSIndex': ['net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat'],
    'DailyEntry': ['net.swordie.ms.constants.QuestConstants'],
    'InvType': ['net.swordie.ms.constants.ItemConstants'],
}

for cls, imports in IMPORTS.items():
    p = E + cls + '.kt'
    t = open(p).read()
    if any(f'import {i}' in t for i in imports):
        continue
    head = 'package net.swordie.ms.enums\n'
    body = t[len(head):]
    t = head + '\n' + ''.join(f'import {i}\n' for i in imports) + body
    open(p, 'w').write(t)

# ItemGrade: `getVal()` is a short in the Java; the comparisons take ints
b = E + 'ItemGrade.kt'
t = open(b).read()
t = t.replace('values().firstOrNull { it.getVal() == grade }', 'values().firstOrNull { it.getVal().toInt() == grade }')
t = t.replace('it.getVal() == Math.abs(option)', 'it.getVal().toInt() == Math.abs(option)')
open(b, 'w').write(t)

# DBChar compares a long flag with the literal 0
b = E + 'DBChar.kt'
t = open(b).read()
t = re.sub(r'\)\s*!=\s*0L*', ') != 0L', t)
open(b, 'w').write(t)

# DimensionalMirrorType javadoc refers to a member with {@link}; keep it prose
b = E + 'DimensionalMirrorType.kt'
t = open(b).read()
t = t.replace('{@link #SLOTS}', 'SLOTS')
open(b, 'w').write(t)

# a `Byte` getter compared with an `Int` parameter: widen the getter like Java does
import glob, re
for p in glob.glob(E + '*.kt'):
    t = open(p).read()
    n = t
    n = re.sub(r'(\w+(?:\.\w+)*)\.getVal\(\) == (`?\w+`?)', r'\1.getVal().toInt() == \2', n)
    n = re.sub(r'(`?\w+`?) == (\w+(?:\.\w+)*)\.getVal\(\)(?!\.toInt)', r'\1 == \2.getVal().toInt()', n)
    if n != t:
        open(p, 'w').write(n)

# `name` shadows Enum.name
b = E + 'DimensionalMirrorType.kt'
t = open(b).read()
t = re.sub(r'private val name_*: String,', 'private val name_: String,', t)
t = re.sub(r'fun getName\(\): String = name_*', 'fun getName(): String = name_', t)
open(b, 'w').write(t)

# ItemGrade's fixed-point getter lost its body
b = E + 'ItemGrade.kt'
t = open(b).read()
t = t.replace('    fun getVal(): Short = val.toShort()', '    fun getVal(): Short = v.toShort()')
open(b, 'w').write(t)

b = E + 'DBChar.kt'
t = open(b).read()
t = re.sub(r'\)\s*!=\s*0L*', ') != 0L', t)
open(b, 'w').write(t)

b = E + 'CashItemType.kt'
t = open(b).read()
t = t.replace('&& it.v == type }', '&& it.v == type.toInt() }')
open(b, 'w').write(t)

b = E + 'DimensionalMirrorType.kt'
t = open(b).read()
if 'val SLOTS' not in t:
    t = t.replace("""    companion object {
        @JvmStatic
        fun getBySlot""",
"""    companion object {
        /** Card slot -> destination; slot 0 is the locked Dimensional Battleground card (no destination). */
        @JvmField
        val SLOTS = arrayOf(DimensionalBattleground, GrandAthenaeum, PartyQuestEntrance)

        @JvmStatic
        fun getBySlot""")
    open(b, 'w').write(t)

# ItemGrade passes shorts where the lookup takes an int
b = E + 'ItemGrade.kt'
t = open(b).read()
t = t.replace('var firstGrade = getGradeByVal(first)', 'var firstGrade = getGradeByVal(first.toInt())')
t = t.replace('var other = getGradeByVal(second)', 'var other = getGradeByVal(second.toInt())')
t = t.replace('var arg = getGradeByVal(value)', 'var arg = getGradeByVal(value.toInt())')
open(b, 'w').write(t)

# ---- general fixes -------------------------------------------------------
for p in glob.glob(E + '*.kt'):
    t = open(p).read(); n = t
    # `values()` is a Kotlin Array
    n = n.replace('values().length', 'values().size')
    # Kotlin cannot compare an Int with a Byte
    n = re.sub(r'\.getVal\(\) == (`?\w+`?)(?!\.)', r'.getVal().toInt() == \1', n)
    n = re.sub(r'(`?\w+`?) == (\w+(?:\.\w+)*)\.getVal\(\)(?!\.toInt)', r'\1.toInt() == \2.getVal().toInt()', n)
    n = re.sub(r'(\.toInt\(\))+', '.toInt()', n)
    # enums cannot declare their own toString()
    n = n.replace('    fun toString(): String =', '    override fun toString(): String =')
    if n != t: open(p, 'w').write(n)

# ---- targeted fixes ------------------------------------------------------
def fix(name, pairs):
    p = E + name + '.kt'
    t = open(p).read()
    for a, b in pairs:
        t = t.replace(a, b)
    open(p, 'w').write(t)

fix('AndroidEmoteType', [
    ('fun fromId(id: Int): AndroidEmoteType = values().firstOrNull { type.id == id }',
     'fun fromId(id: Int): AndroidEmoteType? = values().firstOrNull { it.id == id }'),
])
fix('ExtraSystemType', [
    ('fun getByVal(value: Int): ExtraSystemType = values().firstOrNull { type.value == value }',
     'fun getByVal(value: Int): ExtraSystemType? = values().firstOrNull { it.value == value }'),
])
fix('CashItemType', [
    ('type >= 0x36 && type <= 0x4c -> (type - 1).toByte()',
     'type.toInt() >= 0x36 && type.toInt() <= 0x4c -> (type - 1).toByte()'),
    ('type == 0x78 || type == 0x7a -> (type - 7).toByte()',
     'type.toInt() == 0x78 || type.toInt() == 0x7a -> (type - 7).toByte()'),
])
fix('Stat', [
    ('fun getByVal(stat: Int): Stat? = values().firstOrNull { it.v == (stat & 0xFFFFFFFFL) }',
     'fun getByVal(stat: Int): Stat? = values().firstOrNull { it.v == (stat.toLong() and 0xFFFFFFFFL) }'),
    ('if ((stat.getVal().and(mask)) != 0)', 'if ((stat.getVal() and mask.toLong()) != 0L)'),
])
# the remaining `Int == Byte` comparisons: widen both sides
for name in ['EquipmentEnchantType','GolluxDifficultyType','InGameDirectionEventType','MapTransferType',
             'MessageType','MiniRoomAction','QuestType','RuneType','StealMemoryType','StylishKillType']:
    p = E + name + '.kt'
    t = open(p).read()
    n = re.sub(r'(\w+(?:\.\w+)*)\.v == (`?\w+`?)', r'\1.v == \2.toInt()', t)
    n = re.sub(r'(\w+(?:\.\w+)*)\.getVal\(\) == (`?\w+`?)', r'\1.getVal().toInt() == \2.toInt()', n)
    if n != t: open(p, 'w').write(n)

fix('BaseStat', [
    ('    fun getAllStatVar(): BaseStat = when (this) {\n    }',
     """    fun getAllStatVar(): BaseStat = when (this) {
        str, dex, inte, luk -> allStat
        strR, dexR, intR, lukR -> allStatR
        else -> null
    }"""),
    ('        @JvmStatic\n        @JvmField\n        val mainStats', '        @JvmField\n        val mainStats'),
    ('        @JvmStatic\n        @JvmField\n        val mainStatsR', '        @JvmField\n        val mainStatsR'),
    # `Char` here is net.swordie.ms.client.character.Char, not kotlin.Char
    ('chr: Char', 'chr: net.swordie.ms.client.character.Char'),
])
fix('DimensionalMirrorType', [
    ('net.swordie.ms.loaders.FieldData.getFieldInfoById(warpTo)',
     'net.swordie.ms.loaders.FieldData.getFieldInfoById(warpTo)'),
    ('slot >= SLOTS.length', 'slot >= SLOTS.size'),
])

fix('ExtraSystemType', [
    ('values().firstOrNull { it.value == value }', 'values().firstOrNull { it.v == value }'),
])
fix('FieldType', [
    ('values().firstOrNull { it.value == value }', 'values().firstOrNull { it.v == value }'),
])

# ExpIncreaseInfoFlags fields are `long`
b = E + 'ExpIncreaseInfoFlags.kt'
t = open(b).read()
if 'internal var v: Long' in t or 'internal val v: Long' in t:
    head, sep, tail = t.partition('    ;\n')
    if not sep:
        head, sep, tail = t.partition(';\n')
    assert sep, 'ExpIncreaseInfoFlags: constant list terminator not found'
    def lit(m):
        v = m.group(1)
        if v.endswith('L'): return v
        if v.endswith(').toInt()'): return '(' + v[:-len(').toInt()')] + 'UL).toLong()'
        return v + 'L'
    head = re.sub(r'\(?\(?(0x[0-9A-Fa-f]+)\)?\.toInt\(\)\)?', lambda m: '(' + m.group(1) + 'UL).toLong()', head)
    head = re.sub(r'(?<![\wL.])(0x[0-9A-Fa-f]+|\d+)(?=[,)])', lambda m: m.group(1) + 'L', head)
    head = head.replace('))L', '))')
    open(b, 'w').write(head + sep + tail)

fix('GolluxDifficultyType', [
    ('fun getByVal(`val`: Byte): GolluxDifficultyType? = values().firstOrNull { it.getVal().toInt() == `val` }',
     'fun getByVal(`val`: Byte): GolluxDifficultyType? = values().firstOrNull { it.getVal().toInt() == `val`.toInt() }'),
])

fix('InvType', [
    ("""        fun getInvTypeByString(subMap: String): InvType = when (subMap) {
            else -> res
        }""",
     """        fun getInvTypeByString(subMap: String): InvType? {
            val lower = subMap.lowercase()
            return when (lower) {
                "cash", "pet" -> CASH
                "consume", "special", "use" -> CONSUME
                "etc" -> ETC
                "install", "setup" -> INSTALL
                "eqp", "equip" -> EQUIP
                "dec" -> DEC
                else -> {
                    LogManager.getLogger(InvType::class.java).error("Unknown InvType string " + lower)
                    null
                }
            }
        }"""),
    ('import net.swordie.ms.constants.ItemConstants',
     'import net.swordie.ms.constants.ItemConstants\nimport org.apache.logging.log4j.LogManager'),
])

fix('InvType', [('import org.apache.logging.log4j.LogManager\n', '')])
# every `Char` in BaseStat is the server's character class
b = E + 'BaseStat.kt'
t = open(b).read()
if 'import net.swordie.ms.client.character.Char as CChar' not in t:
    t = t.replace('import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat',
                  'import net.swordie.ms.client.character.Char as CChar\nimport net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat')
t = t.replace('nnet.swordie.ms.client.character.Char', 'CChar')
t = re.sub(r'(?<!as )net\.swordie\.ms\.client\.character\.Char(?!\s+as)', 'CChar', t)
open(b, 'w').write(t)

b = E + 'BaseStat.kt'
t = open(b).read()
t = t.replace('    fun getAllStatVar(): BaseStat = when (this) {\n        str, dex, inte, luk -> allStat',
              '    fun getAllStatVar(): BaseStat? = when (this) {\n        str, dex, inte, luk -> allStat')
open(b, 'w').write(t)

# `Int == Byte` where the left side is an Int field
for name in ['MapTransferType','StealMemoryType','StylishKillType']:
    p2 = E + name + '.kt'
    t = open(p2).read()
    t = re.sub(r'\.getVal\(\)\.toInt\(\) == (`?\w+`?)', r'.getVal().toInt() == \1.toInt()', t)
    open(p2, 'w').write(t)

fix('ResolutionType', [('    fun toString(): String? = when (this) {',
                        '    override fun toString(): String = when (this) {')])

# LogManager import was dropped by the ambiguous-import fix
fix('InvType', [('import net.swordie.ms.constants.ItemConstants',
                 'import net.swordie.ms.constants.ItemConstants\nimport org.apache.logging.log4j.LogManager')])

fix('ResolutionType', [('        else -> null\n    }\n\n    companion object {', '        else -> "0"\n    }\n\n    companion object {')])
fix('MaplePlannerTab', [
    ('internal val schedulerTab: String\n', 'internal val schedulerTab: String?\n'),
    ('fun getSchedulerTab(): String = schedulerTab', 'fun getSchedulerTab(): String? = schedulerTab'),
])
fix('TSIndex', [('characterTemporaryStats.add(getCTSFromTwoStatIndex(i))',
                 'getCTSFromTwoStatIndex(i)?.let { characterTemporaryStats.add(it) }')])

p2 = E + 'ItemGrade.kt'
t = open(p2).read()
t = re.sub(r'(itemGrade = values\(\)\.firstOrNull \{ it\.v == Math\.abs\(option\) \})( \?: None)+', r'\1 ?: None', t)
open(p2, 'w').write(t)

# WeatherEffNoticeType's cached table is hand-written below if it is missing
p2 = E + 'WeatherEffNoticeType.kt'
t = open(p2).read()
if 'private val UNFORCED' not in t:
    t = t.replace("""        fun isForced(type: Int): Boolean""",
"""        private val UNFORCED: java.util.function.Supplier<Set<Int>> =
            net.swordie.ms.loaders.DataTable.cached<Set<Int>>("weather-notice-unforced") { t: net.swordie.ms.loaders.DataTable ->
                t.rows().map { r: net.swordie.ms.loaders.DataTable.Row -> r.i("type") }.toSet()
            }

        @JvmStatic
        fun isForced(type: Int): Boolean""")
    open(p2, 'w').write(t)

# ---- final convergence ---------------------------------------------------
for p in glob.glob(E + '*.kt'):
    t = open(p).read()
    n = re.sub(r'(\.toInt\(\)){2,}', '.toInt()', t)
    n = re.sub(r'( \?: None){2,}', ' ?: None', n)
    if n != t: open(p, 'w').write(n)
