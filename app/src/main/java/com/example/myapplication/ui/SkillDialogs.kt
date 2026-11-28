package com.example.myapplication.ui

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.myapplication.data.VerifiedBenchmarkCatalog
import com.example.myapplication.domain.SkillEvaluator
import com.example.myapplication.model.AgeBand
import com.example.myapplication.model.LeaderboardType
import com.example.myapplication.model.LifeSkill
import com.example.myapplication.model.MeasureType
import com.example.myapplication.model.RollupMode
import com.example.myapplication.model.SexCategory
import com.example.myapplication.model.UserBiometrics

object SkillDialogs {

    fun showAllSourcesDialog(
        context: Context,
        skills: List<LifeSkill>,
        biometrics: UserBiometrics
    ) {
        val scroll = ScrollView(context)
        val container = dialogContainer(context, bottomPadding = 24)

        val header = TextView(context).apply {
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

            val entryTv = TextView(context).apply {
                text = "• $sourceName\n  Modes: $typesSummary (${list.size} tables)\n  $usedByStr\n"
                textSize = 13f
                setPadding(0, 0, 0, 12)
            }
            container.addView(entryTv)
        }

        val unbackedNote = TextView(context).apply {
            text = "Unbacked / Custom / Sum Rollups:\nSkills without a matched source dataset use a Normalised Point Score (0–100 pts) and your personal rank milestones instead of a percentile."
            textSize = 12.5f
            setTextColor(Color.parseColor("#94A3B8"))
        }
        container.addView(unbackedNote)

        scroll.addView(container)

        AlertDialog.Builder(context)
            .setTitle("Linked Data Sources")
            .setView(scroll)
            .setPositiveButton("Close", null)
            .show()
    }

    fun showAccountDialog(
        context: Context,
        biometrics: UserBiometrics,
        onSave: (UserBiometrics) -> Unit
    ) {
        val box = dialogContainer(context)

        val safetyNote = TextView(context).apply {
            text = "Biometrics match age/sex reference data and your chosen leaderboard. Never attempt maximal lifts unsupervised."
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 0, 0, 14)
        }

        var chosenAge = biometrics.ageBand
        val ageBtn = enumPickerButton(
            context = context,
            title = "Select Age Band",
            prefix = "Age Band",
            entries = AgeBand.entries,
            initial = chosenAge,
            labelOf = { it.label }
        ) { chosenAge = it }

        var chosenSex = biometrics.sex
        val sexBtn = enumPickerButton(
            context = context,
            title = "Select Sex Category",
            prefix = "Sex Category",
            entries = SexCategory.entries,
            initial = chosenSex,
            labelOf = { it.label }
        ) { chosenSex = it }

        var chosenLb = biometrics.preferredLeaderboard
        val lbBtn = enumPickerButton(
            context = context,
            title = "Leaderboard Type",
            prefix = "Leaderboard",
            entries = LeaderboardType.entries,
            initial = chosenLb,
            labelOf = { it.label }
        ) { chosenLb = it }

        val bwEt = decimalEditText(context, "Bodyweight (kg)", SkillEvaluator.fmt(biometrics.bodyweightKg))

        box.addView(safetyNote)
        box.addView(ageBtn)
        box.addView(sexBtn)
        box.addView(lbBtn)
        box.addView(bwEt)

        AlertDialog.Builder(context)
            .setTitle("Account & Biometrics")
            .setView(box)
            .setPositiveButton("Save Profile") { _, _ ->
                val bw = bwEt.text.toString().toFloatOrNull()?.coerceIn(25f, 250f) ?: biometrics.bodyweightKg
                onSave(
                    UserBiometrics(
                        ageBand = chosenAge,
                        sex = chosenSex,
                        bodyweightKg = bw,
                        preferredLeaderboard = chosenLb
                    )
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun showSourceInfoDialog(
        context: Context,
        skill: LifeSkill,
        skills: List<LifeSkill>,
        biometrics: UserBiometrics
    ) {
        val eval = SkillEvaluator.evaluateNode(skill, skills, biometrics)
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
                "Current Percentile: ${eval.percentile?.let { "${SkillEvaluator.fmt(it)}th %ile" } ?: "Untested"}"
            ).joinToString("\n")
        } else {
            val reason = when {
                skill.parentId == null -> "Top-level life area aggregates child sub-skills into a Normalised Point Score."
                skill.current == null -> "Skill is currently marked Untested."
                skill.rollupMode == RollupMode.SUM_ALL -> "Rollup is set to 'Sum All' (no external percentile table for raw sums), so a Normalised Point Score and your personal rank milestones are used."
                skill.rollupMode == RollupMode.NORMALIZED -> "Rollup is set to 'Normalized' score; ranked by your personal rank milestones (${skill.customMilestonesCsv})."
                else -> "No external source dataset is attached; uses Normalised Point Score (${SkillEvaluator.fmt(eval.normalPoints)} pts) and your personal rank milestones (${skill.customMilestonesCsv})."
            }
            listOf(
                "Status: No Source-Backed Percentile",
                "Normalised Score: ${SkillEvaluator.fmt(eval.normalPoints)} / 100 pts",
                "Personal Milestones: ${skill.customMilestonesCsv}",
                "Details: $reason"
            ).joinToString("\n")
        }

        AlertDialog.Builder(context)
            .setTitle("Data Source • ${skill.title}")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    fun confirmResetDialog(context: Context, onConfirm: () -> Unit) {
        AlertDialog.Builder(context)
            .setTitle("Reset Constellation?")
            .setMessage("Restores default branches. Save or Sync first if needed.")
            .setPositiveButton("Reset") { _, _ -> onConfirm() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun showExportImportDialog(
        context: Context,
        serialized: String,
        onImport: (String) -> Unit
    ) {
        val box = dialogContainer(context)
        val dataInput = EditText(context).apply {
            setText(serialized)
            minLines = 5
            maxLines = 10
        }
        box.addView(dataInput)

        AlertDialog.Builder(context)
            .setTitle("Save / Export / Import")
            .setView(box)
            .setPositiveButton("Import Text") { _, _ ->
                onImport(dataInput.text.toString().trim())
            }
            .setNeutralButton("Copy") { _, _ ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("AstralLifeV10", serialized))
                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    fun showCreateDialog(
        context: Context,
        skills: List<LifeSkill>,
        biometrics: UserBiometrics,
        parentId: String?,
        isArea: Boolean,
        onCreate: (LifeSkill) -> Unit
    ) {
        val box = dialogContainer(context)

        val nameEt = EditText(context).apply {
            hint = if (isArea) "Area name (e.g. Discipline)" else "Skill name"
        }
        val curEt = decimalEditText(context, "Current value (blank = UNTESTED)")
        val tgtEt = decimalEditText(context, "Optional goal scale (blank = none)")
        val stepEt = decimalEditText(context, "Step per tap (default 1)")
        val unitEt = EditText(context).apply { hint = "Unit (e.g. kg, sec, reps, pts)" }
        val customMsEt = EditText(context).apply {
            setText("25, 50, 75, 90")
            hint = "Personal score milestones e.g. 25, 50, 75, 90"
        }

        val metricOptions = listOf(null to "None (Normalised Score Only)") + VerifiedBenchmarkCatalog.metricCodes()
        var chosenMetricCode: String? = null
        val metricBtn = metricPickerButton(context, metricOptions, 0) { code ->
            chosenMetricCode = code
            VerifiedBenchmarkCatalog.resolve(code, biometrics)?.let { unitEt.setText(it.unit) }
        }

        var chosenRollup = if (isArea) RollupMode.NORMALIZED else RollupMode.DIRECT
        val rollupBtn = enumPickerButton(
            context = context,
            title = "Rollup Mode",
            prefix = "Rollup",
            entries = RollupMode.entries,
            initial = chosenRollup,
            labelOf = { it.label }
        ) { chosenRollup = it }

        var lowerIsBetter = false
        val dirBtn = directionButton(context, lowerIsBetter) { lowerIsBetter = it }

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
            parentRefs.indexOfFirst { it?.id == parentId }.coerceAtLeast(0)
        } else 0

        val parentBtn = Button(context).apply {
            text = "Connect to: ${parentLabels[picked]}"
            setOnClickListener {
                AlertDialog.Builder(context)
                    .setTitle("Attach Under")
                    .setItems(parentLabels.toTypedArray()) { _, which ->
                        picked = which
                        text = "Connect to: ${parentLabels[picked]}"
                    }
                    .show()
            }
        }
        box.addView(parentBtn)

        AlertDialog.Builder(context)
            .setTitle(if (isArea) "New Life Area" else "New Skill")
            .setView(box)
            .setPositiveButton("Create") { _, _ ->
                val title = nameEt.text.toString().trim().ifEmpty { if (isArea) "New Area" else "New Skill" }
                val parent = parentRefs[picked]
                val area = parent?.area ?: title
                val cur = if (isArea) 1f else curEt.text.toString().toFloatOrNull()
                val tgt = if (isArea) null else tgtEt.text.toString().toFloatOrNull()?.coerceAtLeast(0.1f)
                val stp = if (isArea) 1f else (stepEt.text.toString().toFloatOrNull() ?: 1f).coerceAtLeast(0.05f)
                val unt = if (isArea) "area" else (unitEt.text.toString().trim().ifEmpty { "pts" })
                val spec = VerifiedBenchmarkCatalog.resolve(chosenMetricCode, biometrics)
                val msCsv = customMsEt.text.toString().trim().ifEmpty { "25, 50, 75, 90" }

                onCreate(
                    LifeSkill(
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
                        benchmarkMetricCode = if (isArea) null else chosenMetricCode,
                        customMilestonesCsv = msCsv
                    )
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun showEditDialog(
        context: Context,
        skill: LifeSkill,
        biometrics: UserBiometrics,
        onSave: (LifeSkill) -> Unit,
        onDelete: () -> Unit
    ) {
        val box = dialogContainer(context)

        val nameEt = EditText(context).apply {
            setText(skill.title)
            hint = "Name"
        }
        val curEt = decimalEditText(context, "Current (blank = UNTESTED)", skill.current?.let { SkillEvaluator.fmt(it) } ?: "")
        val tgtEt = decimalEditText(context, "Optional goal scale (blank = none)", skill.target?.let { SkillEvaluator.fmt(it) } ?: "")
        val stepEt = decimalEditText(context, "Step", SkillEvaluator.fmt(skill.step))
        val unitEt = EditText(context).apply {
            setText(skill.unit)
            hint = "Unit"
        }
        val customMsEt = EditText(context).apply {
            setText(skill.customMilestonesCsv)
            hint = "Personal score milestones e.g. 25, 50, 75, 90"
        }

        val metricOptions = listOf(null to "None (Normalised Score Only)") + VerifiedBenchmarkCatalog.metricCodes()
        val initialMetricIdx = metricOptions.indexOfFirst { it.first == skill.benchmarkMetricCode }.coerceAtLeast(0)
        var chosenMetricCode = metricOptions[initialMetricIdx].first
        val metricBtn = metricPickerButton(context, metricOptions, initialMetricIdx) { chosenMetricCode = it }

        var chosenRollup = skill.rollupMode
        val rollupBtn = enumPickerButton(
            context = context,
            title = "Rollup Mode",
            prefix = "Rollup",
            entries = RollupMode.entries,
            initial = chosenRollup,
            labelOf = { it.label }
        ) { chosenRollup = it }

        var lowerIsBetter = skill.lowerIsBetter
        val dirBtn = directionButton(context, lowerIsBetter) { lowerIsBetter = it }

        val untestBtn = Button(context).apply {
            text = if (skill.current == null) "State: Untested (Tap to enter value)" else "State: Tested (Tap to clear -> Untested)"
            setOnClickListener {
                if (skill.current != null) {
                    curEt.setText("")
                    text = "State: Will save as Untested"
                } else {
                    val fallback = VerifiedBenchmarkCatalog.resolve(chosenMetricCode, biometrics)?.p20 ?: 10f
                    curEt.setText(SkillEvaluator.fmt(fallback))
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

        AlertDialog.Builder(context)
            .setTitle("Edit ${skill.title}")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val rawCur = curEt.text.toString().trim()
                val newCur = if (rawCur.isBlank()) null else rawCur.toFloatOrNull()?.coerceAtLeast(0f)
                onSave(
                    skill.copy(
                        title = nameEt.text.toString().trim().ifEmpty { skill.title },
                        current = if (skill.parentId == null) skill.current else newCur,
                        target = if (skill.parentId == null) skill.target else tgtEt.text.toString().toFloatOrNull()?.coerceAtLeast(0.1f),
                        step = if (skill.parentId == null) skill.step else (stepEt.text.toString().toFloatOrNull() ?: skill.step).coerceAtLeast(0.05f),
                        unit = if (skill.parentId == null) skill.unit else (unitEt.text.toString().trim().ifEmpty { skill.unit }),
                        rollupMode = if (skill.parentId == null) skill.rollupMode else chosenRollup,
                        lowerIsBetter = if (skill.parentId == null) skill.lowerIsBetter else lowerIsBetter,
                        benchmarkMetricCode = if (skill.parentId == null) skill.benchmarkMetricCode else chosenMetricCode,
                        customMilestonesCsv = customMsEt.text.toString().trim().ifEmpty { "25, 50, 75, 90" }
                    )
                )
            }
            .setNeutralButton("Delete") { _, _ -> onDelete() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun dialogContainer(context: Context, bottomPadding: Int = 12): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 24, 44, bottomPadding)
        }
    }

    private fun decimalEditText(context: Context, hintText: String, initialText: String = ""): EditText {
        return EditText(context).apply {
            if (initialText.isNotEmpty()) setText(initialText)
            hint = hintText
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
    }

    private fun <T> enumPickerButton(
        context: Context,
        title: String,
        prefix: String,
        entries: List<T>,
        initial: T,
        labelOf: (T) -> String,
        onPicked: (T) -> Unit
    ): Button {
        val labels = entries.map(labelOf).toTypedArray()
        return Button(context).apply {
            text = "$prefix: ${labelOf(initial)}"
            setOnClickListener {
                AlertDialog.Builder(context)
                    .setTitle(title)
                    .setItems(labels) { _, which ->
                        val picked = entries[which]
                        onPicked(picked)
                        text = "$prefix: ${labelOf(picked)}"
                    }
                    .show()
            }
        }
    }

    private fun metricPickerButton(
        context: Context,
        options: List<Pair<String?, String>>,
        initialIdx: Int,
        onPicked: (String?) -> Unit
    ): Button {
        return Button(context).apply {
            text = "Source Dataset: ${options[initialIdx].second}"
            setOnClickListener {
                AlertDialog.Builder(context)
                    .setTitle("Verified Benchmark Dataset")
                    .setItems(options.map { it.second }.toTypedArray()) { _, which ->
                        text = "Source Dataset: ${options[which].second}"
                        onPicked(options[which].first)
                    }
                    .show()
            }
        }
    }

    private fun directionButton(
        context: Context,
        initialLowerIsBetter: Boolean,
        onChanged: (Boolean) -> Unit
    ): Button {
        var lower = initialLowerIsBetter
        return Button(context).apply {
            text = if (lower) "Direction: Lower is better" else "Direction: Higher is better"
            setOnClickListener {
                lower = !lower
                onChanged(lower)
                text = if (lower) "Direction: Lower is better" else "Direction: Higher is better"
            }
        }
    }
}
