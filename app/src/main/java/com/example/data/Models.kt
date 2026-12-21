package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ReefMapId(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockCost: Long,
    val pearlMultiplier: Float,
    val difficultyRating: Int
) {
    CANYON(
        id = "canyon",
        title = "Коралловый Каньон",
        subtitle = "Извилистое течение с двумя гидротермальными источниками и отливными отмелями",
        unlockCost = 0L,
        pearlMultiplier = 1.0f,
        difficultyRating = 1
    ),
    TWIN(
        id = "twin",
        title = "Двойная Воронка",
        subtitle = "Два встречных течения вокруг Жемчужного острова — волны атакуют с двух флангов",
        unlockCost = 35L,
        pearlMultiplier = 1.35f,
        difficultyRating = 2
    ),
    RIFT(
        id = "rift",
        title = "Марианский Разлом",
        subtitle = "Короткая спираль бездны с частыми штормами и богатейшими жемчужными жилами",
        unlockCost = 75L,
        pearlMultiplier = 1.65f,
        difficultyRating = 3
    );

    companion object {
        fun fromId(raw: String): ReefMapId =
            entries.firstOrNull { it.id == raw } ?: CANYON
    }
}

enum class DifficultyTier(
    val title: String,
    val subtitle: String,
    val hpMultiplier: Float,
    val speedMultiplier: Float,
    val essenceMultiplier: Float,
    val pearlRewardMultiplier: Float
) {
    STANDARD(
        title = "Риф",
        subtitle = "Сбалансированный вызов · x1.0 Жемчуга",
        hpMultiplier = 1.0f,
        speedMultiplier = 1.0f,
        essenceMultiplier = 1.0f,
        pearlRewardMultiplier = 1.0f
    ),
    HARD(
        title = "Глубина",
        subtitle = "+35% HP монстров, быстрее волны · x1.5 Жемчуга",
        hpMultiplier = 1.35f,
        speedMultiplier = 1.10f,
        essenceMultiplier = 0.92f,
        pearlRewardMultiplier = 1.5f
    ),
    NIGHTMARE(
        title = "Левиафан",
        subtitle = "+75% HP, жёсткая экономика · x2.1 Жемчуга",
        hpMultiplier = 1.75f,
        speedMultiplier = 1.18f,
        essenceMultiplier = 0.85f,
        pearlRewardMultiplier = 2.1f
    );

    companion object {
        fun fromName(raw: String): DifficultyTier =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class ReefUpgradeType(
    val firestoreField: String,
    val title: String,
    val description: String,
    val baseCost: Long,
    val costStep: Long,
    val maxLevel: Int = 10,
    val effectFormat: (Int) -> String
) {
    START_ESSENCE(
        firestoreField = "lvlStartEssence",
        title = "Стартовый Запас",
        description = "Дополнительная Эссенция Коралла в начале каждого погружения",
        baseCost = 8L,
        costStep = 6L,
        effectFormat = { lvl -> "+${lvl * 30} 💧 на старте" }
    ),
    CORE_HP(
        firestoreField = "lvlCoreHp",
        title = "Панцирь Сердца Рифа",
        description = "Увеличивает запас прочности Сердца Рифа",
        baseCost = 8L,
        costStep = 6L,
        effectFormat = { lvl -> "+${lvl * 3} HP Сердца" }
    ),
    TOWER_DAMAGE(
        firestoreField = "lvlTowerDamage",
        title = "Био-Катализ Орудий",
        description = "Постоянный бонус к урону всех подводных башен",
        baseCost = 10L,
        costStep = 8L,
        effectFormat = { lvl -> "+${lvl * 6}% урона" }
    ),
    PEARL_YIELD(
        firestoreField = "lvlPearlYield",
        title = "Жемчужная Жатва",
        description = "Увеличивает добычу Абиссального Жемчуга с ферм, дрейфа и боссов",
        baseCost = 12L,
        costStep = 9L,
        effectFormat = { lvl -> "+${lvl * 12}% жемчуга" }
    ),
    UPGRADE_DISCOUNT(
        firestoreField = "lvlUpgradeDiscount",
        title = "Коралловая Инженерия",
        description = "Снижает стоимость улучшений и специализаций башен",
        baseCost = 10L,
        costStep = 8L,
        effectFormat = { lvl -> "-${lvl * 3}% цены апгрейдов" }
    ),
    ABILITY_POWER(
        firestoreField = "lvlAbilityPower",
        title = "Повелитель Приливов",
        description = "Ускоряет перезарядку и усиливает активные навыки командира",
        baseCost = 10L,
        costStep = 7L,
        effectFormat = { lvl -> "-${lvl * 5}% КД навыков" }
    ),
    INTEREST_RATE(
        firestoreField = "lvlInterestRate",
        title = "Торговые Течения",
        description = "Повышает процент дохода от накопленной Эссенции между волнами",
        baseCost = 11L,
        costStep = 8L,
        effectFormat = { lvl -> "+${lvl}% к проценту" }
    ),
    RELIC_MASTERY(
        firestoreField = "lvlRelicMastery",
        title = "Глубинный Архив",
        description = "Даёт бесплатные рероллы реликвий и усиливает бафф источников",
        baseCost = 14L,
        costStep = 10L,
        effectFormat = { lvl -> "${1 + lvl / 2} реролл(а) · +${lvl * 4}% источн." }
    );

    fun costForNextLevel(currentLevel: Int): Long =
        baseCost + currentLevel.toLong() * costStep + (currentLevel.toLong() * currentLevel.toLong() * 2L)
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    val userId: String = "",
    val displayName: String = "Командир Рифа",
    val pearls: Long = 15L,
    val totalPearlsEarned: Long = 15L,
    val totalKills: Long = 0L,
    val totalRuns: Long = 0L,
    val bestWaveCanyon: Long = 0L,
    val bestWaveTwin: Long = 0L,
    val bestWaveRift: Long = 0L,
    val bestScore: Long = 0L,
    val unlockedMaps: List<String> = listOf("canyon"),
    val lvlStartEssence: Long = 0L,
    val lvlCoreHp: Long = 0L,
    val lvlTowerDamage: Long = 0L,
    val lvlPearlYield: Long = 0L,
    val lvlUpgradeDiscount: Long = 0L,
    val lvlAbilityPower: Long = 0L,
    val lvlInterestRate: Long = 0L,
    val lvlRelicMastery: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun levelOf(upgrade: ReefUpgradeType): Int = when (upgrade) {
        ReefUpgradeType.START_ESSENCE -> lvlStartEssence.toInt()
        ReefUpgradeType.CORE_HP -> lvlCoreHp.toInt()
        ReefUpgradeType.TOWER_DAMAGE -> lvlTowerDamage.toInt()
        ReefUpgradeType.PEARL_YIELD -> lvlPearlYield.toInt()
        ReefUpgradeType.UPGRADE_DISCOUNT -> lvlUpgradeDiscount.toInt()
        ReefUpgradeType.ABILITY_POWER -> lvlAbilityPower.toInt()
        ReefUpgradeType.INTEREST_RATE -> lvlInterestRate.toInt()
        ReefUpgradeType.RELIC_MASTERY -> lvlRelicMastery.toInt()
    }.coerceIn(0, upgrade.maxLevel)

    fun bestWaveFor(map: ReefMapId): Int = when (map) {
        ReefMapId.CANYON -> bestWaveCanyon.toInt()
        ReefMapId.TWIN -> bestWaveTwin.toInt()
        ReefMapId.RIFT -> bestWaveRift.toInt()
    }

    fun isMapUnlocked(map: ReefMapId): Boolean =
        map == ReefMapId.CANYON || unlockedMaps.contains(map.id)
}

@Keep
@IgnoreExtraProperties
data class RunRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mapId: String = "canyon",
    val difficulty: String = "STANDARD",
    val waveReached: Long = 0L,
    val victory: Boolean = false,
    val pearlsEarned: Long = 0L,
    val monstersKilled: Long = 0L,
    val score: Long = 0L,
    val relicCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)
