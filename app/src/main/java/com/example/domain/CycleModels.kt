package com.example.domain

enum class CyclePhase(
    val title: String,
    val shortLabel: String,
    val summary: String,
    val bodyInsight: String,
    val selfCareTip: String
) {
    MENSTRUAL(
        title = "Menstrual Phase",
        shortLabel = "Menstrual",
        summary = "Rest, release, and gentle renewal as your lining sheds.",
        bodyInsight = "Estrogen and progesterone are at their lowest. Energy naturally turns inward.",
        selfCareTip = "Prioritize warmth, iron-rich foods, herbal tea, and light stretching."
    ),
    FOLLICULAR(
        title = "Follicular Phase",
        shortLabel = "Follicular",
        summary = "Rising estrogen brings fresh clarity, focus, and upward momentum.",
        bodyInsight = "FSH stimulates follicles while estrogen climbs steadily, lifting mood and stamina.",
        selfCareTip = "Great window for creative projects, brisk walks, and fresh vibrant meals."
    ),
    OVULATION(
        title = "Ovulation Phase",
        shortLabel = "Ovulation",
        summary = "Peak fertility window with natural confidence and social energy.",
        bodyInsight = "LH surges and estrogen peaks around egg release. Cervical fluid becomes clearer.",
        selfCareTip = "Stay well hydrated, enjoy high-energy movement, and nourish with antioxidants."
    ),
    LUTEAL(
        title = "Luteal Phase",
        shortLabel = "Luteal",
        summary = "Progesterone rises to calm and ground the body before a new cycle.",
        bodyInsight = "Body temperature shifts slightly upward; late-luteal dips can trigger PMS cues.",
        selfCareTip = "Favor steady complex carbs, magnesium-rich snacks, and earlier wind-down routines."
    )
}

enum class FlowIntensity(val label: String, val level: Int) {
    NONE("None", 0),
    SPOTTING("Spotting", 1),
    LIGHT("Light", 2),
    MEDIUM("Medium", 3),
    HEAVY("Heavy", 4);

    companion object {
        fun fromName(raw: String?): FlowIntensity =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MoodType(val label: String) {
    CALM("Calm"),
    HAPPY("Happy"),
    ENERGETIC("Energetic"),
    SENSITIVE("Sensitive"),
    IRRITABLE("Irritable"),
    ANXIOUS("Anxious"),
    LOW("Low"),
    REFLECTIVE("Reflective");

    companion object {
        fun fromNameOrNull(raw: String?): MoodType? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class SymptomType(val label: String) {
    CRAMPS("Cramps"),
    FATIGUE("Fatigue"),
    BLOATING("Bloating"),
    HEADACHE("Headache"),
    BACKACHE("Backache"),
    TENDER_BREASTS("Tender Breasts"),
    ACNE("Breakouts"),
    CRAVINGS("Cravings"),
    NAUSEA("Nausea"),
    GLOWING("Clear Skin");

    companion object {
        fun parseCsv(csv: String): Set<SymptomType> {
            if (csv.isBlank()) return emptySet()
            return csv.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .toSet()
        }

        fun toCsv(symptoms: Set<SymptomType>): String =
            symptoms.joinToString(",") { it.name }
    }
}

enum class EnergyLevel(val label: String) {
    LOW("Low"),
    STEADY("Steady"),
    HIGH("High");

    companion object {
        fun fromNameOrNull(raw: String?): EnergyLevel? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class DischargeType(val label: String) {
    DRY("Dry"),
    STICKY("Sticky"),
    CREAMY("Creamy"),
    WATERY("Watery"),
    EGG_WHITE("Egg White");

    companion object {
        fun fromNameOrNull(raw: String?): DischargeType? =
            entries.firstOrNull { it.name == raw }
    }
}

data class CycleDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<CycleDate> {

    override fun compareTo(other: CycleDate): Int =
        toEpochDay().compareTo(other.toEpochDay())

    fun toIsoString(): String =
        "%04d-%02d-%02d".format(year, month, day)

    fun toEpochDay(): Long {
        var y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        y -= if (m <= 2) 1 else 0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun plusDays(days: Int): CycleDate = fromEpochDay(toEpochDay() + days)

    fun daysUntil(other: CycleDate): Int = (other.toEpochDay() - toEpochDay()).toInt()

    /**
     * Returns 1 = Monday .. 7 = Sunday (ISO-8601 day of week).
     */
    fun dayOfWeekIso(): Int {
        // 1970-01-01 was Thursday (4)
        val mod = ((toEpochDay() + 3) % 7 + 7) % 7
        return mod.toInt() + 1
    }

    fun monthName(): String = MONTH_NAMES.getOrElse(month - 1) { "" }

    fun shortMonthName(): String = SHORT_MONTH_NAMES.getOrElse(month - 1) { "" }

    fun formattedReadable(): String = "${shortMonthName()} $day, $year"

    fun formattedMonthYear(): String = "${monthName()} $year"

    companion object {
        private val MONTH_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        private val SHORT_MONTH_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        fun fromEpochDay(epochDay: Long): CycleDate {
            val z = epochDay + 719468
            val era = (if (z >= 0) z else z - 146096) / 146097
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            var y = yoe + era * 400
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = mp + (if (mp < 10) 3 else -9)
            y += if (m <= 2) 1 else 0
            return CycleDate(y.toInt(), m.toInt(), d.toInt())
        }

        fun parseOrNull(iso: String?): CycleDate? {
            if (iso.isNullOrBlank()) return null
            val parts = iso.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..daysInMonth(y, m)) return null
            return CycleDate(y, m, d)
        }

        fun today(): CycleDate {
            val cal = java.util.Calendar.getInstance()
            return CycleDate(
                year = cal.get(java.util.Calendar.YEAR),
                month = cal.get(java.util.Calendar.MONTH) + 1,
                day = cal.get(java.util.Calendar.DAY_OF_MONTH)
            )
        }

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
            else -> 30
        }
    }
}
