package com.example.formularosta

/** Категория постоянного бонуса, который открывается вместе с достижением. */
enum class AchievementBuffType {
    FORMULA_GLOBAL,
    PASSIVE_ENERGY,
    FORMULA_PALINDROME,
    FORMULA_DOUBLE_DIGIT,
    FORMULA_PRIME,
    FORMULA_PERFECT_SQUARE,
    FORMULA_LONG,
    PRESTIGE_REWARD,
    MULTIPLIER_AUTOMATION,
    FORMULA_MINUS_CHAIN,
    FORMULA_EXACT_ONE,
    FORMULA_BIG_RESULT
}

data class Achievement(
    val id: String,
    val emoji: String,
    val titleRu: String,
    val titleEn: String,
    /** Условия оставлены для внутренней логики и намеренно не показываются в интерфейсе. */
    val descriptionRu: String,
    val descriptionEn: String,
    val stageRu: String,
    val stageEn: String,
    val rewardRu: String,
    val rewardEn: String,
    val buffType: AchievementBuffType,
    val bonusPercent: Long
)

object AchievementCatalog {
    val all = listOf(
        Achievement(
            "first_formula", "🧮", "Формула пошла!", "Formula started!",
            "Вычисли первое выражение.", "Calculate your first expression.",
            "Первый этап", "First Stage",
            "+2% к базовой награде за все формулы.", "+2% to the base reward of all formulas.",
            AchievementBuffType.FORMULA_GLOBAL, 2
        ),
        Achievement(
            "divide_zero", "🕳️", "Любитель парадоксов", "Paradox enthusiast",
            "Попробуй разделить на ноль. Математика предупреждала.", "Try dividing by zero. Math warned you.",
            "Деление", "Division",
            "+5% к пассивному производству множителей.", "+5% to passive Multiplier production.",
            AchievementBuffType.MULTIPLIER_AUTOMATION, 5
        ),
        Achievement(
            "negative_result", "📉", "Кредит доверия", "Math debt",
            "Получи отрицательный результат и загляни в математический минус.", "Get a negative result and enter the mathematical red.",
            "Первый этап", "First Stage",
            "+3% к базовой награде за все формулы.", "+3% to the base reward of all formulas.",
            AchievementBuffType.FORMULA_GLOBAL, 3
        ),
        Achievement(
            "zero_result", "⭕", "Ноль претензий", "Zero complaints",
            "Получи ровно ноль в результате.", "Get exactly zero as a result.",
            "Первый этап", "First Stage",
            "+3% к пассивному производству энергии.", "+3% to passive Energy production.",
            AchievementBuffType.PASSIVE_ENERGY, 3
        ),
        Achievement(
            "palindrome_formula", "🪞", "Зеркало заднего вида", "Mirror formula",
            "Составь выражение, в котором последовательность цифр читается одинаково в обе стороны.", "Build an expression whose digit sequence reads the same both ways.",
            "Первый этап", "First Stage",
            "+8% к награде за формулы с палиндромной последовательностью цифр.", "+8% to rewards for formulas with a palindromic digit sequence.",
            AchievementBuffType.FORMULA_PALINDROME, 8
        ),
        Achievement(
            "double_digits", "👯", "Цифровые близнецы", "Digit twins",
            "Используй две одинаковые цифры подряд.", "Use two identical digits in a row.",
            "Первый этап", "First Stage",
            "+8% к награде за формулы с одинаковыми соседними цифрами.", "+8% to rewards for formulas containing adjacent identical digits.",
            AchievementBuffType.FORMULA_DOUBLE_DIGIT, 8
        ),
        Achievement(
            "prime_result", "🧑‍🚀", "Простое решение", "Prime solution",
            "Получи простое целое число.", "Get a prime integer as the result.",
            "Первый этап", "First Stage",
            "+8% к награде, если результат формулы — простое число.", "+8% reward when a formula result is a prime number.",
            AchievementBuffType.FORMULA_PRIME, 8
        ),
        Achievement(
            "perfect_square", "🟪", "Квадратный подход", "Square thinking",
            "Получи полный квадрат больше единицы.", "Get a perfect square greater than one.",
            "Первый этап", "First Stage",
            "+8% к награде, если результат формулы — полный квадрат.", "+8% reward when a formula result is a perfect square.",
            AchievementBuffType.FORMULA_PERFECT_SQUARE, 8
        ),
        Achievement(
            "nested_brackets", "🪆", "Математическая матрёшка", "Math matryoshka",
            "Вложи одни скобки в другие.", "Put one pair of parentheses inside another.",
            "Продвинутые формулы", "Advanced Formulas",
            "+10% к награде за формулы из четырёх и более клеток.", "+10% to rewards for formulas using four or more cells.",
            AchievementBuffType.FORMULA_LONG, 10
        ),
        Achievement(
            "all_operators", "🎛️", "Пульт управления", "Control panel",
            "Используй +, −, × и ÷ в одном выражении.", "Use +, −, × and ÷ in a single expression.",
            "Продвинутые операции", "Advanced Operations",
            "+5% к награде за престиж умножения.", "+5% to Multiplication Prestige rewards.",
            AchievementBuffType.PRESTIGE_REWARD, 5
        ),
        Achievement(
            "minus_mania", "➖", "Минусовая полоса", "Minus streak",
            "Используй три знака вычитания в одном выражении.", "Use three subtraction signs in one expression.",
            "Первый этап", "First Stage",
            "+10% к награде за формулы с тремя и более вычитаниями.", "+10% to rewards for formulas with at least three subtraction signs.",
            AchievementBuffType.FORMULA_MINUS_CHAIN, 10
        ),
        Achievement(
            "exact_one", "☝️", "Единица измерения", "One of a kind",
            "Получи результат, равный единице, не вводя просто 1.", "Get a result of one without simply entering 1.",
            "Первый этап", "First Stage",
            "+8% к награде за формулы с результатом, равным 1.", "+8% to rewards for formulas whose result equals 1.",
            AchievementBuffType.FORMULA_EXACT_ONE, 8
        ),
        Achievement(
            "first_upgrade", "🛠️", "Купил — значит надо", "Shop therapy",
            "Купи первое улучшение.", "Buy your first upgrade.",
            "Первый этап", "First Stage",
            "+4% к пассивному производству энергии.", "+4% to passive Energy production.",
            AchievementBuffType.PASSIVE_ENERGY, 4
        ),
        Achievement(
            "all_digits", "🔓", "Весь алфавит открыт", "Full digit alphabet",
            "Открой все цифры от 0 до 9.", "Unlock every digit from 0 to 9.",
            "Первый этап", "First Stage",
            "+5% к базовой награде за все формулы.", "+5% to the base reward of all formulas.",
            AchievementBuffType.FORMULA_GLOBAL, 5
        ),
        Achievement(
            "multiplication", "✖️", "Умножение пошло", "Multiplication unlocked",
            "Впервые используй умножение.", "Use multiplication for the first time.",
            "Умножение", "Multiplication",
            "+8% к награде за престиж умножения.", "+8% to Multiplication Prestige rewards.",
            AchievementBuffType.PRESTIGE_REWARD, 8
        ),
        Achievement(
            "division", "➗", "Делить будем?", "Division time",
            "Впервые успешно используй деление.", "Use division successfully for the first time.",
            "Деление", "Division",
            "+8% к пассивному производству множителей.", "+8% to passive Multiplier production.",
            AchievementBuffType.MULTIPLIER_AUTOMATION, 8
        ),
        Achievement(
            "parentheses", "🫠", "Скобочки обнимашки", "Parenthesis hug",
            "Вычисли выражение со скобками.", "Calculate an expression with parentheses.",
            "Продвинутые формулы", "Advanced Formulas",
            "+5% к награде за формулы из четырёх и более клеток.", "+5% to rewards for formulas using four or more cells.",
            AchievementBuffType.FORMULA_LONG, 5
        ),
        Achievement(
            "big_result", "🚀", "Это уже серьёзно", "Now that's serious",
            "Получи результат не меньше 100.", "Get a result of at least 100.",
            "Первый этап", "First Stage",
            "+10% к награде за формулы с результатом от 100.", "+10% to rewards for formulas with a result of 100 or more.",
            AchievementBuffType.FORMULA_BIG_RESULT, 10
        ),
        Achievement(
            "thousand_energy", "⚡", "Энергетик", "Energy drink",
            "Заработай суммарно 1 000 энергии.", "Earn 1,000 energy in total.",
            "Первый этап", "First Stage",
            "+5% к пассивному производству энергии.", "+5% to passive Energy production.",
            AchievementBuffType.PASSIVE_ENERGY, 5
        )
    )

    fun find(id: String): Achievement? = all.firstOrNull { it.id == id }

    fun totalBonus(ids: Set<String>, type: AchievementBuffType): Long =
        all.asSequence()
            .filter { it.id in ids && it.buffType == type }
            .sumOf { it.bonusPercent }

    /** Условные бонусы проверяются только при расчёте результата; сами условия в UI не раскрываются. */
    fun formulaBonusPercent(
        unlockedIds: Set<String>,
        result: Double,
        formula: String,
        operations: List<Char>,
        cellCount: Int
    ): Long {
        var bonus = totalBonus(unlockedIds, AchievementBuffType.FORMULA_GLOBAL)
        val digits = formula.filter(Char::isDigit)

        if ("palindrome_formula" in unlockedIds && digits.length >= 3 && digits == digits.reversed()) {
            bonus += find("palindrome_formula")?.bonusPercent ?: 0L
        }
        if ("double_digits" in unlockedIds && digits.windowed(2).any { it[0] == it[1] }) {
            bonus += find("double_digits")?.bonusPercent ?: 0L
        }
        if ("prime_result" in unlockedIds && isPrimeInteger(result)) {
            bonus += find("prime_result")?.bonusPercent ?: 0L
        }
        if ("perfect_square" in unlockedIds && isPerfectSquare(result)) {
            bonus += find("perfect_square")?.bonusPercent ?: 0L
        }
        if ("nested_brackets" in unlockedIds && cellCount >= 4) {
            bonus += find("nested_brackets")?.bonusPercent ?: 0L
        }
        if ("parentheses" in unlockedIds && cellCount >= 4) {
            bonus += find("parentheses")?.bonusPercent ?: 0L
        }
        if ("minus_mania" in unlockedIds && operations.count { it == '-' } >= 3) {
            bonus += find("minus_mania")?.bonusPercent ?: 0L
        }
        if ("exact_one" in unlockedIds && kotlin.math.abs(result - 1.0) < 1e-9) {
            bonus += find("exact_one")?.bonusPercent ?: 0L
        }
        if ("big_result" in unlockedIds && result >= 100.0) {
            bonus += find("big_result")?.bonusPercent ?: 0L
        }
        return bonus
    }

    private fun isPrimeInteger(value: Double): Boolean {
        if (!value.isFinite() || value % 1.0 != 0.0 || value < 2.0 || value > 1_000_000.0) return false
        val number = value.toLong()
        var divisor = 2L
        while (divisor * divisor <= number) {
            if (number % divisor == 0L) return false
            divisor++
        }
        return true
    }

    private fun isPerfectSquare(value: Double): Boolean {
        if (!value.isFinite() || value % 1.0 != 0.0 || value <= 1.0 || value > 1_000_000_000_000.0) return false
        val root = kotlin.math.sqrt(value).toLong()
        return root * root == value.toLong()
    }
}
