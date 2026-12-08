package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Gear
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ApexOrange
import com.example.ui.theme.BrushedSteel
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.NavEmerald
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun RealisticSteeringWheel(
    wheelAngleDeg: Float,
    onSteeringActiveChange: (Boolean) -> Unit,
    onSteerDelta: (Float) -> Unit,
    onHornChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    wheelSize: Dp = 148.dp
) {
    val wheelDesc = stringResource(R.string.cd_steering_wheel)
    var hornPressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(wheelSize)
            .testTag("steering_wheel")
            .semantics { contentDescription = wheelDesc }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val distFromCenter = hypot(down.position.x - cx, down.position.y - cy)

                    val minDim = minOf(size.width, size.height).toFloat()
                    if (distFromCenter < minDim * 0.17f) {
                        hornPressed = true
                        onHornChange(true)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val p = event.changes.firstOrNull { it.id == down.id }
                            if (p == null || !p.pressed) break
                            p.consume()
                        }
                        hornPressed = false
                        onHornChange(false)
                    } else {
                        onSteeringActiveChange(true)
                        var prevAngle = atan2(down.position.y - cy, down.position.x - cx)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val p = event.changes.firstOrNull { it.id == down.id }
                            if (p == null || !p.pressed) break
                            val curAngle = atan2(p.position.y - cy, p.position.x - cx)
                            var diff = curAngle - prevAngle
                            if (diff > PI) diff -= (2.0 * PI).toFloat()
                            if (diff < -PI) diff += (2.0 * PI).toFloat()
                            onSteerDelta(Math.toDegrees(diff.toDouble()).toFloat() * 1.15f)
                            prevAngle = curAngle
                            p.consume()
                        }
                        onSteeringActiveChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.44f
            val rimThickness = radius * 0.21f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Subtle drop shadow under steering wheel
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = radius + rimThickness * 0.55f,
                center = center.copy(y = center.y + 6f)
            )

            rotate(degrees = wheelAngleDeg, pivot = center) {
                // Brushed aluminum 3 spokes (left, right, bottom)
                val spokeBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF8E96A3), Color(0xFF424A56), Color(0xFF6B7482)),
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y)
                )
                // Left spoke
                drawLine(
                    brush = spokeBrush,
                    start = Offset(center.x - radius * 0.88f, center.y + radius * 0.04f),
                    end = center,
                    strokeWidth = rimThickness * 0.95f,
                    cap = StrokeCap.Round
                )
                // Right spoke
                drawLine(
                    brush = spokeBrush,
                    start = Offset(center.x + radius * 0.88f, center.y + radius * 0.04f),
                    end = center,
                    strokeWidth = rimThickness * 0.95f,
                    cap = StrokeCap.Round
                )
                // Bottom spoke
                drawLine(
                    brush = spokeBrush,
                    start = Offset(center.x, center.y + radius * 0.88f),
                    end = center,
                    strokeWidth = rimThickness * 1.05f,
                    cap = StrokeCap.Round
                )

                // Outer stitched leather rim
                drawCircle(
                    color = Color(0xFF191C22),
                    radius = radius,
                    center = center,
                    style = Stroke(width = rimThickness)
                )
                // Metallic specular highlight on upper rim
                drawArc(
                    color = Color(0xFF4B5361),
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = rimThickness * 0.36f, cap = StrokeCap.Round)
                )
                // Inner leather stitch ring
                drawCircle(
                    color = Color(0xFF313742),
                    radius = radius - rimThickness * 0.36f,
                    center = center,
                    style = Stroke(width = 1.6f)
                )

                // Iconic 12-o'clock motorsport orange alignment marker
                drawArc(
                    color = ApexOrange,
                    startAngle = -96f,
                    sweepAngle = 12f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = rimThickness * 0.92f, cap = StrokeCap.Butt)
                )

                // Center airbag / horn hub
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3A414D), Color(0xFF1A1E25)),
                        center = center,
                        radius = radius * 0.34f
                    ),
                    radius = radius * 0.34f,
                    center = center
                )
                drawCircle(
                    color = if (hornPressed) ApexOrange else Color(0xFF667080),
                    radius = radius * 0.34f,
                    center = center,
                    style = Stroke(width = 2.4f)
                )
            }
        }

        // Center horn icon
        Icon(
            imageVector = Icons.Default.VolumeUp,
            contentDescription = stringResource(R.string.cd_horn),
            tint = if (hornPressed) ApexOrange else ChromeSilver.copy(alpha = 0.72f),
            modifier = Modifier.size((wheelSize.value * 0.16f).dp)
        )
    }
}

@Composable
fun AnalogSpeedometerGauge(
    speedKmh: Float,
    useMph: Boolean,
    gear: Gear,
    gearNumber: Int,
    modifier: Modifier = Modifier,
    gaugeSize: Dp = 112.dp
) {
    val displaySpeed = if (useMph) speedKmh * 0.621371f else speedKmh
    val maxScale = if (useMph) 140f else 220f
    val unitLabel = if (useMph) "MPH" else "KM/H"
    val step = if (useMph) 20 else 20

    Box(
        modifier = modifier.size(gaugeSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.46f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer metallic bezel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF14181F), Color(0xFF0A0D12)),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = BrushedSteel,
                radius = r,
                center = center,
                style = Stroke(width = 3.5f)
            )

            // Speed arc sweep (135 deg -> 405 deg = 270 deg)
            val startDeg = 135f
            val sweepTotal = 270f
            val speedFrac = (displaySpeed / maxScale).coerceIn(0f, 1f)
            drawArc(
                color = ApexOrange.copy(alpha = 0.25f),
                startAngle = startDeg,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.84f, center.y - r * 0.84f),
                size = Size(r * 1.68f, r * 1.68f),
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
            drawArc(
                color = ApexOrange,
                startAngle = startDeg,
                sweepAngle = sweepTotal * speedFrac,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.84f, center.y - r * 0.84f),
                size = Size(r * 1.68f, r * 1.68f),
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )

            // Ticks & scale numbers
            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(206, 214, 224)
                textSize = r * 0.19f
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            val totalTicks = (maxScale / 10).toInt()
            for (i in 0..totalTicks) {
                val frac = i / totalTicks.toFloat()
                val angleDeg = startDeg + frac * sweepTotal
                val rad = Math.toRadians(angleDeg.toDouble())
                val isMajor = (i * 10) % (step * 2) == 0 || i == totalTicks
                val innerR = if (isMajor) r * 0.71f else r * 0.78f
                val outerR = r * 0.88f
                drawLine(
                    color = if (frac > 0.82f) AlertRed else ChromeSilver.copy(alpha = if (isMajor) 0.9f else 0.45f),
                    start = Offset(center.x + cos(rad).toFloat() * innerR, center.y + sin(rad).toFloat() * innerR),
                    end = Offset(center.x + cos(rad).toFloat() * outerR, center.y + sin(rad).toFloat() * outerR),
                    strokeWidth = if (isMajor) 2.2f else 1.2f
                )
                if (isMajor && i < totalTicks) {
                    val labelR = r * 0.56f
                    val lx = center.x + cos(rad).toFloat() * labelR
                    val ly = center.y + sin(rad).toFloat() * labelR + textPaint.textSize * 0.35f
                    drawContext.canvas.nativeCanvas.drawText("${i * 10}", lx, ly, textPaint)
                }
            }

            // Needle
            val needleRad = Math.toRadians((startDeg + speedFrac * sweepTotal).toDouble())
            drawLine(
                color = ApexOrange,
                start = Offset(
                    center.x - cos(needleRad).toFloat() * (r * 0.14f),
                    center.y - sin(needleRad).toFloat() * (r * 0.14f)
                ),
                end = Offset(
                    center.x + cos(needleRad).toFloat() * (r * 0.78f),
                    center.y + sin(needleRad).toFloat() * (r * 0.78f)
                ),
                strokeWidth = 3.6f,
                cap = StrokeCap.Round
            )
            drawCircle(color = ChromeSilver, radius = r * 0.09f, center = center)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = (gaugeSize.value * 0.44f).dp)
        ) {
            Text(
                text = "${displaySpeed.toInt()}",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (gaugeSize.value * 0.145f).sp,
                color = ChromeSilver
            )
            val gearText = if (gear == Gear.DRIVE) "D$gearNumber · $unitLabel" else "${gear.label} · $unitLabel"
            Text(
                text = gearText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = (gaugeSize.value * 0.082f).sp,
                color = ApexOrange
            )
        }
    }
}

@Composable
fun TachometerAndFuelGauge(
    rpm: Float,
    fuelFraction: Float,
    modifier: Modifier = Modifier,
    gaugeSize: Dp = 104.dp
) {
    Box(
        modifier = modifier.size(gaugeSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.46f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF14181F), Color(0xFF0A0D12)),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = BrushedSteel,
                radius = r,
                center = center,
                style = Stroke(width = 3.2f)
            )

            // RPM arc: 150 deg -> 390 deg (240 deg total for 0..8k RPM)
            val startDeg = 150f
            val sweepTotal = 240f
            val rpmFrac = (rpm / 8000f).coerceIn(0f, 1f)

            // Redline zone (6.5k..8k)
            drawArc(
                color = AlertRed.copy(alpha = 0.78f),
                startAngle = startDeg + sweepTotal * (6.5f / 8f),
                sweepAngle = sweepTotal * (1.5f / 8f),
                useCenter = false,
                topLeft = Offset(center.x - r * 0.82f, center.y - r * 0.82f),
                size = Size(r * 1.64f, r * 1.64f),
                style = Stroke(width = 5f, cap = StrokeCap.Butt)
            )

            // Ticks 0..8
            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(198, 206, 218)
                textSize = r * 0.21f
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            for (i in 0..8) {
                val frac = i / 8f
                val rad = Math.toRadians((startDeg + frac * sweepTotal).toDouble())
                val innerR = r * 0.70f
                val outerR = r * 0.87f
                drawLine(
                    color = if (i >= 7) AlertRed else ChromeSilver,
                    start = Offset(center.x + cos(rad).toFloat() * innerR, center.y + sin(rad).toFloat() * innerR),
                    end = Offset(center.x + cos(rad).toFloat() * outerR, center.y + sin(rad).toFloat() * outerR),
                    strokeWidth = 2.2f
                )
                val lr = r * 0.54f
                drawContext.canvas.nativeCanvas.drawText(
                    "$i",
                    center.x + cos(rad).toFloat() * lr,
                    center.y + sin(rad).toFloat() * lr + textPaint.textSize * 0.35f,
                    textPaint
                )
            }

            // Fuel arc along the bottom (52 deg -> 128 deg)
            val fuelColor = when {
                fuelFraction < 0.20f -> AlertRed
                fuelFraction < 0.38f -> AmberWarning
                else -> NavEmerald
            }
            drawArc(
                color = Color(0xFF2B323D),
                startAngle = 52f,
                sweepAngle = 76f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.74f, center.y - r * 0.74f),
                size = Size(r * 1.48f, r * 1.48f),
                style = Stroke(width = 5.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = fuelColor,
                startAngle = 128f - 76f * fuelFraction.coerceIn(0f, 1f),
                sweepAngle = 76f * fuelFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - r * 0.74f, center.y - r * 0.74f),
                size = Size(r * 1.48f, r * 1.48f),
                style = Stroke(width = 5.5f, cap = StrokeCap.Round)
            )

            // RPM Needle
            val needleRad = Math.toRadians((startDeg + rpmFrac * sweepTotal).toDouble())
            drawLine(
                color = if (rpm > 6300f) AlertRed else ApexOrange,
                start = center,
                end = Offset(
                    center.x + cos(needleRad).toFloat() * (r * 0.76f),
                    center.y + sin(needleRad).toFloat() * (r * 0.76f)
                ),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawCircle(color = ChromeSilver, radius = r * 0.085f, center = center)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = (gaugeSize.value * 0.38f).dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocalGasStation,
                contentDescription = null,
                tint = if (fuelFraction < 0.22f) AlertRed else MutedSteel,
                modifier = Modifier.size((gaugeSize.value * 0.14f).dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "${(fuelFraction * 100).toInt()}%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = (gaugeSize.value * 0.095f).sp,
                color = if (fuelFraction < 0.22f) AlertRed else ChromeSilver
            )
        }
    }
}

@Composable
fun PedalControl(
    label: String,
    isGas: Boolean,
    pressed: Boolean,
    contentDescriptionText: String,
    testTagName: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val depressFraction by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 650f),
        label = "pedalDepress"
    )
    val accent = if (isGas) ApexOrange else AlertRed

    Box(
        modifier = modifier
            .testTag(testTagName)
            .semantics { contentDescription = contentDescriptionText }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) break
                        change.consume()
                    }
                    onPressedChange(false)
                }
            }
            .padding(top = (depressFraction * 5f).dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = if (isGas) {
                        listOf(Color(0xFF434C5B), Color(0xFF1D222B))
                    } else {
                        listOf(Color(0xFF2D333D), Color(0xFF14181F))
                    }
                )
            )
            .border(
                width = if (pressed) 2.dp else 1.2.dp,
                color = if (pressed) accent else BrushedSteel,
                shape = RoundedCornerShape(10.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 6.dp, horizontal = 6.dp)
        ) {
            repeat(if (isGas) 4 else 3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (pressed) accent.copy(alpha = 0.8f) else Color(0xFF566070))
                )
            }
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (pressed) accent else ChromeSilver
            )
        }
    }
}

@Composable
fun GearShifterBar(
    selectedGear: Gear,
    onSelectGear: (Gear) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CarbonBlack.copy(alpha = 0.88f))
            .border(1.dp, BrushedSteel, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Gear.entries.forEach { gear ->
            val selected = gear == selectedGear
            val bg by animateColorAsState(
                targetValue = if (selected) {
                    when (gear) {
                        Gear.REVERSE -> AlertRed
                        Gear.DRIVE -> NavEmerald
                        else -> ApexOrange
                    }
                } else CockpitSlate,
                label = "gearBg"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(width = 36.dp, height = 38.dp)
                    .testTag("gear_${gear.label.lowercase()}_button")
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .clickable { onSelectGear(gear) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = gear.label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (selected) CarbonBlack else ChromeSilver
                )
            }
        }
    }
}

@Composable
fun SignalCluster(
    leftActive: Boolean,
    rightActive: Boolean,
    hazardActive: Boolean,
    blinkPhase: Boolean,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onHazardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val leftLit = leftActive && blinkPhase
        val rightLit = rightActive && blinkPhase

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("left_signal_button")
                .clip(CircleShape)
                .background(if (leftLit) NavEmerald.copy(alpha = 0.28f) else GunmetalDark.copy(alpha = 0.85f))
                .border(1.dp, if (leftActive) NavEmerald else BrushedSteel, CircleShape)
                .clickable(onClick = onLeftClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_left_signal),
                tint = if (leftLit) NavEmerald else MutedSteel,
                modifier = Modifier.size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("hazard_button")
                .clip(CircleShape)
                .background(if (hazardActive) AlertRed.copy(alpha = 0.28f) else GunmetalDark.copy(alpha = 0.85f))
                .border(1.dp, if (hazardActive) AlertRed else BrushedSteel, CircleShape)
                .clickable(onClick = onHazardClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = stringResource(R.string.cd_hazard),
                tint = if (hazardActive && blinkPhase) AlertRed else MutedSteel,
                modifier = Modifier.size(17.dp)
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("right_signal_button")
                .clip(CircleShape)
                .background(if (rightLit) NavEmerald.copy(alpha = 0.28f) else GunmetalDark.copy(alpha = 0.85f))
                .border(1.dp, if (rightActive) NavEmerald else BrushedSteel, CircleShape)
                .clickable(onClick = onRightClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.cd_right_signal),
                tint = if (rightLit) NavEmerald else MutedSteel,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
