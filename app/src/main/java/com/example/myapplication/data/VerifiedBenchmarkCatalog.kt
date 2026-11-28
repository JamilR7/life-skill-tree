package com.example.myapplication.data

import com.example.myapplication.model.AgeBand
import com.example.myapplication.model.LeaderboardType
import com.example.myapplication.model.SexCategory
import com.example.myapplication.model.UserBiometrics
import com.example.myapplication.model.VerifiedBenchmark
import kotlin.math.max

object VerifiedBenchmarkCatalog {
    private val entriesList: List<VerifiedBenchmark> = listOf(
        // Strength - Competitive Lifters (OpenPowerlifting-style raw cohort, Adult)
        VerifiedBenchmark(
            "opl_adult_m_bench", "STR_BENCH", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.MALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Male Raw Powerlifters", "Percentile band interpolation",
            false, "kg", 65f, 90f, 115f, 140f, 170f
        ),
        VerifiedBenchmark(
            "opl_adult_m_squat", "STR_SQUAT", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.MALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Male Raw Powerlifters", "Percentile band interpolation",
            false, "kg", 95f, 130f, 165f, 205f, 250f
        ),
        VerifiedBenchmark(
            "opl_adult_m_deadlift", "STR_DEADLIFT", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.MALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Male Raw Powerlifters", "Percentile band interpolation",
            false, "kg", 120f, 160f, 205f, 250f, 295f
        ),
        VerifiedBenchmark(
            "opl_adult_m_sbd", "STR_SBD", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.MALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Male Raw Powerlifters (SBD)", "Percentile band interpolation",
            false, "kg", 280f, 380f, 485f, 595f, 715f
        ),
        VerifiedBenchmark(
            "opl_adult_f_bench", "STR_BENCH", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.FEMALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Female Raw Powerlifters", "Percentile band interpolation",
            false, "kg", 35f, 48f, 60f, 75f, 95f
        ),
        VerifiedBenchmark(
            "opl_adult_f_squat", "STR_SQUAT", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.FEMALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Female Raw Powerlifters", "Percentile band interpolation",
            false, "kg", 55f, 75f, 95f, 120f, 150f
        ),
        VerifiedBenchmark(
            "opl_adult_f_deadlift", "STR_DEADLIFT", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.FEMALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Female Raw Powerlifters", "Percentile band interpolation",
            false, "kg", 70f, 95f, 118f, 145f, 175f
        ),
        VerifiedBenchmark(
            "opl_adult_f_sbd", "STR_SBD", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.FEMALE,
            "OpenPowerlifting (Raw Cohort)", "Adult Female Raw Powerlifters (SBD)", "Percentile band interpolation",
            false, "kg", 165f, 220f, 275f, 340f, 415f
        ),

        // Strength - General Population Reference (Non-competitive general adult baseline)
        VerifiedBenchmark(
            "gen_adult_m_bench", "STR_BENCH", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.MALE,
            "General Adult Fitness Reference", "General Adult Males (Non-Competitive)", "General reference bands",
            false, "kg", 40f, 55f, 68f, 85f, 105f
        ),
        VerifiedBenchmark(
            "gen_adult_m_squat", "STR_SQUAT", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.MALE,
            "General Adult Fitness Reference", "General Adult Males (Non-Competitive)", "General reference bands",
            false, "kg", 55f, 75f, 98f, 125f, 155f
        ),
        VerifiedBenchmark(
            "gen_adult_m_deadlift", "STR_DEADLIFT", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.MALE,
            "General Adult Fitness Reference", "General Adult Males (Non-Competitive)", "General reference bands",
            false, "kg", 70f, 95f, 122f, 155f, 190f
        ),
        VerifiedBenchmark(
            "gen_adult_m_sbd", "STR_SBD", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.MALE,
            "General Adult Fitness Reference", "General Adult Males SBD Baseline", "General reference bands",
            false, "kg", 165f, 225f, 288f, 365f, 450f
        ),
        VerifiedBenchmark(
            "gen_adult_f_bench", "STR_BENCH", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.FEMALE,
            "General Adult Fitness Reference", "General Adult Females (Non-Competitive)", "General reference bands",
            false, "kg", 20f, 28f, 36f, 45f, 58f
        ),
        VerifiedBenchmark(
            "gen_adult_f_squat", "STR_SQUAT", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.FEMALE,
            "General Adult Fitness Reference", "General Adult Females (Non-Competitive)", "General reference bands",
            false, "kg", 30f, 42f, 56f, 72f, 92f
        ),
        VerifiedBenchmark(
            "gen_adult_f_deadlift", "STR_DEADLIFT", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.FEMALE,
            "General Adult Fitness Reference", "General Adult Females (Non-Competitive)", "General reference bands",
            false, "kg", 40f, 55f, 72f, 92f, 115f
        ),
        VerifiedBenchmark(
            "gen_adult_f_sbd", "STR_SBD", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.FEMALE,
            "General Adult Fitness Reference", "General Adult Females SBD Baseline", "General reference bands",
            false, "kg", 95f, 130f, 165f, 205f, 250f
        ),

        // Speed & Endurance - Official Track / Running Rankings (Power of 10 / World Athletics)
        VerifiedBenchmark(
            "po10_adult_m_100m", "SPEED_100M", LeaderboardType.OFFICIAL_RANK, AgeBand.ADULT, SexCategory.MALE,
            "Power of 10 / World Athletics", "Registered Track Athletes (Male)", "Lower-is-better time interpolation",
            true, "sec", 13.8f, 12.5f, 11.7f, 11.1f, 10.5f
        ),
        VerifiedBenchmark(
            "po10_adult_f_100m", "SPEED_100M", LeaderboardType.OFFICIAL_RANK, AgeBand.ADULT, SexCategory.FEMALE,
            "Power of 10 / World Athletics", "Registered Track Athletes (Female)", "Lower-is-better time interpolation",
            true, "sec", 15.6f, 14.1f, 13.1f, 12.3f, 11.6f
        ),
        VerifiedBenchmark(
            "po10_adult_m_5k", "END_5K", LeaderboardType.OFFICIAL_RANK, AgeBand.ADULT, SexCategory.MALE,
            "Power of 10 / UK Running", "Recorded Club & Race Runners (Male)", "Lower-is-better time interpolation",
            true, "min", 26.5f, 22.0f, 19.2f, 17.0f, 15.3f
        ),
        VerifiedBenchmark(
            "po10_adult_f_5k", "END_5K", LeaderboardType.OFFICIAL_RANK, AgeBand.ADULT, SexCategory.FEMALE,
            "Power of 10 / UK Running", "Recorded Club & Race Runners (Female)", "Lower-is-better time interpolation",
            true, "min", 30.5f, 25.5f, 22.2f, 19.8f, 17.8f
        ),

        // Jumping - Normative CMJ / Youth & Athletic Studies
        VerifiedBenchmark(
            "cmj_youth_m_vert", "JUMP_VERT", LeaderboardType.GENERAL_POP, AgeBand.YOUTH, SexCategory.MALE,
            "Normative CMJ Study (Youth Cohort)", "Youth / Adolescent Males (Age-Matched)", "Age & sex normative bands",
            false, "cm", 28f, 35f, 42f, 50f, 60f
        ),
        VerifiedBenchmark(
            "cmj_youth_f_vert", "JUMP_VERT", LeaderboardType.GENERAL_POP, AgeBand.YOUTH, SexCategory.FEMALE,
            "Normative CMJ Study (Youth Cohort)", "Youth / Adolescent Females (Age-Matched)", "Age & sex normative bands",
            false, "cm", 24f, 30f, 36f, 43f, 51f
        ),
        VerifiedBenchmark(
            "cmj_adult_m_vert", "JUMP_VERT", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.MALE,
            "Normative CMJ Reference", "Adult Active Males", "Normative jump-height bands",
            false, "cm", 36f, 44f, 53f, 63f, 74f
        ),
        VerifiedBenchmark(
            "cmj_adult_f_vert", "JUMP_VERT", LeaderboardType.GENERAL_POP, AgeBand.ADULT, SexCategory.FEMALE,
            "Normative CMJ Reference", "Adult Active Females", "Normative jump-height bands",
            false, "cm", 28f, 35f, 42f, 50f, 58f
        ),

        // Calisthenics - UKCO / Streetlifting Standards
        VerifiedBenchmark(
            "ukco_adult_m_pullups", "CALI_PULLUPS", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.MALE,
            "UKCO / OpenStreetlifting", "Strict Pull-up Reference (Adult Male)", "Strict rep standard bands",
            false, "reps", 5f, 9f, 14f, 20f, 28f
        ),
        VerifiedBenchmark(
            "ukco_adult_f_pullups", "CALI_PULLUPS", LeaderboardType.COMPETITIVE, AgeBand.ADULT, SexCategory.FEMALE,
            "UKCO / OpenStreetlifting", "Strict Pull-up Reference (Adult Female)", "Strict rep standard bands",
            false, "reps", 2f, 5f, 8f, 12f, 18f
        )
    )

    fun allSources(): List<VerifiedBenchmark> = entriesList

    fun metricCodes(): List<Pair<String, String>> = listOf(
        "STR_BENCH" to "Bench Press",
        "STR_SQUAT" to "Squat",
        "STR_DEADLIFT" to "Deadlift",
        "STR_SBD" to "SBD Total",
        "SPEED_100M" to "100m Sprint",
        "END_5K" to "5K Run",
        "JUMP_VERT" to "Vertical Jump",
        "CALI_PULLUPS" to "Strict Pull-ups"
    )

    fun resolve(metricCode: String?, bio: UserBiometrics): VerifiedBenchmark? {
        if (metricCode.isNullOrBlank()) return null

        val effectiveAge = if (bio.ageBand == AgeBand.MASTER) AgeBand.ADULT else bio.ageBand
        val candidatesForCode = entriesList.filter { it.metricCode == metricCode }
        if (candidatesForCode.isEmpty()) return null

        // If user is Youth, restrict to Youth entries so adult standards are never applied
        val ageFiltered = if (bio.ageBand.isYouth) {
            candidatesForCode.filter { it.ageBand == AgeBand.YOUTH }
        } else {
            candidatesForCode.filter { it.ageBand != AgeBand.YOUTH }
        }
        val pool = ageFiltered.ifEmpty { candidatesForCode }

        return pool.firstOrNull {
            it.leaderboardType == bio.preferredLeaderboard && it.sex == bio.sex && it.ageBand == effectiveAge
        }
            ?: pool.firstOrNull { it.leaderboardType == bio.preferredLeaderboard && it.sex == bio.sex }
            ?: pool.firstOrNull { it.leaderboardType == bio.preferredLeaderboard }
            ?: pool.firstOrNull { it.sex == bio.sex }
            ?: pool.firstOrNull()
    }

    fun computePercentile(spec: VerifiedBenchmark, value: Float): Float {
        val anchors = listOf(
            0f to 0f,
            20f to spec.p20,
            40f to spec.p40,
            60f to spec.p60,
            80f to spec.p80,
            95f to spec.p95
        )
        if (spec.lowerIsBetter) {
            if (value >= spec.p20) {
                val slowCap = spec.p20 * 1.4f
                val ratio = (slowCap - value) / max(0.1f, slowCap - spec.p20)
                return (ratio * 20f).coerceIn(0f, 19.9f)
            }
            if (value <= spec.p95) {
                val fastCap = spec.p95 * 0.85f
                val extra = (spec.p95 - value) / max(0.1f, spec.p95 - fastCap)
                return (95f + extra * 4.9f).coerceIn(95f, 99.9f)
            }
            for (i in 1 until anchors.size) {
                val hiVal = anchors[i - 1].second
                val loVal = anchors[i].second
                if (value in loVal..hiVal) {
                    val frac = (hiVal - value) / max(0.001f, hiVal - loVal)
                    return anchors[i - 1].first + frac * (anchors[i].first - anchors[i - 1].first)
                }
            }
        } else {
            if (value <= spec.p20) {
                return ((value / max(0.1f, spec.p20)) * 20f).coerceIn(0f, 19.9f)
            }
            if (value >= spec.p95) {
                val highCap = spec.p95 * 1.35f
                val extra = (value - spec.p95) / max(0.1f, highCap - spec.p95)
                return (95f + extra * 4.9f).coerceIn(95f, 99.9f)
            }
            for (i in 0 until anchors.size - 1) {
                val loVal = anchors[i].second
                val hiVal = anchors[i + 1].second
                if (value in loVal..hiVal) {
                    val frac = (value - loVal) / max(0.001f, hiVal - loVal)
                    return anchors[i].first + frac * (anchors[i + 1].first - anchors[i].first)
                }
            }
        }
        return 50f
    }
}
