package com.example.myapplication.ui

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.example.myapplication.domain.SkillEvaluator
import com.example.myapplication.model.LifeSkill
import com.example.myapplication.model.UserBiometrics
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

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
        return palette[abs(area.hashCode()) % palette.size]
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
            val ev = SkillEvaluator.evaluateNode(root, raw, bio)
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
                    rankName = SkillEvaluator.rankTitle(ev.rankIndex)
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

            val ev = SkillEvaluator.evaluateNode(child, raw, bio)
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
                    rankName = SkillEvaluator.rankTitle(ev.rankIndex)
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
            val linkColor = if (isRelinkSource) {
                Color.parseColor("#FDE047")
            } else {
                Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            }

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
            linkPaint.strokeWidth = when {
                isRelinkSource -> 6.5f
                item.isUntested -> 2.2f
                else -> min(5.5f, 2.2f + item.rankIndex * 0.5f)
            }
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
                        "${SkillEvaluator.fmt(item.percentile)}th %ile"
                    else -> "${SkillEvaluator.fmt(item.normalPoints)} pts"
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
