package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.ReefMapId
import com.example.ui.theme.BiolumeCyan
import com.example.ui.theme.CoralPink
import com.example.ui.theme.CryoIce
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.MagmaOrange
import com.example.ui.theme.PearlGold
import com.example.ui.theme.ToxicLime
import com.example.ui.theme.VioletAbyss

enum class TileType {
    REEF,
    PATH,
    VENT,
    TIDAL_FLAT,
    SPAWN,
    CORE
}

enum class TidePhase(
    val title: String,
    val shortTitle: String,
    val description: String,
    val enemySpeedMult: Float,
    val eelDamageMult: Float,
    val buildDiscountOnFlats: Float
) {
    LOW_TIDE(
        title = "Отлив",
        shortTitle = "Отлив",
        description = "Течение слабеет (-12% скорости врагов). Отмели обнажены: постройка на них на 20% дешевле.",
        enemySpeedMult = 0.88f,
        eelDamageMult = 0.95f,
        buildDiscountOnFlats = 0.20f
    ),
    SLACK_WATER(
        title = "Штиль",
        shortTitle = "Штиль",
        description = "Спокойная вода. Идеальные условия для роста жемчуга (+20% дохода ферм).",
        enemySpeedMult = 1.0f,
        eelDamageMult = 1.0f,
        buildDiscountOnFlats = 0.0f
    ),
    HIGH_TIDE(
        title = "Штормовой Прилив",
        shortTitle = "Прилив",
        description = "Враги плывут на 22% быстрее, но Угорь-Катушка бьёт на +40% сильнее и чаще всплывает дрейф-жемчуг!",
        enemySpeedMult = 1.22f,
        eelDamageMult = 1.40f,
        buildDiscountOnFlats = 0.0f
    );

    fun next(): TidePhase = when (this) {
        LOW_TIDE -> SLACK_WATER
        SLACK_WATER -> HIGH_TIDE
        HIGH_TIDE -> LOW_TIDE
    }
}

enum class TargetPriority(val label: String) {
    FIRST("Первый"),
    STRONG("Сильный"),
    CLOSE("Ближний"),
    WEAK("Слабый");

    fun next(): TargetPriority = entries[(ordinal + 1) % entries.size]
}

enum class TowerBranch {
    NONE,
    BRANCH_A,
    BRANCH_B
}

data class BranchInfo(
    val title: String,
    val subtitle: String,
    val cost: Int
)

enum class TowerType(
    val title: String,
    val shortName: String,
    val roleTag: String,
    val cost: Int,
    val baseDamage: Float,
    val baseRange: Float,
    val baseFireRate: Float,
    val accentColor: Color,
    val description: String,
    val branchA: BranchInfo,
    val branchB: BranchInfo
) {
    HARPOON_ANEMONE(
        title = "Гарпун-Актиния",
        shortName = "Актиния",
        roleTag = "Токсин / DPS",
        cost = 75,
        baseDamage = 19f,
        baseRange = 2.65f,
        baseFireRate = 1.35f,
        accentColor = CoralPink,
        description = "Скорострельная башня, накладывающая стакающийся Нейротоксин (пробивает броню и снижает лечение).",
        branchA = BranchInfo("Снайпер-Наутилус", "Огромная дальность и криты x2.4 по боссам и броне", 155),
        branchB = BranchInfo("Рой Стрекателей", "Выпускает 3 ядовитых гарпуна за залп по разным целям", 150)
    ),
    VOLTAIC_EEL(
        title = "Угорь-Катушка",
        shortName = "Угорь",
        roleTag = "Цепная молния",
        cost = 110,
        baseDamage = 26f,
        baseRange = 2.55f,
        baseFireRate = 0.92f,
        accentColor = BiolumeCyan,
        description = "Бьёт цепной молнией по 3 врагам (+40% урона в Прилив, игнорирует броню крабов).",
        branchA = BranchInfo("Тесла-Скат", "Молния перескакивает на 6 целей и микро-оглушает быстрых", 175),
        branchB = BranchInfo("Плазменный Разряд", "Разгоняемый луч по 1 гиганту: урон растёт до x3.2", 180)
    ),
    MAELSTROM_SIPHON(
        title = "Водоворот-Сифон",
        shortName = "Водоворот",
        roleTag = "Отброс / Контроль",
        cost = 120,
        baseDamage = 14f,
        baseRange = 2.15f,
        baseFireRate = 0.65f,
        accentColor = Color(0xFF38BDF8),
        description = "Создаёт вихрь: замедляет всех врагов, раскрывает невидимок вплотную и отбрасывает назад по течению!",
        branchA = BranchInfo("Грави-Воронка", "Срезает 40% брони и держит врагов в мощном замедлении", 165),
        branchB = BranchInfo("Штормовой Выброс", "Сильный импульс откатывает целые стаи назад по маршруту", 175)
    ),
    PEARL_FARM(
        title = "Моллюск-Ферма",
        shortName = "Ферма",
        roleTag = "Фарм 💧 и 🦪",
        cost = 95,
        baseDamage = 0f,
        baseRange = 1.6f,
        baseFireRate = 0.25f,
        accentColor = PearlGold,
        description = "Генерирует Эссенцию каждые 4с и выращивает Абиссальный Жемчуг в конце волны. На источниках +50%!",
        branchA = BranchInfo("Золотая Раковина", "Огромный приток Эссенции и +6% к лимиту процентов", 140),
        branchB = BranchInfo("Инкубатор Криля", "x2 добыча Жемчуга + запускает боевых дронов-крилей!", 160)
    ),
    CRYO_JELLY(
        title = "Крио-Медуза",
        shortName = "Медуза",
        roleTag = "Хрупкость / AoE",
        cost = 105,
        baseDamage = 18f,
        baseRange = 2.5f,
        baseFireRate = 0.78f,
        accentColor = CryoIce,
        description = "Запускает ледяной рассол: замедляет на 40% и делает врагов Хрупкими (+30% входящего урона).",
        branchA = BranchInfo("Ледник-Кальмар", "Каждый 3-й выстрел намертво замораживает область на 1.5с", 160),
        branchB = BranchInfo("Кислотный Туман", "Оставляет лужи рассола, разъедающие % от макс. HP врага", 165)
    ),
    MORTAR_CRAB(
        title = "Мортира-Краб",
        shortName = "Мортира",
        roleTag = "Артиллерия / Кипение",
        cost = 140,
        baseDamage = 52f,
        baseRange = 3.7f,
        baseFireRate = 0.44f,
        accentColor = MagmaOrange,
        description = "Дальнобойные термальные снаряды с большим сплешем. Поджигают Кипением (блок регенерации) и бьют невидимок.",
        branchA = BranchInfo("Вулканический Каньон", "Создаёт лавовые разломы на дне, сжигающие проходящие волны", 190),
        branchB = BranchInfo("Сейсмическая Клешня", "Огромный сплеш, оглушает врагов и вдвое сильнее бьёт щиты", 195)
    ),
    RESONANCE_CORAL(
        title = "Полип-Резонатор",
        shortName = "Полип",
        roleTag = "Аура / Детектор",
        cost = 115,
        baseDamage = 0f,
        baseRange = 2.35f,
        baseFireRate = 1.0f,
        accentColor = KelpEmerald,
        description = "Связывается лучами с соседними башнями: +22% скорости атаки, +15% дальности, +50% фермам и раскрытие невидимок!",
        branchA = BranchInfo("Симбиоз Глубин", "+40% скорости атаки и 20% шанс крита связанным башням", 165),
        branchB = BranchInfo("Сияние Бездны", "Огромный радиус детекции невидимок и +35% к эффектам дебаффов", 160)
    );

    fun upgradeToLv2Cost(): Int = (cost * 0.85f).toInt()
}

enum class MonsterType(
    val title: String,
    val baseHp: Float,
    val baseSpeed: Float,
    val armor: Float,
    val shieldRatio: Float,
    val essenceReward: Int,
    val pearlChance: Float,
    val coreDamage: Int,
    val accentColor: Color,
    val isCloaked: Boolean = false,
    val regenPerSec: Float = 0f,
    val splitsOnDeath: Boolean = false,
    val canDive: Boolean = false,
    val knockbackImmune: Boolean = false,
    val isBoss: Boolean = false,
    val traitDescription: String
) {
    PIRANHA(
        title = "Пиранья-Спринтер",
        baseHp = 44f,
        baseSpeed = 1.75f,
        armor = 0f,
        shieldRatio = 0f,
        essenceReward = 9,
        pearlChance = 0.02f,
        coreDamage = 1,
        accentColor = Color(0xFF4ADE80),
        traitDescription = "Быстрый стайный хищник. Ускоряется в Штормовой Прилив."
    ),
    BASALT_CRAB(
        title = "Панцирный Краб",
        baseHp = 130f,
        baseSpeed = 0.92f,
        armor = 0.45f,
        shieldRatio = 0f,
        essenceReward = 15,
        pearlChance = 0.05f,
        coreDamage = 2,
        accentColor = Color(0xFFFB923C),
        traitDescription = "45% физической брони. Уязвим к Угрю-Катушке, Токсину и Грави-Воронке."
    ),
    PHANTOM_ANGLER(
        title = "Призрачный Удильщик",
        baseHp = 88f,
        baseSpeed = 1.32f,
        armor = 0.1f,
        shieldRatio = 0f,
        essenceReward = 16,
        pearlChance = 0.08f,
        coreDamage = 2,
        accentColor = VioletAbyss,
        isCloaked = true,
        traitDescription = "Невидим для большинства башен! Нужен Полип-Резонатор, Водоворот или сплеш Мортиры."
    ),
    REGEN_KRAKENLING(
        title = "Реген-Осьминог",
        baseHp = 165f,
        baseSpeed = 1.05f,
        armor = 0.1f,
        shieldRatio = 0f,
        essenceReward = 18,
        pearlChance = 0.07f,
        coreDamage = 2,
        accentColor = Color(0xFFE879F9),
        regenPerSec = 0.055f,
        traitDescription = "Восстанавливает 5.5% HP/сек. Контрится Кипением Мортиры и Токсином Актинии."
    ),
    BROOD_JELLY(
        title = "Медуза-Матка",
        baseHp = 145f,
        baseSpeed = 0.98f,
        armor = 0f,
        shieldRatio = 0f,
        essenceReward = 14,
        pearlChance = 0.08f,
        coreDamage = 2,
        accentColor = Color(0xFFF472B6),
        splitsOnDeath = true,
        traitDescription = "После гибели распадается на 3 быстрых медуз-мальков! Нужен AoE-контроль."
    ),
    JELLY_SPAWN(
        title = "Медуза-Малёк",
        baseHp = 32f,
        baseSpeed = 1.95f,
        armor = 0f,
        shieldRatio = 0f,
        essenceReward = 4,
        pearlChance = 0.01f,
        coreDamage = 1,
        accentColor = Color(0xFFFBCFE8),
        traitDescription = "Появляется из Медузы-Матки и стремительно рвётся к Сердцу Рифа."
    ),
    SHIELD_MANTA(
        title = "Электрический Скат",
        baseHp = 155f,
        baseSpeed = 1.28f,
        armor = 0.15f,
        shieldRatio = 0.55f,
        essenceReward = 22,
        pearlChance = 0.10f,
        coreDamage = 2,
        accentColor = BiolumeCyan,
        traitDescription = "Прикрыт мощным Био-Щитом, поглощающим урон. Ускоряет плывущих рядом монстров."
    ),
    PHASE_DIVER(
        title = "Ныряющий Наутилус",
        baseHp = 180f,
        baseSpeed = 1.18f,
        armor = 0.25f,
        shieldRatio = 0f,
        essenceReward = 24,
        pearlChance = 0.11f,
        coreDamage = 2,
        accentColor = Color(0xFF818CF8),
        canDive = true,
        traitDescription = "Периодически ныряет на глубину на 1.3с, становясь неуязвимым и ускоряясь."
    ),
    TRENCH_JUGGERNAUT(
        title = "Гидро-Голем",
        baseHp = 420f,
        baseSpeed = 0.68f,
        armor = 0.40f,
        shieldRatio = 0.25f,
        essenceReward = 35,
        pearlChance = 0.18f,
        coreDamage = 4,
        accentColor = Color(0xFFF59E0B),
        knockbackImmune = true,
        traitDescription = "Иммунитет к отбрасыванию, тяжёлая броня и щит. Требует фокуса и Хрупкости."
    ),
    LEVIATHAN_BOSS(
        title = "Левиафан Бездны",
        baseHp = 1550f,
        baseSpeed = 0.56f,
        armor = 0.30f,
        shieldRatio = 0.35f,
        essenceReward = 140,
        pearlChance = 1.0f,
        coreDamage = 8,
        accentColor = Color(0xFFFF3D71),
        knockbackImmune = true,
        isBoss = true,
        traitDescription = "Босс глубины! Призывает свиту пираний, восстанавливает щит и приносит богатый жемчуг."
    )
}

enum class AbilityType(
    val title: String,
    val shortTitle: String,
    val baseCooldownSec: Float,
    val accentColor: Color,
    val description: String
) {
    TIDAL_UNDERTOW(
        title = "Цунами-Откат",
        shortTitle = "Откат",
        baseCooldownSec = 26f,
        accentColor = BiolumeCyan,
        description = "Отбрасывает всех монстров назад по течению, замораживает на 2.5с и наносит урон."
    ),
    BIOLUME_OVERCHARGE(
        title = "Био-Перегрузка",
        shortTitle = "Разгон",
        baseCooldownSec = 30f,
        accentColor = PearlGold,
        description = "Все башни на 6 секунд получают +65% скорости атаки и +20% урона."
    ),
    TIDE_SHIFT(
        title = "Смена Прилива",
        shortTitle = "Прилив",
        baseCooldownSec = 18f,
        accentColor = KelpEmerald,
        description = "Мгновенно переключает фазу прилива и порождает 2 дрейфующие жемчужины!"
    )
}

enum class AbyssalRelic(
    val title: String,
    val description: String,
    val accentColor: Color
) {
    SUPERCONDUCTOR(
        title = "Сверхпроводимость",
        description = "Угорь-Катушка бьёт по +2 доп. целям и наносит +35% урона по Хрупким врагам.",
        accentColor = BiolumeCyan
    ),
    OYSTER_GREED(
        title = "Жадность Моллюска",
        description = "Лимит процентов между волнами +70💧, а Моллюск-Фермы приносят +35% Эссенции.",
        accentColor = PearlGold
    ),
    TOXIC_PLANKTON(
        title = "Токсичный Планктон",
        description = "Убитые враги с Нейротоксином взрываются, нанося 22% своего макс. HP вокруг.",
        accentColor = ToxicLime
    ),
    TIDAL_FURY(
        title = "Приливная Ярость",
        description = "Во время Штормового Прилива ВСЕ башни получают +30% скорости атаки и урона.",
        accentColor = Color(0xFF38BDF8)
    ),
    CRYO_SHATTER(
        title = "Ледяной Раскол",
        description = "Хрупкость от Крио-Медуз усиливается до +55% входящего урона.",
        accentColor = CryoIce
    ),
    THERMAL_RESONANCE(
        title = "Термальный Резонанс",
        description = "Гидротермальные источники дают башням дополнительно +30% урона и дальности.",
        accentColor = MagmaOrange
    ),
    PEARL_MAGNET(
        title = "Жемчужный Магнит",
        description = "Дрейфующие жемчужины появляются вдвое чаще и дают +100% Эссенции и Жемчуга.",
        accentColor = PearlGold
    ),
    CORAL_OVERLINK(
        title = "Сверхсвязь Полипов",
        description = "Полип-Резонатор даёт ещё +20% скорости атаки и увеличивает радиус связи на +0.6.",
        accentColor = KelpEmerald
    ),
    DEPTH_CHARGE(
        title = "Глубинный Заряд",
        description = "Мортира-Краб и Водоворот наносят +40% урона боссам и Големам.",
        accentColor = CoralPink
    ),
    EMERGENCY_SHELL(
        title = "Аварийный Панцирь",
        description = "Мгновенно восстанавливает +5 HP Сердца Рифа и даёт +120💧 Эссенции.",
        accentColor = KelpEmerald
    ),
    EXECUTION_HARPOON(
        title = "Гарпун Добивания",
        description = "Гарпун-Актиния мгновенно добивает обычных врагов ниже 16% HP и +30% урона боссам.",
        accentColor = CoralPink
    ),
    ABYSSAL_HARVEST(
        title = "Урожай Бездны",
        description = "Все награды Абиссального Жемчуга за этот забег увеличены на +45%!",
        accentColor = VioletAbyss
    )
}

data class GridPoint(val col: Int, val row: Int)

data class ReefMapDefinition(
    val id: ReefMapId,
    val cols: Int = 9,
    val rows: Int = 12,
    val paths: List<List<GridPoint>>,
    val vents: Set<GridPoint>,
    val tidalFlats: Set<GridPoint>
) {
    val grid: List<List<TileType>> by lazy {
        val mutable = MutableList(rows) { MutableList(cols) { TileType.REEF } }
        vents.forEach { if (it.row in 0 until rows && it.col in 0 until cols) mutable[it.row][it.col] = TileType.VENT }
        tidalFlats.forEach { if (it.row in 0 until rows && it.col in 0 until cols) mutable[it.row][it.col] = TileType.TIDAL_FLAT }
        paths.forEach { path ->
            path.forEachIndexed { idx, pt ->
                if (pt.row in 0 until rows && pt.col in 0 until cols) {
                    mutable[pt.row][pt.col] = when (idx) {
                        0 -> TileType.SPAWN
                        path.lastIndex -> TileType.CORE
                        else -> TileType.PATH
                    }
                }
            }
        }
        mutable.map { it.toList() }
    }

    fun tileAt(col: Int, row: Int): TileType =
        if (row in 0 until rows && col in 0 until cols) grid[row][col] else TileType.REEF
}

object ReefMaps {
    val CANYON = ReefMapDefinition(
        id = ReefMapId.CANYON,
        paths = listOf(
            listOf(
                GridPoint(1, 0), GridPoint(1, 1), GridPoint(1, 2),
                GridPoint(2, 2), GridPoint(3, 2), GridPoint(4, 2), GridPoint(5, 2), GridPoint(6, 2), GridPoint(7, 2),
                GridPoint(7, 3), GridPoint(7, 4), GridPoint(7, 5),
                GridPoint(6, 5), GridPoint(5, 5), GridPoint(4, 5), GridPoint(3, 5), GridPoint(2, 5), GridPoint(1, 5),
                GridPoint(1, 6), GridPoint(1, 7), GridPoint(1, 8),
                GridPoint(2, 8), GridPoint(3, 8), GridPoint(4, 8), GridPoint(5, 8), GridPoint(6, 8), GridPoint(7, 8),
                GridPoint(7, 9), GridPoint(7, 10), GridPoint(7, 11)
            )
        ),
        vents = setOf(
            GridPoint(4, 3), GridPoint(4, 6), GridPoint(4, 9)
        ),
        tidalFlats = setOf(
            GridPoint(3, 1), GridPoint(6, 3), GridPoint(2, 4),
            GridPoint(6, 7), GridPoint(2, 9), GridPoint(5, 10)
        )
    )

    val TWIN = ReefMapDefinition(
        id = ReefMapId.TWIN,
        paths = listOf(
            listOf(
                GridPoint(1, 0), GridPoint(1, 1), GridPoint(1, 2), GridPoint(1, 3), GridPoint(1, 4), GridPoint(1, 5),
                GridPoint(2, 5), GridPoint(3, 5), GridPoint(4, 5),
                GridPoint(4, 6), GridPoint(4, 7), GridPoint(4, 8), GridPoint(4, 9), GridPoint(4, 10), GridPoint(4, 11)
            ),
            listOf(
                GridPoint(7, 0), GridPoint(7, 1), GridPoint(7, 2), GridPoint(7, 3), GridPoint(7, 4), GridPoint(7, 5),
                GridPoint(6, 5), GridPoint(5, 5), GridPoint(4, 5),
                GridPoint(4, 6), GridPoint(4, 7), GridPoint(4, 8), GridPoint(4, 9), GridPoint(4, 10), GridPoint(4, 11)
            )
        ),
        vents = setOf(
            GridPoint(4, 2), GridPoint(3, 4), GridPoint(5, 4), GridPoint(3, 7), GridPoint(5, 7)
        ),
        tidalFlats = setOf(
            GridPoint(2, 2), GridPoint(6, 2), GridPoint(2, 7), GridPoint(6, 7), GridPoint(2, 9), GridPoint(6, 9)
        )
    )

    val RIFT = ReefMapDefinition(
        id = ReefMapId.RIFT,
        paths = listOf(
            listOf(
                GridPoint(4, 0), GridPoint(5, 0), GridPoint(6, 0), GridPoint(7, 0),
                GridPoint(7, 1), GridPoint(7, 2), GridPoint(7, 3), GridPoint(7, 4), GridPoint(7, 5), GridPoint(7, 6), GridPoint(7, 7), GridPoint(7, 8), GridPoint(7, 9), GridPoint(7, 10),
                GridPoint(6, 10), GridPoint(5, 10), GridPoint(4, 10), GridPoint(3, 10), GridPoint(2, 10), GridPoint(1, 10),
                GridPoint(1, 9), GridPoint(1, 8), GridPoint(1, 7), GridPoint(1, 6), GridPoint(1, 5), GridPoint(1, 4), GridPoint(1, 3), GridPoint(1, 2),
                GridPoint(2, 2), GridPoint(3, 2), GridPoint(4, 2), GridPoint(5, 2),
                GridPoint(5, 3), GridPoint(5, 4), GridPoint(5, 5), GridPoint(5, 6), GridPoint(5, 7),
                GridPoint(4, 7), GridPoint(3, 7), GridPoint(3, 6), GridPoint(3, 5), GridPoint(4, 5)
            )
        ),
        vents = setOf(
            GridPoint(3, 4), GridPoint(4, 4), GridPoint(6, 4), GridPoint(4, 8), GridPoint(2, 6)
        ),
        tidalFlats = setOf(
            GridPoint(2, 1), GridPoint(6, 1), GridPoint(6, 8), GridPoint(2, 9), GridPoint(4, 11)
        )
    )

    fun byId(id: ReefMapId): ReefMapDefinition = when (id) {
        ReefMapId.CANYON -> CANYON
        ReefMapId.TWIN -> TWIN
        ReefMapId.RIFT -> RIFT
    }
}
