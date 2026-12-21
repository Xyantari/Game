package com.example.game

import kotlin.math.pow

data class SpawnEntry(
    val monsterType: MonsterType,
    val delaySec: Float,
    val pathIndex: Int = 0,
    val hpScale: Float = 1f
)

data class WavePlan(
    val waveNumber: Int,
    val title: String,
    val warningHint: String,
    val tidePhase: TidePhase,
    val entries: List<SpawnEntry>,
    val isBossWave: Boolean = false
)

object WaveGenerator {
    const val CAMPAIGN_WAVES = 15

    fun generateWave(wave: Int, pathCount: Int): WavePlan {
        val tide = when ((wave - 1) % 3) {
            0 -> TidePhase.SLACK_WATER
            1 -> TidePhase.HIGH_TIDE
            else -> TidePhase.LOW_TIDE
        }
        // Smooth challenging HP curve across campaign + steep Endless scaling
        val scale = if (wave <= CAMPAIGN_WAVES) {
            1f + (wave - 1) * 0.21f + ((wave - 1).toFloat().pow(1.48f)) * 0.055f
        } else {
            val extra = (wave - CAMPAIGN_WAVES).toFloat()
            (1f + 14 * 0.21f + 14f.pow(1.48f) * 0.055f) * (1.23f.pow(extra))
        }

        val entries = mutableListOf<SpawnEntry>()
        fun addGroup(type: MonsterType, count: Int, spacing: Float, initialDelay: Float = 0.6f, bossMult: Float = 1f) {
            repeat(count) { i ->
                entries += SpawnEntry(
                    monsterType = type,
                    delaySec = if (i == 0) initialDelay else spacing,
                    pathIndex = i % pathCount,
                    hpScale = scale * bossMult
                )
            }
        }

        return when (wave) {
            1 -> {
                addGroup(MonsterType.PIRANHA, 9, 0.85f, 0.5f)
                WavePlan(1, "Косяк Разведчиков", "Быстрые Пираньи — поставьте Актинию и подумайте о Ферме!", tide, entries)
            }
            2 -> {
                addGroup(MonsterType.PIRANHA, 8, 0.65f, 0.4f)
                addGroup(MonsterType.BASALT_CRAB, 3, 1.3f, 1.0f)
                WavePlan(2, "Штормовой Авангард", "Прилив ускоряет врагов! Угорь-Катушка получает +40% урона.", tide, entries)
            }
            3 -> {
                addGroup(MonsterType.BASALT_CRAB, 7, 1.15f, 0.5f)
                addGroup(MonsterType.PIRANHA, 7, 0.55f, 0.8f)
                WavePlan(3, "Базальтовая Колонна", "Тяжёлая броня 45%! Используйте Молнию, Токсин или Водоворот.", tide, entries)
            }
            4 -> {
                addGroup(MonsterType.PHANTOM_ANGLER, 6, 1.0f, 0.6f)
                addGroup(MonsterType.PIRANHA, 8, 0.55f, 0.8f)
                WavePlan(4, "Засада Удильщиков", "Внимание: НЕВИДИМКИ! Постройте Полип-Резонатор или Мортиру.", tide, entries)
            }
            5 -> {
                addGroup(MonsterType.PIRANHA, 6, 0.55f, 0.4f)
                addGroup(MonsterType.LEVIATHAN_BOSS, 1, 2.0f, 1.2f, bossMult = 0.65f)
                addGroup(MonsterType.BASALT_CRAB, 4, 1.1f, 1.5f)
                WavePlan(5, "БОСС: Страж Мелководья", "Первый Левиафан! Призывает пираний и несёт щедрый жемчуг.", tide, entries, isBossWave = true)
            }
            6 -> {
                addGroup(MonsterType.REGEN_KRAKENLING, 7, 1.15f, 0.5f)
                addGroup(MonsterType.BASALT_CRAB, 5, 1.0f, 0.8f)
                WavePlan(6, "Прилив Регенерации", "Осьминоги лечатся на ходу! Нужны Мортира (Кипение) или Токсин.", tide, entries)
            }
            7 -> {
                addGroup(MonsterType.BROOD_JELLY, 8, 1.1f, 0.5f)
                addGroup(MonsterType.PHANTOM_ANGLER, 4, 0.9f, 1.0f)
                WavePlan(7, "Рой Медуз-Маток", "Каждая Матка делится на 3 быстрых мальков — готовьте AoE!", tide, entries)
            }
            8 -> {
                addGroup(MonsterType.SHIELD_MANTA, 7, 1.1f, 0.5f)
                addGroup(MonsterType.PIRANHA, 12, 0.4f, 0.6f)
                WavePlan(8, "Эскадрилья Скатов", "Скаты с Био-Щитами ускоряют всю стаю во время Прилива!", tide, entries)
            }
            9 -> {
                addGroup(MonsterType.PHASE_DIVER, 8, 1.15f, 0.5f)
                addGroup(MonsterType.REGEN_KRAKENLING, 5, 1.0f, 0.8f)
                WavePlan(9, "Глубинные Ныряльщики", "Наутилусы уходят под воду — держите плотный контроль по всей длине!", tide, entries)
            }
            10 -> {
                addGroup(MonsterType.SHIELD_MANTA, 4, 0.9f, 0.4f)
                addGroup(MonsterType.LEVIATHAN_BOSS, 1, 2.2f, 1.2f, bossMult = 0.95f)
                addGroup(MonsterType.PHANTOM_ANGLER, 6, 0.75f, 1.2f)
                WavePlan(10, "БОСС: Абиссальный Левиафан", "Король течений в сопровождении невидимок и щитовых скатов!", tide, entries, isBossWave = true)
            }
            11 -> {
                addGroup(MonsterType.TRENCH_JUGGERNAUT, 4, 2.0f, 0.5f)
                addGroup(MonsterType.BROOD_JELLY, 7, 0.95f, 0.8f)
                WavePlan(11, "Марш Гидро-Големов", "Големы невосприимчивы к отбрасыванию — ломайте их Хрупкостью!", tide, entries)
            }
            12 -> {
                addGroup(MonsterType.PHANTOM_ANGLER, 9, 0.65f, 0.4f)
                addGroup(MonsterType.PHASE_DIVER, 7, 0.85f, 0.8f)
                addGroup(MonsterType.SHIELD_MANTA, 5, 0.9f, 0.8f)
                WavePlan(12, "Призрачный Шторм", "Невидимки, ныряльщики и скаты одновременно — проверьте детекцию!", tide, entries)
            }
            13 -> {
                addGroup(MonsterType.TRENCH_JUGGERNAUT, 5, 1.7f, 0.5f)
                addGroup(MonsterType.REGEN_KRAKENLING, 8, 0.8f, 0.7f)
                addGroup(MonsterType.BASALT_CRAB, 8, 0.7f, 0.7f)
                WavePlan(13, "Панцирный Вал", "Стена брони и регенерации. Специализации Ур.3 решают исход!", tide, entries)
            }
            14 -> {
                addGroup(MonsterType.BROOD_JELLY, 10, 0.75f, 0.4f)
                addGroup(MonsterType.SHIELD_MANTA, 7, 0.75f, 0.6f)
                addGroup(MonsterType.PHASE_DIVER, 7, 0.75f, 0.6f)
                addGroup(MonsterType.TRENCH_JUGGERNAUT, 3, 1.4f, 0.8f)
                WavePlan(14, "Натиск Бездны", "Предпоследний штурм — накопите перезарядку навыков к Титану!", tide, entries)
            }
            15 -> {
                addGroup(MonsterType.TRENCH_JUGGERNAUT, 3, 1.6f, 0.4f)
                addGroup(MonsterType.LEVIATHAN_BOSS, 1, 2.5f, 1.4f, bossMult = 1.35f)
                addGroup(MonsterType.SHIELD_MANTA, 6, 0.7f, 1.0f)
                addGroup(MonsterType.PHANTOM_ANGLER, 6, 0.65f, 1.0f)
                WavePlan(15, "ФИНАЛ: Титан Впадины", "Решающая схватка кампании! После победы открывается Бесконечная Бездна.", tide, entries, isBossWave = true)
            }
            else -> {
                // Endless Mode (Wave 16+)
                val isBoss = wave % 5 == 0
                val countBoost = (wave - CAMPAIGN_WAVES).coerceAtMost(14)
                addGroup(MonsterType.TRENCH_JUGGERNAUT, 3 + countBoost / 3, 1.4f, 0.4f)
                addGroup(MonsterType.SHIELD_MANTA, 5 + countBoost / 2, 0.7f, 0.6f)
                addGroup(MonsterType.PHASE_DIVER, 5 + countBoost / 2, 0.7f, 0.6f)
                addGroup(MonsterType.PHANTOM_ANGLER, 5 + countBoost / 2, 0.65f, 0.6f)
                addGroup(MonsterType.BROOD_JELLY, 6 + countBoost / 2, 0.75f, 0.6f)
                if (isBoss) {
                    addGroup(MonsterType.LEVIATHAN_BOSS, 1 + (wave - 15) / 10, 2.5f, 1.2f, bossMult = 1.4f)
                }
                WavePlan(
                    waveNumber = wave,
                    title = if (isBoss) "БЕЗДНА $wave: Владыка Глубин" else "Бесконечная Бездна · Волна $wave",
                    warningHint = if (isBoss) "Древний Левиафан Бездны пробудился! Огромный приз в жемчуге!" else "Усиленный штурм всех классов глубин!",
                    tidePhase = tide,
                    entries = entries,
                    isBossWave = isBoss
                )
            }
        }
    }
}
