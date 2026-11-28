package com.example.myapplication.model

enum class MeasureType(val label: String) {
    PERFORMANCE("Performance"),
    VOLUME("Volume"),
    FREQUENCY("Frequency"),
    COMPLETION("Completion"),
    PROFICIENCY("Proficiency"),
    COLLECTION("Collection"),
    DURATION("Duration");

    companion object {
        fun from(raw: String?): MeasureType =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: PERFORMANCE
    }
}

enum class RollupMode(val label: String) {
    DIRECT("Direct"),
    SUM_ALL("Sum All"),
    BIG_3("Big 3 Total"),
    NORMALIZED("Normalized");

    companion object {
        fun from(raw: String?): RollupMode =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: DIRECT
    }
}

enum class AgeBand(val label: String, val isYouth: Boolean) {
    YOUTH("Youth (Under 18)", true),
    ADULT("Adult (18–39)", false),
    MASTER("Master (40+)", false);

    companion object {
        fun from(raw: String?): AgeBand =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: ADULT
    }
}

enum class SexCategory(val label: String) {
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun from(raw: String?): SexCategory =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: MALE
    }
}

enum class LeaderboardType(val label: String) {
    GENERAL_POP("Type 2: General / Normative Population"),
    COMPETITIVE("Type 3: Competitive Standards"),
    OFFICIAL_RANK("Type 1: Official / Competition Rankings");

    companion object {
        fun from(raw: String?): LeaderboardType =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: GENERAL_POP
    }
}

data class UserBiometrics(
    val ageBand: AgeBand = AgeBand.ADULT,
    val sex: SexCategory = SexCategory.MALE,
    val bodyweightKg: Float = 75f,
    val preferredLeaderboard: LeaderboardType = LeaderboardType.GENERAL_POP
)

data class VerifiedBenchmark(
    val id: String,
    val metricCode: String,
    val leaderboardType: LeaderboardType,
    val ageBand: AgeBand,
    val sex: SexCategory,
    val sourceName: String,
    val populationLabel: String,
    val methodLabel: String,
    val lowerIsBetter: Boolean,
    val unit: String,
    val p20: Float,
    val p40: Float,
    val p60: Float,
    val p80: Float,
    val p95: Float
)

data class LifeSkill(
    val id: String,
    val title: String,
    val parentId: String?,
    val area: String,
    val current: Float?, // null = Untested / Inactive
    val target: Float? = null,
    val step: Float = 1f,
    val unit: String = "pts",
    val measureType: MeasureType = MeasureType.PERFORMANCE,
    val rollupMode: RollupMode = RollupMode.DIRECT,
    val lowerIsBetter: Boolean = false,
    val benchmarkMetricCode: String? = null,
    val customMilestonesCsv: String = "25, 50, 75, 90"
)

data class NodeEvaluation(
    val isUntested: Boolean,
    val hasVerifiedPercentile: Boolean,
    val percentile: Float?,
    val normalPoints: Float,
    val progressScore: Float,
    val rankIndex: Int
)
