package com.example.myapplication

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.myapplication.data.SkillRepository
import com.example.myapplication.data.VerifiedBenchmarkCatalog
import com.example.myapplication.domain.SkillEvaluator
import com.example.myapplication.model.LifeSkill
import com.example.myapplication.model.RollupMode
import com.example.myapplication.model.UserBiometrics
import com.example.myapplication.ui.AstralTreeView
import com.example.myapplication.ui.SkillDialogs
import kotlin.math.max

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
        biometrics = SkillRepository.loadBiometrics(this)
        skills.clear()
        skills.addAll(SkillRepository.loadSkills(this))
        undoStack.clear()
        redoStack.clear()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050811"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        root.addView(buildTopBar())
        root.addView(buildControlPanel())

        val holder = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        canvasView = AstralTreeView(
            context = this,
            onSelectOrRelink = ::handleNodeClick,
            onStartRelink = ::startRelink
        )
        holder.addView(canvasView)
        root.addView(holder)

        setContentView(root)
        refresh()
    }

    private fun buildTopBar(): LinearLayout {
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

        topBar.addView(appTitle)
        topBar.addView(compactButton("←", 13f) { undo() })
        topBar.addView(compactButton("→", 13f) { redo() })
        topBar.addView(compactButton("Sources", 11.5f) {
            SkillDialogs.showAllSourcesDialog(this, skills, biometrics)
        })
        topBar.addView(compactButton("Account", 11.5f) {
            SkillDialogs.showAccountDialog(this, biometrics) { updated ->
                biometrics = updated
                SkillRepository.saveBiometrics(this, biometrics)
                refresh()
                Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show()
            }
        })
        topBar.addView(compactButton("Save", 11.5f) {
            SkillRepository.saveBiometrics(this, biometrics)
            SkillRepository.saveSkills(this, skills)
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        })
        topBar.addView(compactButton("Sync", 11.5f) {
            SkillDialogs.showExportImportDialog(
                context = this,
                serialized = SkillRepository.serializeSkills(skills),
                onImport = { raw ->
                    val imported = SkillRepository.parseSerializedSkills(raw)
                    if (imported.isNotEmpty()) {
                        recordHistoryBeforeChange()
                        skills.clear()
                        skills.addAll(imported)
                        selectedId = skills.firstOrNull()?.id
                        SkillRepository.saveSkills(this, skills)
                        refresh()
                        Toast.makeText(this, "Imported ${imported.size} nodes", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        })
        return topBar
    }

    private fun buildControlPanel(): LinearLayout {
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

        testToggleBtn = Button(this).apply {
            text = "Tested"
            setOnClickListener { toggleTestStatus() }
        }
        relinkBtn = Button(this).apply {
            text = "Re-Link"
            setOnClickListener { toggleRelinkMode() }
        }
        focusBtn = Button(this).apply {
            text = "Focus: All"
            setOnClickListener {
                focusAreaOnly = !focusAreaOnly
                canvasView.recenter()
                refresh()
            }
        }

        barRow.addView(Button(this).apply { text = "- Step"; setOnClickListener { nudge(-1f) } })
        barRow.addView(Button(this).apply { text = "+ Step"; setOnClickListener { nudge(+1f) } })
        barRow.addView(testToggleBtn)
        barRow.addView(Button(this).apply {
            text = "Node Source"
            setOnClickListener {
                getSelected()?.let { SkillDialogs.showSourceInfoDialog(this@MainActivity, it, skills, biometrics) }
            }
        })
        barRow.addView(Button(this).apply {
            text = "+ Skill"
            setOnClickListener { openCreateDialog(parentId = selectedId, isArea = false) }
        })
        barRow.addView(Button(this).apply {
            text = "+ Area"
            setOnClickListener { openCreateDialog(parentId = null, isArea = true) }
        })
        barRow.addView(relinkBtn)
        barRow.addView(Button(this).apply {
            text = "Edit"
            setOnClickListener { getSelected()?.let { openEditDialog(it) } }
        })
        barRow.addView(focusBtn)
        barRow.addView(Button(this).apply { text = "Center"; setOnClickListener { canvasView.recenter() } })
        barRow.addView(Button(this).apply {
            text = "Reset"
            setOnClickListener {
                SkillDialogs.confirmResetDialog(this@MainActivity) {
                    recordHistoryBeforeChange()
                    skills.clear()
                    skills.addAll(SkillRepository.defaultSkills())
                    selectedId = "phy_bench"
                    relinkingSourceId = null
                    focusAreaOnly = false
                    SkillRepository.saveSkills(this@MainActivity, skills)
                    refresh()
                }
            }
        })

        barScroll.addView(barRow)
        panel.addView(hudText)
        panel.addView(barScroll)
        return panel
    }

    private fun compactButton(label: String, sizeSp: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = sizeSp
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { onClick() }
        }
    }

    private fun handleNodeClick(clickedId: String) {
        val sourceId = relinkingSourceId
        if (sourceId != null) {
            when {
                sourceId == clickedId -> {
                    relinkingSourceId = null
                    Toast.makeText(this, "Re-link cancelled", Toast.LENGTH_SHORT).show()
                    refresh()
                }
                SkillEvaluator.wouldCreateCycle(sourceId, clickedId, skills) -> {
                    Toast.makeText(this, "Cannot attach under its own child", Toast.LENGTH_SHORT).show()
                }
                else -> {
                    recordHistoryBeforeChange()
                    if (SkillEvaluator.reparentSkill(skills, sourceId, clickedId)) {
                        SkillRepository.saveSkills(this, skills)
                    }
                    relinkingSourceId = null
                    Toast.makeText(this, "Attached skill to new parent", Toast.LENGTH_SHORT).show()
                    refresh()
                }
            }
        } else {
            selectedId = clickedId
            refresh()
        }
    }

    private fun startRelink(sourceId: String) {
        val node = skills.find { it.id == sourceId } ?: return
        relinkingSourceId = sourceId
        Toast.makeText(this, "Tap target node to attach ${node.title}", Toast.LENGTH_LONG).show()
        refresh()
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
        SkillRepository.saveSkills(this, skills)
        refresh()
    }

    private fun openCreateDialog(parentId: String?, isArea: Boolean) {
        SkillDialogs.showCreateDialog(this, skills, biometrics, parentId, isArea) { newSkill ->
            recordHistoryBeforeChange()
            skills.add(newSkill)
            selectedId = newSkill.id
            SkillRepository.saveSkills(this, skills)
            refresh()
        }
    }

    private fun openEditDialog(skill: LifeSkill) {
        SkillDialogs.showEditDialog(
            context = this,
            skill = skill,
            biometrics = biometrics,
            onSave = { updated ->
                val idx = skills.indexOfFirst { it.id == skill.id }
                if (idx != -1) {
                    recordHistoryBeforeChange()
                    skills[idx] = updated
                    SkillRepository.saveSkills(this, skills)
                    refresh()
                }
            },
            onDelete = {
                recordHistoryBeforeChange()
                val drop = mutableSetOf(skill.id)
                drop.addAll(SkillEvaluator.collectDescendants(skill.id, skills).map { it.id })
                skills.removeAll { it.id in drop }
                if (selectedId in drop) selectedId = skills.firstOrNull()?.id
                SkillRepository.saveSkills(this, skills)
                refresh()
            }
        )
    }

    private fun recordHistoryBeforeChange() {
        undoStack.addLast(SkillRepository.serializeSkills(skills))
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun undo() {
        if (undoStack.isEmpty()) {
            Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show()
            return
        }
        redoStack.addLast(SkillRepository.serializeSkills(skills))
        skills.clear()
        skills.addAll(SkillRepository.parseSerializedSkills(undoStack.removeLast()))
        SkillRepository.saveSkills(this, skills)
        refresh()
    }

    private fun redo() {
        if (redoStack.isEmpty()) {
            Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show()
            return
        }
        undoStack.addLast(SkillRepository.serializeSkills(skills))
        skills.clear()
        skills.addAll(SkillRepository.parseSerializedSkills(redoStack.removeLast()))
        SkillRepository.saveSkills(this, skills)
        refresh()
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
            VerifiedBenchmarkCatalog.resolve(sel.benchmarkMetricCode, biometrics)?.p20 ?: 10f
        }
        val nextVal = if (sel.lowerIsBetter) {
            (cur + dir * sel.step).coerceIn(0.5f, max(cur + 30f, (sel.target ?: 25f) * 2.5f))
        } else {
            val ceiling = max((sel.target ?: 100f) * 2.0f, 5000f)
            (cur + dir * sel.step).coerceIn(0f, ceiling)
        }
        skills[idx] = sel.copy(current = nextVal)
        SkillRepository.saveSkills(this, skills)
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
            val ev = SkillEvaluator.evaluateNode(sel, skills, biometrics)
            val rankName = if (ev.isUntested) "Untested" else SkillEvaluator.rankTitle(ev.rankIndex)
            val metricStr = if (ev.isUntested) {
                "UNTESTED"
            } else {
                val rawVal = if (ev.hasVerifiedPercentile && sel.rollupMode == RollupMode.BIG_3) {
                    val b3 = SkillEvaluator.collectBig3Total(sel.id, skills)
                    b3?.let { "${SkillEvaluator.fmt(it)}${sel.unit}" } ?: "${SkillEvaluator.fmt(ev.normalPoints)} pts"
                } else {
                    "${SkillEvaluator.fmt(sel.current)}${sel.unit}"
                }
                if (ev.hasVerifiedPercentile && ev.percentile != null) {
                    "$rawVal • ${SkillEvaluator.fmt(ev.percentile)}th %ile"
                } else {
                    "$rawVal • ${SkillEvaluator.fmt(ev.normalPoints)}/100 pts"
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
}
