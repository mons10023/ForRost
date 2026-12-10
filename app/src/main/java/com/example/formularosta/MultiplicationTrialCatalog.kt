package com.example.formularosta

enum class MultiplicationTrialRule {
    NONE,
    EXACTLY_TWO_CELLS,
    ONLY_DIGITS_UP_TO_THREE,
    AT_LEAST_FOUR_CELLS
}

data class MultiplicationTrialDefinition(
    val id: Int,
    val titleRu: String,
    val titleEn: String,
    val debuffRu: String,
    val debuffEn: String,
    val objectiveRu: String,
    val objectiveEn: String,
    val buffRu: String,
    val buffEn: String,
    val durationSeconds: Int,
    val targetFormulas: Int,
    val rule: MultiplicationTrialRule = MultiplicationTrialRule.NONE
)

/** Шесть одноразовых испытаний ветви умножения. Каждое испытание временно
 * ослабляет один аспект игры, а первое прохождение навсегда даёт связанный бонус. */
object MultiplicationTrialCatalog {
    val all: List<MultiplicationTrialDefinition> = listOf(
        MultiplicationTrialDefinition(
            id = 0,
            titleRu = "Энергетическая засуха",
            titleEn = "Energy Drought",
            debuffRu = "Награда энергии за формулы снижена на 40% на время испытания.",
            debuffEn = "Energy earned from formulas is reduced by 40% during the trial.",
            objectiveRu = "Собери 5 успешных формул за 90 секунд.",
            objectiveEn = "Complete 5 valid formulas within 90 seconds.",
            buffRu = "+20% к энергии за формулы навсегда.",
            buffEn = "+20% formula Energy permanently.",
            durationSeconds = 90,
            targetFormulas = 5
        ),
        MultiplicationTrialDefinition(
            id = 1,
            titleRu = "Тишина генератора",
            titleEn = "Silent Generator",
            debuffRu = "Пассивный генератор энергии полностью отключён на время испытания.",
            debuffEn = "Passive Energy generation is disabled during the trial.",
            objectiveRu = "Собери 5 успешных формул за 90 секунд.",
            objectiveEn = "Complete 5 valid formulas within 90 seconds.",
            buffRu = "+25% к пассивному производству энергии навсегда.",
            buffEn = "+25% passive Energy production permanently.",
            durationSeconds = 90,
            targetFormulas = 5
        ),
        MultiplicationTrialDefinition(
            id = 2,
            titleRu = "Короткое замыкание",
            titleEn = "Short Circuit",
            debuffRu = "Каждая формула должна состоять ровно из двух шестиугольных клеток и одного знака.",
            debuffEn = "Every formula must use exactly two hexagons and one operator.",
            objectiveRu = "Собери 5 подходящих формул за 90 секунд.",
            objectiveEn = "Complete 5 matching formulas within 90 seconds.",
            buffRu = "+20% к награде энергии за формулы с математическими знаками навсегда.",
            buffEn = "+20% Energy reward for formulas with mathematical operators permanently.",
            durationSeconds = 90,
            targetFormulas = 5,
            rule = MultiplicationTrialRule.EXACTLY_TWO_CELLS
        ),
        MultiplicationTrialDefinition(
            id = 3,
            titleRu = "Ограниченный набор",
            titleEn = "Limited Set",
            debuffRu = "В формуле разрешено использовать только клетки со значениями от 0 до 3.",
            debuffEn = "Only hexagons with values from 0 to 3 may be used.",
            objectiveRu = "Собери 5 подходящих формул за 90 секунд.",
            objectiveEn = "Complete 5 matching formulas within 90 seconds.",
            buffRu = "+20% к энергии за формулы из трёх и более клеток навсегда.",
            buffEn = "+20% Energy for formulas using at least three cells permanently.",
            durationSeconds = 90,
            targetFormulas = 5,
            rule = MultiplicationTrialRule.ONLY_DIGITS_UP_TO_THREE
        ),
        MultiplicationTrialDefinition(
            id = 4,
            titleRu = "Длинный маршрут",
            titleEn = "Long Route",
            debuffRu = "Каждая формула должна проходить минимум через четыре клетки.",
            debuffEn = "Every formula must pass through at least four hexagons.",
            objectiveRu = "Собери 4 подходящие формулы за 120 секунд.",
            objectiveEn = "Complete 4 matching formulas within 120 seconds.",
            buffRu = "+20% к награде множителями за престиж навсегда.",
            buffEn = "+20% Multipliers from Prestige permanently.",
            durationSeconds = 120,
            targetFormulas = 4,
            rule = MultiplicationTrialRule.AT_LEAST_FOUR_CELLS
        ),
        MultiplicationTrialDefinition(
            id = 5,
            titleRu = "Перегрузка",
            titleEn = "Overload",
            debuffRu = "На выполнение даётся только 45 секунд, а награда энергии за формулы снижена на 25%.",
            debuffEn = "You have only 45 seconds, and formula Energy rewards are reduced by 25%.",
            objectiveRu = "Собери 5 успешных формул за 45 секунд.",
            objectiveEn = "Complete 5 valid formulas within 45 seconds.",
            buffRu = "+25% к получению жетонов исследований за задания и испытания навсегда.",
            buffEn = "+25% Research Tokens from tasks and trials permanently.",
            durationSeconds = 45,
            targetFormulas = 5
        )
    )

    fun find(id: Int): MultiplicationTrialDefinition? = all.firstOrNull { it.id == id }
}
