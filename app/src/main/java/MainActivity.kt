package com.example.myapplication

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.text.InputType
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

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
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) } ?: PERFORMANCE
    }
}

enum class RollupMode(val label: String) {
    DIRECT("Direct"),
    SUM_ALL("Sum All"),
    BIG_3("Big 3 Total"),
    NORMALIZED("Normalized");

    companion object {
        fun from(raw: String?): RollupMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) } ?: DIRECT
    }
}

enum class AgeBand(val label: String, val isYouth: Boolean) {
    YOUTH("Youth (Under 18)", true),
    ADULT("Adult (18–39)", false),
    MASTER("Master (40+)", false);

    companion object {
        fun from(raw: String?): AgeBand =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) } ?: ADULT
    }
}

enum class SexCategory(val label: String) {
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun from(raw: String?): SexCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) } ?: MALE
    }
}

enum class LeaderboardType(val label: String) {
    GENERAL_POP("Type 2: General / Normative Population"),
    COMPETITIVE("Type 3: Competitive Standards"),
    OFFICIAL_RANK("Type 1: Official / Competition Rankings");

    companion object {
        fun from(raw: String?): LeaderboardType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) } ?: GENERAL_POP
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

        // 1. Exact match: preferred leaderboard + sex + age
        pool.firstOrNull {
            it.leaderboardType == bio.preferredLeaderboard && it.sex == bio.sex && it.ageBand == effectiveAge
        }?.let { return it }

        // 2. Match preferred leaderboard + sex
        pool.firstOrNull {
            it.leaderboardType == bio.preferredLeaderboard && it.sex == bio.sex
        }?.let { return it }

        // 3. Match preferred leaderboard regardless of sex
        pool.firstOrNull {
            it.leaderboardType == bio.preferredLeaderboard
        }?.let { return it }

        // 4. Fallback to any available benchmark for this metric & sex
        pool.firstOrNull { it.sex == bio.sex }?.let { return it }

        // 5. Fallback to any available benchmark for this metric
        return pool.firstOrNull()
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
    val customMilestonesCsv: String = "25, 50, 75, 90" // User-defined milestones for normalised/custom scores
)

private data class StarNode(
    val skill: LifeSkill,
    var x: Float,
    var y: Float,
    val radius: Float,
    val isUntested: Boolean,
    val hasVerifiedPercentile: Boolean,
    val percentile: Float?,
    val normalPoints: Float,
    val progressScore: Float,
    val rankIndex: Int,
    val rankName: String
)

private data class StarDust(
    val x: Float,
    val y: Float,
    val r: Float,
    val alpha: Int
)

class MainActivity : Activity() {

    private val skills = mutableListOf<LifeSkill>()
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private var biometrics = UserBiometrics()

    private var selectedId: String? = "phy_bench"
    private var relinkingSourceId: String? = null
    private var focusAreaOnly: Boolean = false
    private lateinit var canvasView: AstralTreeView
    private lateinit var hudText: TextView
    private lateinit var focusBtn: Button
    private lateinit var relinkBtn: Button
    private lateinit var testToggleBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadBiometrics()
        loadSkills()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050811"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top bar: Title + Undo / Redo / Sources / Account / Save / Sync
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 70, 12, 6)
        }

        val appTitle = TextView(this).apply {
            text = "Astral Life"
            textSize = 17f
            setTextColor(Color.parseColor("#F8FAFC"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val undoBtn = Button(this).apply {
            text = "←"
            textSize = 13f
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { undo() }
        }
        val redoBtn = Button(this).apply {
            text = "→"
            textSize = 13f
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { redo() }
        }
        val sourcesTabBtn = Button(this).apply {
            text = "Sources"
            textSize = 11.5f
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { showAllSourcesTabDialog() }
        }
        val accountBtn = Button(this).apply {
            text = "Account"
            textSize = 11.5f
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { showAccountDialog() }
        }
        val saveBtn = Button(this).apply {
            text = "Save"
            textSize = 11.5f
            minWidth = 0
            minimumWidth = 0
            setOnClickListener {
                saveBiometrics()
                saveSkills()
                Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show()
            }
        }
        val syncBtn = Button(this).apply {
            text = "Sync"
            textSize = 11.5f
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { showExportImportDialog() }
        }

        topBar.addView(appTitle)
        topBar.addView(undoBtn)
        topBar.addView(redoBtn)
        topBar.addView(sourcesTabBtn)
        topBar.addView(accountBtn)
        topBar.addView(saveBtn)
        topBar.addView(syncBtn)
        root.addView(topBar)

        // Panel: HUD + Action Row
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A101F"))
            setPadding(16, 10, 16, 10)
        }

        hudText = TextView(this).apply {
            text = ""
            textSize = 12.5f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, 0, 0, 8)
        }

        val barScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val barRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val minusBtn = Button(this).apply {
            text = "- Step"
            setOnClickListener { nudge(-1f) }
        }
        val plusBtn = Button(this).apply {
            text = "+ Step"
            setOnClickListener { nudge(+1f) }
        }
        testToggleBtn = Button(this).apply {
            text = "Tested"
            setOnClickListener { toggleTestStatus() }
        }
        val sourceInfoBtn = Button(this).apply {
            text = "Node Source"
            setOnClickListener { getSelected()?.let { showSourceInfoDialog(it) } }
        }
        val addSkillBtn = Button(this).apply {
            text = "+ Skill"
            setOnClickListener { showCreateDialog(parentId = selectedId, isArea = false) }
        }
        val addAreaBtn = Button(this).apply {
            text = "+ Area"
            setOnClickListener { showCreateDialog(parentId = null, isArea = true) }
        }
        relinkBtn = Button(this).apply {
            text = "Re-Link"
            setOnClickListener { toggleRelinkMode() }
        }
        val editBtn = Button(this).apply {
            text = "Edit"
            setOnClickListener { getSelected()?.let { showEditDialog(it) } }
        }
        focusBtn = Button(this).apply {
            text = "Focus: All"
            setOnClickListener {
                focusAreaOnly = !focusAreaOnly
                canvasView.recenter()
                refresh()
            }
        }
        val centerBtn = Button(this).apply {
            text = "Center"
            setOnClickListener { canvasView.recenter() }
        }
        val resetBtn = Button(this).apply {
            text = "Reset"
            setOnClickListener { confirmReset() }
        }

        barRow.addView(minusBtn)
        barRow.addView(plusBtn)
        barRow.addView(testToggleBtn)
        barRow.addView(sourceInfoBtn)
        barRow.addView(addSkillBtn)
        barRow.addView(addAreaBtn)
        barRow.addView(relinkBtn)
        barRow.addView(editBtn)
        barRow.addView(focusBtn)
        barRow.addView(centerBtn)
        barRow.addView(resetBtn)
        barScroll.addView(barRow)

        panel.addView(hudText)
        panel.addView(barScroll)
        root.addView(panel)

        val holder = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        canvasView = AstralTreeView(
            context = this,
            onSelectOrRelink = { clickedId ->
                val sourceId = relinkingSourceId
                if (sourceId != null) {
                    if (sourceId == clickedId) {
                        relinkingSourceId = null
                        Toast.makeText(this, "Re-link cancelled", Toast.LENGTH_SHORT).show()
                        refresh()
                    } else if (wouldCreateCycle(sourceId, clickedId)) {
                        Toast.makeText(this, "Cannot attach under its own child", Toast.LENGTH_SHORT).show()
                    } else {
                        reparentSkill(sourceId, clickedId)
                        relinkingSourceId = null
                        Toast.makeText(this, "Attached skill to new parent", Toast.LENGTH_SHORT).show()
                        refresh()
                    }
                } else {
                    selectedId = clickedId
                    refresh()
                }
            },
            onStartRelink = { sourceId ->
                val node = skills.find { it.id == sourceId }
                if (node != null) {
                    relinkingSourceId = sourceId
                    Toast.makeText(this, "Tap target node to attach ${node.title}", Toast.LENGTH_LONG).show()
                    refresh()
                }
            }
        )
        holder.addView(canvasView)
        root.addView(holder)

        setContentView(root)
        refresh()
    }

    private fun showAllSourcesTabDialog() {
        val scroll = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 24, 44, 24)
        }

        val header = TextView(this).apply {
            text = "Active Profile: ${biometrics.ageBand.label} • ${biometrics.sex.label}\nPreferred: ${biometrics.preferredLeaderboard.label}\n\nLinked Datasets & How They Rank:"
            textSize = 13f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, 0, 0, 16)
        }
        container.addView(header)

        val bySource = VerifiedBenchmarkCatalog.allSources().groupBy { it.sourceName }
        bySource.forEach { (sourceName, list) ->
            val matchedSkills = skills.filter { s ->
                val code = if (s.rollupMode == RollupMode.BIG_3) "STR_SBD" else s.benchmarkMetricCode
                val resolved = VerifiedBenchmarkCatalog.resolve(code, biometrics)
                resolved?.sourceName == sourceName
            }
            val typesSummary = list.map { it.leaderboardType.label.substringBefore(":") }.distinct().joinToString(", ")
            val usedByStr = if (matchedSkills.isEmpty()) "Currently unused" else "Active on: ${matchedSkills.joinToString(", ") { it.title }}"

            val entryTv = TextView(this).apply {
                text = "• $sourceName\n  Modes: $typesSummary (${list.size} tables)\n  $usedByStr\n"
                textSize = 13f
                setPadding(0, 0, 0, 12)
            }
            container.addView(entryTv)
        }

        val unbackedNote = TextView(this).apply {
            text = "Unbacked / Custom / Sum Rollups:\nSkills without a matched source dataset use a Normalised Point Score (0–100 pts) and your personal rank milestones instead of a percentile."
            textSize = 12.5f
            setTextColor(Color.parseColor("#94A3B8"))
        }
        container.addView(unbackedNote)

        scroll.addView(container)

        AlertDialog.Builder(this)
            .setTitle("Linked Data Sources")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun loadBiometrics() {
        val prefs = getSharedPreferences("astral_life_v10", Context.MODE_PRIVATE)
        biometrics = UserBiometrics(
            ageBand = AgeBand.from(prefs.getString("bio_age", null)),
            sex = SexCategory.from(prefs.getString("bio_sex", null)),
            bodyweightKg = prefs.getFloat("bio_bw", 75f).coerceIn(25f, 250f),
            preferredLeaderboard = LeaderboardType.from(prefs.getString("bio_lb", null))
        )
    }

    private fun saveBiometrics() {
        val prefs = getSharedPreferences("astral_life_v10", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("bio_age", biometrics.ageBand.name)
            .putString("bio_sex", biometrics.sex.name)
            .putFloat("bio_bw", biometrics.bodyweightKg)
            .putString("bio_lb", biometrics.preferredLeaderboard.name)
            .apply()
    }

    private fun showAccountDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 24, 44, 12)
        }

        val safetyNote = TextView(this).apply {
            text = "Biometrics match age/sex reference data and your chosen leaderboard. Never attempt maximal lifts unsupervised."
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 0, 0, 14)
        }

        var chosenAge = biometrics.ageBand
        val ageLabels = AgeBand.entries.map { it.label }.toTypedArray()
        val ageBtn = Button(this).apply {
            text = "Age Band: ${chosenAge.label}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Select Age Band")
                    .setItems(ageLabels) { _, which ->
                        chosenAge = AgeBand.entries[which]
                        text = "Age Band: ${chosenAge.label}"
                    }
                    .show()
            }
        }

        var chosenSex = biometrics.sex
        val sexLabels = SexCategory.entries.map { it.label }.toTypedArray()
        val sexBtn = Button(this).apply {
            text = "Sex Category: ${chosenSex.label}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Select Sex Category")
                    .setItems(sexLabels) { _, which ->
                        chosenSex = SexCategory.entries[which]
                        text = "Sex Category: ${chosenSex.label}"
                    }
                    .show()
            }
        }

        var chosenLb = biometrics.preferredLeaderboard
        val lbLabels = LeaderboardType.entries.map { it.label }.toTypedArray()
        val lbBtn = Button(this).apply {
            text = "Leaderboard: ${chosenLb.label}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Leaderboard Type")
                    .setItems(lbLabels) { _, which ->
                        chosenLb = LeaderboardType.entries[which]
                        text = "Leaderboard: ${chosenLb.label}"
                    }
                    .show()
            }
        }

        val bwEt = EditText(this).apply {
            setText(fmt(biometrics.bodyweightKg))
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Bodyweight (kg)"
        }

        box.addView(safetyNote)
        box.addView(ageBtn)
        box.addView(sexBtn)
        box.addView(lbBtn)
        box.addView(bwEt)

        AlertDialog.Builder(this)
            .setTitle("Account & Biometrics")
            .setView(box)
            .setPositiveButton("Save Profile") { _, _ ->
                val bw = bwEt.text.toString().toFloatOrNull()?.coerceIn(25f, 250f) ?: biometrics.bodyweightKg
                biometrics = UserBiometrics(
                    ageBand = chosenAge,
                    sex = chosenSex,
                    bodyweightKg = bw,
                    preferredLeaderboard = chosenLb
                )
                saveBiometrics()
                refresh()
                Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSourceInfoDialog(skill: LifeSkill) {
        val eval = evaluateNode(skill, skills, biometrics)
        val spec = if (eval.hasVerifiedPercentile && skill.rollupMode != RollupMode.SUM_ALL && skill.rollupMode != RollupMode.NORMALIZED) {
            val code = if (skill.rollupMode == RollupMode.BIG_3) "STR_SBD" else skill.benchmarkMetricCode
            VerifiedBenchmarkCatalog.resolve(code, biometrics)
        } else {
            null
        }

        val message = if (spec != null) {
            listOf(
                "Status: Source-Backed Percentile Active",
                "Source: ${spec.sourceName}",
                "Leaderboard Type: ${spec.leaderboardType.label}",
                "Comparison Population: ${spec.populationLabel}",
                "Age Band: ${spec.ageBand.label} (Profile: ${biometrics.ageBand.label})",
                "Sex Category: ${spec.sex.label}",
                "Method: ${spec.methodLabel}",
                "Current Percentile: ${eval.percentile?.let { "${fmt(it)}th %ile" } ?: "Untested"}"
            ).joinToString("\n")
        } else {
            val reason = when {
                skill.parentId == null -> "Top-level life area aggregates child sub-skills into a Normalised Point Score."
                skill.current == null -> "Skill is currently marked Untested."
                skill.rollupMode == RollupMode.SUM_ALL -> "Rollup is set to 'Sum All' (no external percentile table for raw sums), so a Normalised Point Score and your personal rank milestones are used."
                skill.rollupMode == RollupMode.NORMALIZED -> "Rollup is set to 'Normalized' score; ranked by your personal rank milestones (${skill.customMilestonesCsv})."
                else -> "No external source dataset is attached; uses Normalised Point Score (${fmt(eval.normalPoints)} pts) and your personal rank milestones (${skill.customMilestonesCsv})."
            }
            listOf(
                "Status: No Source-Backed Percentile",
                "Normalised Score: ${fmt(eval.normalPoints)} / 100 pts",
                "Personal Milestones: ${skill.customMilestonesCsv}",
                "Details: $reason"
            ).joinToString("\n")
        }

        AlertDialog.Builder(this)
            .setTitle("Data Source • ${skill.title}")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun toggleRelinkMode() {
        if (relinkingSourceId != null) {
            relinkingSourceId = null
            Toast.makeText(this, "Re-link mode off", Toast.LENGTH_SHORT).show()
        } else {
            val sel = getSelected()
            if (sel != null) {
                relinkingSourceId = sel.id
                Toast.makeText(this, "Tap target node to attach ${sel.title}", Toast.LENGTH_LONG).show()
            }
        }
        refresh()
    }

    private fun toggleTestStatus() {
        val sel = getSelected() ?: return
        if (sel.parentId == null) return
        val idx = skills.indexOfFirst { it.id == sel.id }
        if (idx == -1) return
        recordHistoryBeforeChange()

        val nextVal = if (sel.current == null) {
            val spec = VerifiedBenchmarkCatalog.resolve(sel.benchmarkMetricCode, biometrics)
            when {
                spec != null -> spec.p20
                sel.target != null -> sel.target * 0.5f
                else -> 10f
            }
        } else {
            null
        }
        skills[idx] = sel.copy(current = nextVal)
        saveSkills()
        refresh()
    }

    private fun wouldCreateCycle(movingId: String, targetParentId: String): Boolean {
        var cur: String? = targetParentId
        val visited = mutableSetOf<String>()
        while (cur != null && visited.add(cur)) {
            if (cur == movingId) return true
            cur = skills.find { it.id == cur }?.parentId
        }
        return false
    }

    private fun reparentSkill(movingId: String, newParentId: String) {
        val idx = skills.indexOfFirst { it.id == movingId }
        val newParent = skills.find { it.id == newParentId } ?: return
        if (idx == -1) return
        recordHistoryBeforeChange()

        val updatedArea = newParent.area
        skills[idx] = skills[idx].copy(parentId = newParentId, area = updatedArea)

        fun updateDescendants(parentId: String) {
            skills.forEachIndexed { i, item ->
                if (item.parentId == parentId) {
                    skills[i] = item.copy(area = updatedArea)
                    updateDescendants(item.id)
                }
            }
        }
        updateDescendants(movingId)
        saveSkills()
    }

    private fun defaultSkills(): MutableList<LifeSkill> = mutableListOf(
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

    private fun serializeSkills(list: List<LifeSkill> = skills): String {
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

    private fun parseSerializedSkills(raw: String): MutableList<LifeSkill> {
        val out = mutableListOf<LifeSkill>()
        raw.split("\n").forEach { line ->
            val p = line.split("|")
            if (p.size >= 8) {
                val curVal = if (p[4].equals("UNTESTED", ignoreCase = true) || p[4].isBlank()) null else p[4].toFloatOrNull()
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

    private fun loadSkills() {
        val prefs = getSharedPreferences("astral_life_v10", Context.MODE_PRIVATE)
        val raw = prefs.getString("skills_v10", null)
        skills.clear()
        if (!raw.isNullOrBlank()) {
            skills.addAll(parseSerializedSkills(raw))
        }
        if (skills.isEmpty()) {
            skills.addAll(defaultSkills())
        }
        undoStack.clear()
        redoStack.clear()
    }

    private fun saveSkills() {
        val prefs = getSharedPreferences("astral_life_v10", Context.MODE_PRIVATE)
        prefs.edit().putString("skills_v10", serializeSkills(skills)).apply()
    }

    private fun recordHistoryBeforeChange() {
        undoStack.addLast(serializeSkills(skills))
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun undo() {
        if (undoStack.isEmpty()) {
            Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show()
            return
        }
        redoStack.addLast(serializeSkills(skills))
        val previous = undoStack.removeLast()
        skills.clear()
        skills.addAll(parseSerializedSkills(previous))
        saveSkills()
        refresh()
    }

    private fun redo() {
        if (redoStack.isEmpty()) {
            Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show()
            return
        }
        undoStack.addLast(serializeSkills(skills))
        val next = redoStack.removeLast()
        skills.clear()
        skills.addAll(parseSerializedSkills(next))
        saveSkills()
        refresh()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Reset Constellation?")
            .setMessage("Restores default branches. Save or Sync first if needed.")
            .setPositiveButton("Reset") { _, _ ->
                recordHistoryBeforeChange()
                skills.clear()
                skills.addAll(defaultSkills())
                selectedId = "phy_bench"
                relinkingSourceId = null
                focusAreaOnly = false
                saveSkills()
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showExportImportDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 24, 44, 12)
        }
        val dataInput = EditText(this).apply {
            setText(serializeSkills(skills))
            minLines = 5
            maxLines = 10
        }
        box.addView(dataInput)

        AlertDialog.Builder(this)
            .setTitle("Save / Export / Import")
            .setView(box)
            .setPositiveButton("Import Text") { _, _ ->
                val imported = parseSerializedSkills(dataInput.text.toString().trim())
                if (imported.isNotEmpty()) {
                    recordHistoryBeforeChange()
                    skills.clear()
                    skills.addAll(imported)
                    selectedId = skills.firstOrNull()?.id
                    saveSkills()
                    refresh()
                    Toast.makeText(this, "Imported ${imported.size} nodes", Toast.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton("Copy") { _, _ ->
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("AstralLifeV10", serializeSkills(skills)))
                Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun getSelected(): LifeSkill? =
        skills.find { it.id == selectedId } ?: skills.firstOrNull()

    private fun nudge(dir: Float) {
        val sel = getSelected() ?: return
        if (sel.parentId == null) return
        val idx = skills.indexOfFirst { it.id == sel.id }
        if (idx == -1) return
        recordHistoryBeforeChange()

        val cur = sel.current ?: run {
            val spec = VerifiedBenchmarkCatalog.resolve(sel.benchmarkMetricCode, biometrics)
            spec?.p20 ?: 10f
        }
        val nextVal = if (sel.lowerIsBetter) {
            val floorVal = 0.5f
            (cur + dir * sel.step).coerceIn(floorVal, max(cur + 30f, (sel.target ?: 25f) * 2.5f))
        } else {
            val ceiling = max((sel.target ?: 100f) * 2.0f, 5000f)
            (cur + dir * sel.step).coerceIn(0f, ceiling)
        }
        skills[idx] = sel.copy(current = nextVal)
        saveSkills()
        refresh()
    }

    private fun refresh() {
        if (selectedId == null || skills.none { it.id == selectedId }) {
            selectedId = skills.firstOrNull()?.id
        }
        val sel = getSelected()
        focusBtn.text = if (focusAreaOnly && sel != null) "Focus: ${sel.area}" else "Focus: All"
        relinkBtn.text = if (relinkingSourceId != null) "Cancel Link" else "Re-Link"
        testToggleBtn.text = if (sel?.current == null) "+ Test" else "Tested"

        if (sel != null) {
            val ev = evaluateNode(sel, skills, biometrics)
            val rankName = if (ev.isUntested) "Untested" else rankTitle(ev.rankIndex)
            val metricStr = if (ev.isUntested) {
                "UNTESTED"
            } else {
                val rawVal = if (ev.hasVerifiedPercentile && sel.rollupMode == RollupMode.BIG_3) {
                    val b3 = collectBig3Total(sel.id, skills)
                    b3?.let { "${fmt(it)}${sel.unit}" } ?: "${fmt(ev.normalPoints)} pts"
                } else {
                    "${fmt(sel.current)}${sel.unit}"
                }
                if (ev.hasVerifiedPercentile && ev.percentile != null) {
                    "$rawVal • ${fmt(ev.percentile)}th %ile"
                } else {
                    "$rawVal • ${fmt(ev.normalPoints)}/100 pts"
                }
            }
            val relinkHint = relinkingSourceId?.let { srcId ->
                val srcTitle = skills.find { it.id == srcId }?.title ?: "node"
                " | LINKING '$srcTitle'"
            } ?: ""

            hudText.text = "${sel.area}: ${sel.title} [$rankName] $metricStr$relinkHint"
        } else {
            hudText.text = "Tap '+ Area' to start."
        }

        val visibleList = if (focusAreaOnly && sel != null) {
            skills.filter { it.area == sel.area }
        } else {
            skills
        }
        canvasView.setSkills(visibleList, selectedId, relinkingSourceId, biometrics, singleAreaMode = focusAreaOnly)
    }

    private fun showCreateDialog(parentId: String?, isArea: Boolean) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 24, 44, 12)
        }

        val nameEt = EditText(this).apply {
            hint = if (isArea) "Area name (e.g. Discipline)" else "Skill name"
        }
        val curEt = EditText(this).apply {
            hint = "Current value (blank = UNTESTED)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val tgtEt = EditText(this).apply {
            hint = "Optional goal scale (blank = none)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val stepEt = EditText(this).apply {
            hint = "Step per tap (default 1)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val unitEt = EditText(this).apply {
            hint = "Unit (e.g. kg, sec, reps, pts)"
        }
        val customMsEt = EditText(this).apply {
            setText("25, 50, 75, 90")
            hint = "Personal score milestones e.g. 25, 50, 75, 90"
        }

        val metricOptions = listOf(null to "None (Normalised Score Only)") + VerifiedBenchmarkCatalog.metricCodes()
        var metricIdx = 0
        val metricBtn = Button(this).apply {
            text = "Source Dataset: ${metricOptions[0].second}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Verified Benchmark Dataset")
                    .setItems(metricOptions.map { it.second }.toTypedArray()) { _, which ->
                        metricIdx = which
                        text = "Source Dataset: ${metricOptions[which].second}"
                        val code = metricOptions[which].first
                        VerifiedBenchmarkCatalog.resolve(code, biometrics)?.let { sp ->
                            unitEt.setText(sp.unit)
                        }
                    }
                    .show()
            }
        }

        var chosenRollup = if (isArea) RollupMode.NORMALIZED else RollupMode.DIRECT
        val rollupLabels = RollupMode.entries.map { it.label }.toTypedArray()
        val rollupBtn = Button(this).apply {
            text = "Rollup: ${chosenRollup.label}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Rollup Mode")
                    .setItems(rollupLabels) { _, which ->
                        chosenRollup = RollupMode.entries[which]
                        text = "Rollup: ${chosenRollup.label}"
                    }
                    .show()
            }
        }

        var lowerIsBetter = false
        val dirBtn = Button(this).apply {
            text = "Direction: Higher is better"
            setOnClickListener {
                lowerIsBetter = !lowerIsBetter
                text = if (lowerIsBetter) "Direction: Lower is better" else "Direction: Higher is better"
            }
        }

        box.addView(nameEt)
        if (!isArea) {
            box.addView(metricBtn)
            box.addView(rollupBtn)
            box.addView(dirBtn)
            box.addView(curEt)
            box.addView(tgtEt)
            box.addView(stepEt)
            box.addView(unitEt)
            box.addView(customMsEt)
        }

        val parentLabels = listOf("Life Core (New Area)") + skills.map { "${it.title} [${it.area}]" }
        val parentRefs = listOf<LifeSkill?>(null) + skills
        var picked = if (!isArea && parentId != null) {
            val idx = parentRefs.indexOfFirst { it?.id == parentId }
            if (idx >= 0) idx else 0
        } else 0

        val parentBtn = Button(this).apply {
            text = "Connect to: ${parentLabels[picked]}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Attach Under")
                    .setItems(parentLabels.toTypedArray()) { _, which ->
                        picked = which
                        text = "Connect to: ${parentLabels[picked]}"
                    }
                    .show()
            }
        }
        box.addView(parentBtn)

        AlertDialog.Builder(this)
            .setTitle(if (isArea) "New Life Area" else "New Skill")
            .setView(box)
            .setPositiveButton("Create") { _, _ ->
                recordHistoryBeforeChange()
                val title = nameEt.text.toString().trim().ifEmpty { if (isArea) "New Area" else "New Skill" }
                val parent = parentRefs[picked]
                val area = parent?.area ?: title
                val cur = if (isArea) 1f else curEt.text.toString().toFloatOrNull()
                val tgt = if (isArea) null else tgtEt.text.toString().toFloatOrNull()?.coerceAtLeast(0.1f)
                val stp = if (isArea) 1f else (stepEt.text.toString().toFloatOrNull() ?: 1f).coerceAtLeast(0.05f)
                val unt = if (isArea) "area" else (unitEt.text.toString().trim().ifEmpty { "pts" })
                val chosenMetricCode = if (isArea) null else metricOptions[metricIdx].first
                val spec = VerifiedBenchmarkCatalog.resolve(chosenMetricCode, biometrics)
                val msCsv = customMsEt.text.toString().trim().ifEmpty { "25, 50, 75, 90" }

                val newSkill = LifeSkill(
                    id = "sk_${System.currentTimeMillis()}",
                    title = title,
                    parentId = parent?.id,
                    area = area,
                    current = cur,
                    target = tgt,
                    step = stp,
                    unit = unt,
                    measureType = MeasureType.PERFORMANCE,
                    rollupMode = if (isArea) RollupMode.NORMALIZED else chosenRollup,
                    lowerIsBetter = if (isArea) false else (spec?.lowerIsBetter ?: lowerIsBetter),
                    benchmarkMetricCode = chosenMetricCode,
                    customMilestonesCsv = msCsv
                )
                skills.add(newSkill)
                selectedId = newSkill.id
                saveSkills()
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditDialog(skill: LifeSkill) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 24, 44, 12)
        }

        val nameEt = EditText(this).apply {
            setText(skill.title)
            hint = "Name"
        }
        val curEt = EditText(this).apply {
            setText(skill.current?.let { fmt(it) } ?: "")
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Current (blank = UNTESTED)"
        }
        val tgtEt = EditText(this).apply {
            setText(skill.target?.let { fmt(it) } ?: "")
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Optional goal scale (blank = none)"
        }
        val stepEt = EditText(this).apply {
            setText(fmt(skill.step))
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Step"
        }
        val unitEt = EditText(this).apply {
            setText(skill.unit)
            hint = "Unit"
        }
        val customMsEt = EditText(this).apply {
            setText(skill.customMilestonesCsv)
            hint = "Personal score milestones e.g. 25, 50, 75, 90"
        }

        val metricOptions = listOf(null to "None (Normalised Score Only)") + VerifiedBenchmarkCatalog.metricCodes()
        var metricIdx = metricOptions.indexOfFirst { it.first == skill.benchmarkMetricCode }.coerceAtLeast(0)
        val metricBtn = Button(this).apply {
            text = "Source Dataset: ${metricOptions[metricIdx].second}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Verified Benchmark Dataset")
                    .setItems(metricOptions.map { it.second }.toTypedArray()) { _, which ->
                        metricIdx = which
                        text = "Source Dataset: ${metricOptions[which].second}"
                    }
                    .show()
            }
        }

        var chosenRollup = skill.rollupMode
        val rollupLabels = RollupMode.entries.map { it.label }.toTypedArray()
        val rollupBtn = Button(this).apply {
            text = "Rollup: ${chosenRollup.label}"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Rollup Mode")
                    .setItems(rollupLabels) { _, which ->
                        chosenRollup = RollupMode.entries[which]
                        text = "Rollup: ${chosenRollup.label}"
                    }
                    .show()
            }
        }

        var lowerIsBetter = skill.lowerIsBetter
        val dirBtn = Button(this).apply {
            text = if (lowerIsBetter) "Direction: Lower is better" else "Direction: Higher is better"
            setOnClickListener {
                lowerIsBetter = !lowerIsBetter
                text = if (lowerIsBetter) "Direction: Lower is better" else "Direction: Higher is better"
            }
        }

        val untestBtn = Button(this).apply {
            text = if (skill.current == null) "State: Untested (Tap to enter value)" else "State: Tested (Tap to clear -> Untested)"
            setOnClickListener {
                if (skill.current != null) {
                    curEt.setText("")
                    text = "State: Will save as Untested"
                } else {
                    val fallback = VerifiedBenchmarkCatalog.resolve(metricOptions[metricIdx].first, biometrics)?.p20 ?: 10f
                    curEt.setText(fmt(fallback))
                    text = "State: Test value populated"
                }
            }
        }

        box.addView(nameEt)
        if (skill.parentId != null) {
            box.addView(untestBtn)
            box.addView(metricBtn)
            box.addView(rollupBtn)
            box.addView(dirBtn)
            box.addView(curEt)
            box.addView(tgtEt)
            box.addView(stepEt)
            box.addView(unitEt)
            box.addView(customMsEt)
        }

        AlertDialog.Builder(this)
            .setTitle("Edit ${skill.title}")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val idx = skills.indexOfFirst { it.id == skill.id }
                if (idx != -1) {
                    recordHistoryBeforeChange()
                    val rawCur = curEt.text.toString().trim()
                    val newCur = if (rawCur.isBlank()) null else rawCur.toFloatOrNull()?.coerceAtLeast(0f)

                    skills[idx] = skill.copy(
                        title = nameEt.text.toString().trim().ifEmpty { skill.title },
                        current = if (skill.parentId == null) skill.current else newCur,
                        target = if (skill.parentId == null) skill.target else tgtEt.text.toString().toFloatOrNull()?.coerceAtLeast(0.1f),
                        step = if (skill.parentId == null) skill.step else (stepEt.text.toString().toFloatOrNull() ?: skill.step).coerceAtLeast(0.05f),
                        unit = if (skill.parentId == null) skill.unit else (unitEt.text.toString().trim().ifEmpty { skill.unit }),
                        rollupMode = if (skill.parentId == null) skill.rollupMode else chosenRollup,
                        lowerIsBetter = if (skill.parentId == null) skill.lowerIsBetter else lowerIsBetter,
                        benchmarkMetricCode = if (skill.parentId == null) skill.benchmarkMetricCode else metricOptions[metricIdx].first,
                        customMilestonesCsv = customMsEt.text.toString().trim().ifEmpty { "25, 50, 75, 90" }
                    )
                    saveSkills()
                    refresh()
                }
            }
            .setNeutralButton("Delete") { _, _ ->
                recordHistoryBeforeChange()
                val drop = mutableSetOf<String>()
                fun collect(id: String) {
                    drop.add(id)
                    skills.filter { it.parentId == id }.forEach { collect(it.id) }
                }
                collect(skill.id)
                skills.removeAll { it.id in drop }
                if (selectedId in drop) selectedId = skills.firstOrNull()?.id
                saveSkills()
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    data class NodeEvaluation(
        val isUntested: Boolean,
        val hasVerifiedPercentile: Boolean,
        val percentile: Float?,
        val normalPoints: Float,
        val progressScore: Float,
        val rankIndex: Int
    )

    companion object {
        private val RANKS = listOf("Novice", "Beginner", "Intermediate", "Advanced", "Elite", "Exceptional")

        fun fmt(v: Float?): String =
            when {
                v == null -> "—"
                v % 1f == 0f -> v.toInt().toString()
                else -> String.format("%.1f", v)
            }

        private fun parseThresholds(csv: String): List<Float> {
            return csv.split(",").mapNotNull { it.trim().toFloatOrNull() }.sorted()
        }

        private fun milestonesToRank(points0To100: Float, csv: String): Int {
            val thresholds = parseThresholds(csv)
            if (thresholds.isEmpty()) {
                return min(RANKS.lastIndex, ((points0To100 / 100f).coerceIn(0f, 0.999f) * RANKS.size).toInt())
            }
            val passed = thresholds.count { points0To100 >= it }
            return min(RANKS.lastIndex, passed)
        }

        private fun collectDescendants(parentId: String, all: List<LifeSkill>, visited: MutableSet<String> = mutableSetOf()): List<LifeSkill> {
            val out = mutableListOf<LifeSkill>()
            all.filter { it.parentId == parentId && visited.add(it.id) }.forEach { child ->
                out.add(child)
                out.addAll(collectDescendants(child.id, all, visited))
            }
            return out
        }

        private fun collectBig3Total(nodeId: String, all: List<LifeSkill>): Float? {
            val desc = collectDescendants(nodeId, all)
            val targets = setOf("bench", "squat", "deadlift")
            val lifts = desc.filter { d ->
                val lower = d.title.lowercase()
                targets.any { lower.contains(it) } && d.current != null
            }
            if (lifts.isEmpty()) return null
            return lifts.sumOf { (it.current ?: 0f).toDouble() }.toFloat()
        }

        private fun percentileToRank(pct: Float): Int = when {
            pct < 20f -> 0
            pct < 40f -> 1
            pct < 60f -> 2
            pct < 80f -> 3
            pct < 95f -> 4
            else -> 5
        }

        fun evaluateNode(
            skill: LifeSkill,
            allSkills: List<LifeSkill>,
            bio: UserBiometrics
        ): NodeEvaluation {
            if (skill.parentId == null) {
                val testedChildren = allSkills.filter { it.area == skill.area && it.parentId != null && it.current != null }
                if (testedChildren.isEmpty()) {
                    return NodeEvaluation(false, false, null, 10f, 0.1f, 0)
                }
                val avgNorm = testedChildren.map { evaluateNode(it, allSkills, bio).normalPoints / 100f }.average().toFloat()
                val curved = avgNorm.toDouble().pow(1.35).toFloat().coerceIn(0f, 1f)
                val pts = curved * 100f
                return NodeEvaluation(false, false, null, pts, curved, milestonesToRank(pts, skill.customMilestonesCsv))
            }

            val descendants = collectDescendants(skill.id, allSkills)

            return when (skill.rollupMode) {
                RollupMode.BIG_3 -> {
                    val totalKg = collectBig3Total(skill.id, allSkills)
                        ?: return NodeEvaluation(true, false, null, 0f, 0f, 0)
                    val spec = VerifiedBenchmarkCatalog.resolve("STR_SBD", bio)
                    if (spec != null) {
                        val pct = VerifiedBenchmarkCatalog.computePercentile(spec, totalKg)
                        return NodeEvaluation(
                            isUntested = false,
                            hasVerifiedPercentile = true,
                            percentile = pct,
                            normalPoints = pct,
                            progressScore = (pct / 100f).coerceIn(0f, 1f),
                            rankIndex = percentileToRank(pct)
                        )
                    }
                    val scaleTop = max(1f, skill.target ?: 450f)
                    val pts = ((totalKg / scaleTop) * 100f).coerceIn(0f, 100f)
                    NodeEvaluation(false, false, null, pts, pts / 100f, milestonesToRank(pts, skill.customMilestonesCsv))
                }

                RollupMode.SUM_ALL -> {
                    val tested = descendants.filter { it.current != null }
                    val sumVal = if (descendants.isEmpty()) skill.current else {
                        if (tested.isEmpty()) null else tested.sumOf { (it.current ?: 0f).toDouble() }.toFloat()
                    }
                    if (sumVal == null) {
                        return NodeEvaluation(true, false, null, 0f, 0f, 0)
                    }
                    val normCap = max(1f, skill.target ?: max(sumVal * 1.25f, 20f))
                    val pts = ((sumVal / normCap) * 100f).coerceIn(0f, 100f)
                    NodeEvaluation(false, false, null, pts, pts / 100f, milestonesToRank(pts, skill.customMilestonesCsv))
                }

                RollupMode.NORMALIZED -> {
                    val pool = (if (descendants.isEmpty()) listOf(skill) else descendants).filter { it.current != null }
                    if (pool.isEmpty()) {
                        return NodeEvaluation(true, false, null, 0f, 0f, 0)
                    }
                    val avgPts = pool.map { evaluateNode(it, allSkills, bio).normalPoints }.average().toFloat().coerceIn(0f, 100f)
                    NodeEvaluation(false, false, null, avgPts, avgPts / 100f, milestonesToRank(avgPts, skill.customMilestonesCsv))
                }

                RollupMode.DIRECT -> {
                    val cur = skill.current ?: return NodeEvaluation(true, false, null, 0f, 0f, 0)
                    val spec = VerifiedBenchmarkCatalog.resolve(skill.benchmarkMetricCode, bio)
                    if (spec != null) {
                        val pct = VerifiedBenchmarkCatalog.computePercentile(spec, cur)
                        return NodeEvaluation(
                            isUntested = false,
                            hasVerifiedPercentile = true,
                            percentile = pct,
                            normalPoints = pct,
                            progressScore = (pct / 100f).coerceIn(0f, 1f),
                            rankIndex = percentileToRank(pct)
                        )
                    }

                    val pts = if (skill.target != null && skill.target > 0f) {
                        if (skill.lowerIsBetter) {
                            val baseline = max(skill.target * 1.45f, skill.target + 1f)
                            (((baseline - cur) / max(0.1f, baseline - skill.target)) * 100f).coerceIn(0f, 100f)
                        } else {
                            ((cur / skill.target) * 100f).coerceIn(0f, 100f)
                        }
                    } else {
                        ((cur / max(1f, cur + 10f)) * 100f).coerceIn(0f, 100f)
                    }
                    NodeEvaluation(false, false, null, pts, pts / 100f, milestonesToRank(pts, skill.customMilestonesCsv))
                }
            }
        }

        fun rankTitle(index: Int): String = RANKS[index.coerceIn(0, RANKS.lastIndex)]
    }
}

class AstralTreeView(
    context: Context,
    private val onSelectOrRelink: (String) -> Unit,
    private val onStartRelink: (String) -> Unit
) : View(context) {

    private var raw: List<LifeSkill> = emptyList()
    private var selectedId: String? = null
    private var relinkingId: String? = null
    private var bio: UserBiometrics = UserBiometrics()
    private var singleAreaMode: Boolean = false
    private val starNodes = mutableListOf<StarNode>()

    private var panX = 0f
    private var panY = 0f
    private var scale = 0.65f
    private var centeredOnce = false

    private val palette = listOf(
        Color.parseColor("#38BDF8"),
        Color.parseColor("#34D399"),
        Color.parseColor("#A78BFA"),
        Color.parseColor("#FBBF24"),
        Color.parseColor("#F472B6"),
        Color.parseColor("#2DD4BF"),
        Color.parseColor("#FB923C")
    )

    private val starDust: List<StarDust> = List(130) { idx ->
        val a = ((idx * 103 + 23) % 1000) / 1000f
        val b = ((idx * 199 + 61) % 1000) / 1000f
        val r = ((idx * 41 + 13) % 3) + 1.1f
        val alpha = 16 + ((idx * 29) % 34)
        StarDust((a - 0.5f) * 3600f, (b - 0.5f) * 3600f, r, alpha)
    }

    private val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val orbitRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = Color.parseColor("#182236")
        pathEffect = DashPathEffect(floatArrayOf(10f, 16f), 0f)
    }
    private val softGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 9f
        maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
    }
    private val linkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val nodeCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F8FAFC")
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 15f
        textAlign = Paint.Align.CENTER
    }

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scale = max(0.25f, min(2.2f, scale * detector.scaleFactor))
            invalidate()
            return true
        }
    })

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
            panX -= dx
            panY -= dy
            centeredOnce = true
            invalidate()
            return true
        }

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val wx = (e.x - panX) / scale
            val wy = (e.y - panY) / scale
            val hit = starNodes.lastOrNull { n -> hypot(wx - n.x, wy - n.y) <= n.radius + 18f }
            if (hit != null) onSelectOrRelink(hit.skill.id)
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            val wx = (e.x - panX) / scale
            val wy = (e.y - panY) / scale
            val hit = starNodes.lastOrNull { n -> hypot(wx - n.x, wy - n.y) <= n.radius + 20f }
            if (hit != null && hit.skill.parentId != null) onStartRelink(hit.skill.id)
        }
    })

    fun setSkills(
        list: List<LifeSkill>,
        activeId: String?,
        relinkSource: String?,
        biometrics: UserBiometrics,
        singleAreaMode: Boolean = false
    ) {
        raw = list.toList()
        selectedId = activeId
        relinkingId = relinkSource
        this.bio = biometrics
        this.singleAreaMode = singleAreaMode
        computeLayoutWithoutOverlap()
        invalidate()
    }

    fun recenter() {
        val w = width.coerceAtLeast(1).toFloat()
        val h = height.coerceAtLeast(1).toFloat()
        scale = if (singleAreaMode) 0.72f else 0.50f
        panX = w / 2f
        panY = h / 2f
        centeredOnce = true
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!centeredOnce && w > 0 && h > 0) recenter()
    }

    private fun areaColor(area: String): Int {
        val known = listOf("Physical", "Health", "Knowledge", "Career", "Social", "Practical", "Hobbies")
        val idx = known.indexOf(area)
        if (idx >= 0) return palette[idx % palette.size]
        return palette[kotlin.math.abs(area.hashCode()) % palette.size]
    }

    private fun computeLayoutWithoutOverlap() {
        starNodes.clear()
        if (raw.isEmpty()) return

        val roots = raw.filter { it.parentId == null || raw.none { p -> p.id == it.parentId } }
        if (roots.isEmpty()) return

        val sectorAngle = (Math.PI * 2.0) / roots.size.toDouble()
        val areaRadius = if (singleAreaMode) 190f else 340f

        roots.forEachIndexed { rIdx, root ->
            val rAngle = if (roots.size == 1) -Math.PI / 2.0 else (-Math.PI / 2.0 + rIdx * sectorAngle)
            val rx = (cos(rAngle) * areaRadius).toFloat()
            val ry = (sin(rAngle) * areaRadius).toFloat()
            val ev = MainActivity.evaluateNode(root, raw, bio)
            val rRadius = 48f + ev.rankIndex * 1.5f

            starNodes.add(
                StarNode(
                    skill = root,
                    x = rx,
                    y = ry,
                    radius = rRadius,
                    isUntested = ev.isUntested,
                    hasVerifiedPercentile = ev.hasVerifiedPercentile,
                    percentile = ev.percentile,
                    normalPoints = ev.normalPoints,
                    progressScore = ev.progressScore,
                    rankIndex = ev.rankIndex,
                    rankName = MainActivity.rankTitle(ev.rankIndex)
                )
            )

            fanChildren(
                parentId = root.id,
                parentX = rx,
                parentY = ry,
                parentRadius = rRadius,
                incomingAngle = rAngle,
                availableArc = if (roots.size == 1) Math.PI * 1.65 else sectorAngle * 0.92,
                baseDist = if (singleAreaMode) 235f else 270f
            )
        }

        resolveCollisions(roots.map { it.id }.toSet())
    }

    private fun fanChildren(
        parentId: String,
        parentX: Float,
        parentY: Float,
        parentRadius: Float,
        incomingAngle: Double,
        availableArc: Double,
        baseDist: Float
    ) {
        val children = raw.filter { it.parentId == parentId }
        if (children.isEmpty()) return

        val count = children.size
        val perChildArc = min(0.58, max(0.24, availableArc / max(1, count).toDouble()))
        val totalArc = min(Math.PI * 1.5, perChildArc * (count - 1))
        val startAngle = incomingAngle - totalArc / 2.0

        children.forEachIndexed { idx, child ->
            val angle = if (count == 1) incomingAngle else startAngle + (totalArc * idx.toDouble() / (count - 1).toDouble())
            val ringStagger = if (count >= 3 && idx % 2 == 1) 75f else 0f
            val dist = max(baseDist, parentRadius + 180f) + ringStagger

            val cx = parentX + (cos(angle) * dist).toFloat()
            val cy = parentY + (sin(angle) * dist).toFloat()

            val ev = MainActivity.evaluateNode(child, raw, bio)
            val radius = 36f + ev.rankIndex * 1.5f

            starNodes.add(
                StarNode(
                    skill = child,
                    x = cx,
                    y = cy,
                    radius = radius,
                    isUntested = ev.isUntested,
                    hasVerifiedPercentile = ev.hasVerifiedPercentile,
                    percentile = ev.percentile,
                    normalPoints = ev.normalPoints,
                    progressScore = ev.progressScore,
                    rankIndex = ev.rankIndex,
                    rankName = MainActivity.rankTitle(ev.rankIndex)
                )
            )

            fanChildren(
                parentId = child.id,
                parentX = cx,
                parentY = cy,
                parentRadius = radius,
                incomingAngle = angle,
                availableArc = max(0.32, perChildArc * 0.95),
                baseDist = max(210f, dist * 0.86f)
            )
        }
    }

    private fun resolveCollisions(rootIds: Set<String>) {
        val padding = 66f
        val iterations = 55
        for (iter in 0 until iterations) {
            for (i in 0 until starNodes.size) {
                for (j in i + 1 until starNodes.size) {
                    val a = starNodes[i]
                    val b = starNodes[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius + padding
                    if (dist < minDist) {
                        val safeDist = max(0.001f, dist)
                        val overlap = (minDist - safeDist) * 0.5f
                        val nx = dx / safeDist
                        val ny = dy / safeDist

                        val aRoot = a.skill.id in rootIds && iter > 25
                        val bRoot = b.skill.id in rootIds && iter > 25

                        if (!aRoot && !bRoot) {
                            a.x -= nx * overlap
                            a.y -= ny * overlap
                            b.x += nx * overlap
                            b.y += ny * overlap
                        } else if (!aRoot) {
                            a.x -= nx * overlap * 2f
                            a.y -= ny * overlap * 2f
                        } else if (!bRoot) {
                            b.x += nx * overlap * 2f
                            b.y += ny * overlap * 2f
                        }
                    }
                }
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.parseColor("#050811"))

        canvas.save()
        canvas.translate(panX, panY)
        canvas.scale(scale, scale)

        starDust.forEach { d ->
            dustPaint.alpha = d.alpha
            canvas.drawCircle(d.x, d.y, d.r, dustPaint)
        }
        canvas.drawCircle(0f, 0f, 340f, orbitRingPaint)
        canvas.drawCircle(0f, 0f, 660f, orbitRingPaint)

        val byId = starNodes.associateBy { it.skill.id }

        starNodes.forEach { item ->
            val color = if (item.isUntested) Color.parseColor("#334155") else areaColor(item.skill.area)
            val subtleGlow = min(0.45f, item.progressScore * 0.35f + item.rankIndex * 0.04f)
            val alpha = if (item.isUntested) 55 else (65 + subtleGlow * 140f).toInt().coerceIn(65, 205)

            val startXCenter: Float
            val startYCenter: Float
            val startRad: Float

            if (item.skill.parentId == null) {
                startXCenter = 0f
                startYCenter = 0f
                startRad = 40f
            } else {
                val parent = byId[item.skill.parentId] ?: return@forEach
                startXCenter = parent.x
                startYCenter = parent.y
                startRad = parent.radius
            }

            val angle = atan2((item.y - startYCenter).toDouble(), (item.x - startXCenter).toDouble())
            val sx = startXCenter + (cos(angle) * (startRad + 4f)).toFloat()
            val sy = startYCenter + (sin(angle) * (startRad + 4f)).toFloat()
            val ex = item.x - (cos(angle) * (item.radius + 4f)).toFloat()
            val ey = item.y - (sin(angle) * (item.radius + 4f)).toFloat()

            val isRelinkSource = item.skill.id == relinkingId
            val linkColor = if (isRelinkSource) Color.parseColor("#FDE047") else Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

            val path = Path().apply {
                moveTo(sx, sy)
                lineTo(ex, ey)
            }

            if (item.rankIndex >= 2 && !isRelinkSource && !item.isUntested) {
                softGlowPaint.color = Color.argb(
                    (16 + item.rankIndex * 6).coerceAtMost(48),
                    Color.red(color),
                    Color.green(color),
                    Color.blue(color)
                )
                canvas.drawPath(path, softGlowPaint)
            }

            linkPaint.color = linkColor
            linkPaint.strokeWidth = if (isRelinkSource) 6.5f else if (item.isUntested) 2.2f else min(5.5f, 2.2f + item.rankIndex * 0.5f)
            canvas.drawPath(path, linkPaint)
        }

        nodeCorePaint.color = Color.parseColor("#0D1322")
        canvas.drawCircle(0f, 0f, 40f, nodeCorePaint)
        glyphPaint.color = Color.parseColor("#94A3B8")
        glyphPaint.strokeWidth = 2.8f
        canvas.drawCircle(0f, 0f, 40f, glyphPaint)
        labelPaint.textSize = 18f
        canvas.drawText("LIFE", 0f, 6f, labelPaint)

        starNodes.forEach { item ->
            val color = if (item.isUntested) Color.parseColor("#475569") else areaColor(item.skill.area)
            val isSelected = item.skill.id == selectedId
            val isRelinkSource = item.skill.id == relinkingId

            if (!item.isUntested) {
                val haloAlpha = (10 + item.rankIndex * 7).coerceAtMost(48)
                softGlowPaint.color = Color.argb(haloAlpha, Color.red(color), Color.green(color), Color.blue(color))
                canvas.drawCircle(item.x, item.y, item.radius + 5f, softGlowPaint)
            }

            val fillAlpha = if (item.isUntested) 120 else (150 + item.rankIndex * 15).coerceAtMost(235)
            nodeCorePaint.color = if (item.isUntested) {
                Color.parseColor("#0F1420")
            } else {
                Color.argb(
                    fillAlpha,
                    (Color.red(color) * 0.13f).toInt(),
                    (Color.green(color) * 0.13f).toInt(),
                    (Color.blue(color) * 0.13f).toInt()
                )
            }
            canvas.drawCircle(item.x, item.y, item.radius, nodeCorePaint)

            drawRankGlyph(canvas, item, color, isSelected || isRelinkSource)

            val maxTextWidth = item.radius * 1.65f
            var textSize = min(20f, item.radius * 0.48f)
            labelPaint.textSize = textSize
            labelPaint.color = if (item.isUntested) Color.parseColor("#64748B") else Color.parseColor("#F8FAFC")
            var displayTitle = item.skill.title
            while (labelPaint.measureText(displayTitle) > maxTextWidth && textSize > 11f) {
                textSize -= 1.5f
                labelPaint.textSize = textSize
            }
            if (labelPaint.measureText(displayTitle) > maxTextWidth && displayTitle.length > 3) {
                while (displayTitle.length > 3 && labelPaint.measureText("$displayTitle…") > maxTextWidth) {
                    displayTitle = displayTitle.dropLast(1)
                }
                displayTitle = "$displayTitle…"
            }
            canvas.drawText(displayTitle, item.x, item.y + (textSize * 0.35f), labelPaint)

            val outerOffset = item.radius + (if (item.rankIndex >= 5) 26f else if (item.rankIndex >= 3) 20f else 14f)
            captionPaint.color = if (item.isUntested) Color.parseColor("#64748B") else Color.parseColor("#94A3B8")
            val rankCaption = if (item.isUntested) "Untested" else item.rankName
            canvas.drawText(rankCaption, item.x, item.y + outerOffset + 15f, captionPaint)

            if (item.skill.parentId != null) {
                val line2 = when {
                    item.isUntested -> "Dormant"
                    item.hasVerifiedPercentile && item.percentile != null ->
                        "${MainActivity.fmt(item.percentile)}th %ile"
                    else -> "${MainActivity.fmt(item.normalPoints)} pts"
                }
                canvas.drawText(line2, item.x, item.y + outerOffset + 33f, captionPaint)
            }
        }

        canvas.restore()
    }

    private fun drawRankGlyph(canvas: Canvas, item: StarNode, color: Int, highlighted: Boolean) {
        val r = item.radius
        glyphPaint.color = if (highlighted) Color.parseColor("#FDE047") else color
        glyphPaint.strokeWidth = if (highlighted) 4f else if (item.isUntested) 1.8f else 2.4f
        canvas.drawCircle(item.x, item.y, r, glyphPaint)

        if (item.isUntested) return

        if (item.rankIndex >= 1) {
            glyphPaint.strokeWidth = 1.6f
            canvas.drawCircle(item.x, item.y, r + 7f, glyphPaint)
        }
        if (item.rankIndex >= 2) {
            glyphPaint.strokeWidth = 2f
            val arm = 6f
            canvas.drawLine(item.x, item.y - r - 9f, item.x, item.y - r - 9f - arm, glyphPaint)
            canvas.drawLine(item.x, item.y + r + 9f, item.x, item.y + r + 9f + arm, glyphPaint)
            canvas.drawLine(item.x - r - 9f, item.y, item.x - r - 9f - arm, item.y, glyphPaint)
            canvas.drawLine(item.x + r + 9f, item.y, item.x + r + 9f + arm, item.y, glyphPaint)
        }
        if (item.rankIndex >= 3) {
            val inner = r + 9f
            val outer = r + 15f
            for (deg in listOf(45.0, 135.0, 225.0, 315.0)) {
                val rad = Math.toRadians(deg)
                canvas.drawLine(
                    item.x + (cos(rad) * inner).toFloat(),
                    item.y + (sin(rad) * inner).toFloat(),
                    item.x + (cos(rad) * outer).toFloat(),
                    item.y + (sin(rad) * outer).toFloat(),
                    glyphPaint
                )
            }
        }
        if (item.rankIndex >= 4) {
            val crown = Path().apply {
                moveTo(item.x - 14f, item.y - r - 14f)
                lineTo(item.x - 7f, item.y - r - 22f)
                lineTo(item.x, item.y - r - 16f)
                lineTo(item.x + 7f, item.y - r - 22f)
                lineTo(item.x + 14f, item.y - r - 14f)
            }
            canvas.drawPath(crown, glyphPaint)
        }
        if (item.rankIndex >= 5) {
            glyphPaint.strokeWidth = 2.2f
            canvas.drawCircle(item.x, item.y, r + 21f, glyphPaint)
        }
    }
}
