package com.example.myapplication.data

import android.content.Context
import com.example.myapplication.model.AgeBand
import com.example.myapplication.model.LeaderboardType
import com.example.myapplication.model.LifeSkill
import com.example.myapplication.model.MeasureType
import com.example.myapplication.model.RollupMode
import com.example.myapplication.model.SexCategory
import com.example.myapplication.model.UserBiometrics

object SkillRepository {
    private const val PREFS_NAME = "astral_life_v10"
    private const val KEY_SKILLS = "skills_v10"
    private const val KEY_BIO_AGE = "bio_age"
    private const val KEY_BIO_SEX = "bio_sex"
    private const val KEY_BIO_BW = "bio_bw"
    private const val KEY_BIO_LB = "bio_lb"

    fun loadBiometrics(context: Context): UserBiometrics {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return UserBiometrics(
            ageBand = AgeBand.from(prefs.getString(KEY_BIO_AGE, null)),
            sex = SexCategory.from(prefs.getString(KEY_BIO_SEX, null)),
            bodyweightKg = prefs.getFloat(KEY_BIO_BW, 75f).coerceIn(25f, 250f),
            preferredLeaderboard = LeaderboardType.from(prefs.getString(KEY_BIO_LB, null))
        )
    }

    fun saveBiometrics(context: Context, bio: UserBiometrics) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_BIO_AGE, bio.ageBand.name)
            .putString(KEY_BIO_SEX, bio.sex.name)
            .putFloat(KEY_BIO_BW, bio.bodyweightKg)
            .putString(KEY_BIO_LB, bio.preferredLeaderboard.name)
            .apply()
    }

    fun loadSkills(context: Context): MutableList<LifeSkill> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SKILLS, null)
        val loaded = if (!raw.isNullOrBlank()) parseSerializedSkills(raw) else mutableListOf()
        return loaded.ifEmpty { defaultSkills() }
    }

    fun saveSkills(context: Context, list: List<LifeSkill>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SKILLS, serializeSkills(list))
            .apply()
    }

    fun serializeSkills(list: List<LifeSkill>): String {
        return list.joinToString("\n") { s ->
            listOf(
                s.id,
                s.title.replace("|", "/").replace("\n", " "),
                s.parentId ?: "",
                s.area.replace("|", "/").replace("\n", " "),
                s.current?.toString() ?: "UNTESTED",
                s.target?.toString() ?: "",
                s.step,
                s.unit.replace("|", "/").replace("\n", " "),
                s.measureType.name,
                s.rollupMode.name,
                if (s.lowerIsBetter) "1" else "0",
                s.benchmarkMetricCode ?: "",
                s.customMilestonesCsv.replace("|", "/").replace("\n", " ")
            ).joinToString("|")
        }
    }

    fun parseSerializedSkills(raw: String): MutableList<LifeSkill> {
        val out = mutableListOf<LifeSkill>()
        raw.split("\n").forEach { line ->
            val p = line.split("|")
            if (p.size >= 8) {
                val curVal = if (p[4].equals("UNTESTED", ignoreCase = true) || p[4].isBlank()) {
                    null
                } else {
                    p[4].toFloatOrNull()
                }
                out.add(
                    LifeSkill(
                        id = p[0],
                        title = p[1],
                        parentId = p[2].ifBlank { null },
                        area = p[3],
                        current = curVal,
                        target = if (p.size >= 6) p[5].toFloatOrNull() else null,
                        step = (p[6].toFloatOrNull() ?: 1f).coerceAtLeast(0.05f),
                        unit = p[7],
                        measureType = MeasureType.from(if (p.size >= 9) p[8] else null),
                        rollupMode = RollupMode.from(if (p.size >= 10) p[9] else null),
                        lowerIsBetter = if (p.size >= 11) p[10] == "1" else false,
                        benchmarkMetricCode = if (p.size >= 12 && p[11].isNotBlank()) p[11] else null,
                        customMilestonesCsv = if (p.size >= 13 && p[12].isNotBlank()) p[12] else "25, 50, 75, 90"
                    )
                )
            }
        }
        return out
    }

    fun defaultSkills(): MutableList<LifeSkill> = mutableListOf(
        // PHYSICAL
        LifeSkill("area_physical", "Physical", null, "Physical", 1f, null, 1f, "area", MeasureType.PROFICIENCY, RollupMode.NORMALIZED),

        // Strength
        LifeSkill("dis_strength", "Strength", "area_physical", "Physical", null, null, 5f, "kg", MeasureType.PERFORMANCE, RollupMode.BIG_3, false, "STR_SBD"),
        LifeSkill("phy_bench", "Bench", "dis_strength", "Physical", 65f, null, 2.5f, "kg", MeasureType.PERFORMANCE, RollupMode.DIRECT, false, "STR_BENCH"),
        LifeSkill("phy_squat", "Squat", "dis_strength", "Physical", 110f, null, 5f, "kg", MeasureType.PERFORMANCE, RollupMode.DIRECT, false, "STR_SQUAT"),
        LifeSkill("phy_deadlift", "Deadlift", "dis_strength", "Physical", 145f, null, 5f, "kg", MeasureType.PERFORMANCE, RollupMode.DIRECT, false, "STR_DEADLIFT"),

        // Speed (Untested by default -> greyed out)
        LifeSkill("dis_speed", "Speed", "area_physical", "Physical", null, null, 0.1f, "sec", MeasureType.PERFORMANCE, RollupMode.NORMALIZED, true),
        LifeSkill("phy_100m", "100m Sprint", "dis_speed", "Physical", null, null, 0.1f, "sec", MeasureType.PERFORMANCE, RollupMode.DIRECT, true, "SPEED_100M"),

        // Endurance
        LifeSkill("dis_endurance", "Endurance", "area_physical", "Physical", null, null, 0.5f, "min", MeasureType.PERFORMANCE, RollupMode.NORMALIZED, true),
        LifeSkill("phy_5k", "5K Run", "dis_endurance", "Physical", 24.5f, null, 0.5f, "min", MeasureType.PERFORMANCE, RollupMode.DIRECT, true, "END_5K"),

        // Jumping
        LifeSkill("dis_jumping", "Jumping", "area_physical", "Physical", null, null, 1f, "cm", MeasureType.PERFORMANCE, RollupMode.NORMALIZED, false),
        LifeSkill("phy_vjump", "Vert Jump", "dis_jumping", "Physical", 48f, null, 1f, "cm", MeasureType.PERFORMANCE, RollupMode.DIRECT, false, "JUMP_VERT"),

        // Calisthenics
        LifeSkill("dis_calisthenics", "Calisthenics", "area_physical", "Physical", null, null, 1f, "reps", MeasureType.PERFORMANCE, RollupMode.NORMALIZED, false),
        LifeSkill("phy_pullups", "Pull-ups", "dis_calisthenics", "Physical", 10f, null, 1f, "reps", MeasureType.PERFORMANCE, RollupMode.DIRECT, false, "CALI_PULLUPS"),

        // HEALTH (Normalised Point Score + personal rank milestones)
        LifeSkill("area_health", "Health", null, "Health", 1f, null, 1f, "area", MeasureType.PROFICIENCY, RollupMode.NORMALIZED),
        LifeSkill("hlt_protein", "Protein", "area_health", "Health", 90f, 140f, 10f, "g", MeasureType.PERFORMANCE, RollupMode.DIRECT, false, null, "25, 50, 75, 90"),
        LifeSkill("hlt_sleep", "Sleep", "area_health", "Health", 7.5f, 8.5f, 0.5f, "hrs", MeasureType.DURATION, RollupMode.DIRECT, false, null, "25, 50, 75, 90"),

        // KNOWLEDGE
        LifeSkill("area_knowledge", "Knowledge", null, "Knowledge", 1f, null, 1f, "area", MeasureType.PROFICIENCY, RollupMode.NORMALIZED),
        LifeSkill("knw_reading", "Books Read", "area_knowledge", "Knowledge", 6f, 24f, 1f, "books", MeasureType.VOLUME, RollupMode.DIRECT, false, null, "25, 50, 75, 90"),

        // CAREER
        LifeSkill("area_career", "Career", null, "Career", 1f, null, 1f, "area", MeasureType.PROFICIENCY, RollupMode.NORMALIZED),
        LifeSkill("car_swe", "Projects", "area_career", "Career", 3f, 8f, 1f, "proj", MeasureType.COMPLETION, RollupMode.DIRECT, false, null, "25, 50, 75, 90"),

        // SOCIAL
        LifeSkill("area_social", "Social", null, "Social", 1f, null, 1f, "area", MeasureType.PROFICIENCY, RollupMode.NORMALIZED),
        LifeSkill("soc_convo", "Hangouts/Wk", "area_social", "Social", 3f, 6f, 1f, "x/wk", MeasureType.FREQUENCY, RollupMode.DIRECT, false, null, "25, 50, 75, 90"),

        // PRACTICAL LIFE
        LifeSkill("area_practical", "Practical", null, "Practical", 1f, null, 1f, "area", MeasureType.PROFICIENCY, RollupMode.NORMALIZED),
        LifeSkill("prc_cooking", "Recipes", "area_practical", "Practical", 7f, 20f, 1f, "dishes", MeasureType.COLLECTION, RollupMode.DIRECT, false, null, "25, 50, 75, 90"),

        // HOBBIES & CREATIVITY (Chess ELO uses Normalised Point Score + personal milestones)
        LifeSkill("area_hobbies", "Hobbies", null, "Hobbies", 1f, null, 1f, "area", MeasureType.PROFICIENCY, RollupMode.NORMALIZED),
        LifeSkill("hob_chess", "Chess ELO", "area_hobbies", "Hobbies", 1250f, 1800f, 50f, "elo", MeasureType.PERFORMANCE, RollupMode.DIRECT, false, null, "25, 50, 75, 90")
    )
}
