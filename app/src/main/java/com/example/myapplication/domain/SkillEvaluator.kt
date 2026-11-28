package com.example.myapplication.domain

import com.example.myapplication.data.VerifiedBenchmarkCatalog
import com.example.myapplication.model.LifeSkill
import com.example.myapplication.model.NodeEvaluation
import com.example.myapplication.model.RollupMode
import com.example.myapplication.model.UserBiometrics
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object SkillEvaluator {
    private val RANKS = listOf("Novice", "Beginner", "Intermediate", "Advanced", "Elite", "Exceptional")

    fun fmt(v: Float?): String =
        when {
            v == null -> "—"
            v % 1f == 0f -> v.toInt().toString()
            else -> String.format("%.1f", v)
        }

    fun rankTitle(index: Int): String = RANKS[index.coerceIn(0, RANKS.lastIndex)]

    fun collectDescendants(
        parentId: String,
        all: List<LifeSkill>,
        visited: MutableSet<String> = mutableSetOf()
    ): List<LifeSkill> {
        val out = mutableListOf<LifeSkill>()
        all.filter { it.parentId == parentId && visited.add(it.id) }.forEach { child ->
            out.add(child)
            out.addAll(collectDescendants(child.id, all, visited))
        }
        return out
    }

    fun collectBig3Total(nodeId: String, all: List<LifeSkill>): Float? {
        val desc = collectDescendants(nodeId, all)
        val targets = setOf("bench", "squat", "deadlift")
        val lifts = desc.filter { d ->
            val lower = d.title.lowercase()
            targets.any { lower.contains(it) } && d.current != null
        }
        if (lifts.isEmpty()) return null
        return lifts.sumOf { (it.current ?: 0f).toDouble() }.toFloat()
    }

    fun wouldCreateCycle(movingId: String, targetParentId: String, allSkills: List<LifeSkill>): Boolean {
        var cur: String? = targetParentId
        val visited = mutableSetOf<String>()
        while (cur != null && visited.add(cur)) {
            if (cur == movingId) return true
            cur = allSkills.find { it.id == cur }?.parentId
        }
        return false
    }

    fun reparentSkill(skills: MutableList<LifeSkill>, movingId: String, newParentId: String): Boolean {
        val idx = skills.indexOfFirst { it.id == movingId }
        val newParent = skills.find { it.id == newParentId } ?: return false
        if (idx == -1) return false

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
        return true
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
                val sumVal = if (descendants.isEmpty()) {
                    skill.current
                } else {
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

    private fun percentileToRank(pct: Float): Int = when {
        pct < 20f -> 0
        pct < 40f -> 1
        pct < 60f -> 2
        pct < 80f -> 3
        pct < 95f -> 4
        else -> 5
    }
}
