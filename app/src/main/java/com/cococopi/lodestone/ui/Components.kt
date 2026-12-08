package com.cococopi.lodestone.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cococopi.lodestone.model.Server
import com.cococopi.lodestone.model.ServerStatus
import com.cococopi.lodestone.ui.theme.Ash
import com.cococopi.lodestone.ui.theme.Basalt
import com.cococopi.lodestone.ui.theme.BasaltDeep
import com.cococopi.lodestone.ui.theme.BasaltRaised
import com.cococopi.lodestone.ui.theme.Copper
import com.cococopi.lodestone.ui.theme.CopperBright
import com.cococopi.lodestone.ui.theme.Ember
import com.cococopi.lodestone.ui.theme.Field
import com.cococopi.lodestone.ui.theme.JetBrainsMono
import com.cococopi.lodestone.ui.theme.Line
import com.cococopi.lodestone.ui.theme.Parchment
import com.cococopi.lodestone.ui.theme.Rust
import com.cococopi.lodestone.ui.theme.Sage
import com.cococopi.lodestone.ui.theme.SpaceGrotesk
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LodestoneBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(BasaltDeep, Basalt, Color(0xFF0B0810), BasaltDeep)
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Copper.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.02f),
                    radius = size.width * 0.95f
                ),
                radius = size.width * 0.95f,
                center = Offset(size.width * 0.92f, size.height * 0.02f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF5A3A8C).copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.05f, size.height * 0.72f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.05f, size.height * 0.72f)
            )
            val step = size.width / 9f
            var x = 0f
            while (x <= size.width) {
                drawLine(Color.White.copy(alpha = 0.028f), Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(Color.White.copy(alpha = 0.022f), Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
        }
        content()
    }
}

@Composable
fun Mono(
    text: String,
    color: Color = Ash,
    size: androidx.compose.ui.unit.TextUnit = 9.5.sp,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    Text(
        text = text,
        color = color,
        fontFamily = JetBrainsMono,
        fontSize = size,
        fontWeight = weight,
        letterSpacing = 1.1.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    accent: Color = Line,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(BasaltRaised.copy(alpha = 0.92f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
            .padding(14.dp),
        content = content
    )
}

@Composable
fun Hairline(color: Color = Line, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun SectionHead(index: String, title: String, trailing: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Mono(index, color = Copper, weight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            color = Parchment,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 0.6.sp
        )
        Spacer(Modifier.weight(1f))
        if (trailing != null) Mono(trailing, color = Ash)
    }
}

@Composable
fun LdButton(
    label: String,
    onClick: () -> Unit,
    accent: Color = Copper,
    filled: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (filled && enabled) accent else Color.Transparent)
            .border(
                1.dp,
                when {
                    !enabled -> Line
                    filled -> Color.Transparent
                    else -> accent.copy(alpha = 0.7f)
                },
                RoundedCornerShape(2.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label.uppercase(),
            color = when {
                !enabled -> Ash.copy(alpha = 0.5f)
                filled -> Basalt
                else -> accent
            },
            fontFamily = JetBrainsMono,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
fun StatusPill(server: Server) {
    val tint = statusColor(server)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(tint)
        )
        Spacer(Modifier.width(6.dp))
        Mono(statusWord(server), color = tint, weight = FontWeight.Bold, size = 8.5.sp)
    }
}

@Composable
fun PowerRing(server: Server, size: Dp = 132.dp, onToggle: () -> Unit) {
    val target = when {
        server.isOnline -> 1f
        server.isBusy -> 0.55f
        server.status == ServerStatus.CRASHED -> 0.3f
        else -> 0.07f
    }
    val progress by animateFloatAsState(targetValue = target, label = "power")
    val tint = statusColor(server)

    Box(
        Modifier
            .size(size)
            .clickable(enabled = !server.isBusy, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outer = this.size.minDimension / 2f - 1.dp.toPx()
            val inner = outer - 7.dp.toPx()
            repeat(48) { i ->
                val angle = Math.toRadians(i * 7.5 - 90.0)
                val lit = i / 48f <= progress
                drawLine(
                    color = if (lit) tint else Line.copy(alpha = 0.6f),
                    start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                    end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                    strokeWidth = if (lit) 2f else 1f
                )
            }
            val inset = 14.dp.toPx()
            drawArc(
                color = Line.copy(alpha = 0.75f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawArc(
                color = tint,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                statusWord(server),
                color = tint,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(2.dp))
            Mono(
                if (server.isOnline) "TAP TO STOP" else "TAP TO BOOT",
                color = Ash,
                size = 7.5.sp
            )
        }
    }
}

@Composable
fun StatCell(
    label: String,
    value: String,
    accent: Color = Parchment,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Mono(label, color = Ash, size = 8.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            color = accent,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            maxLines = 1
        )
    }
}

@Composable
fun AggregateCell(modifier: Modifier = Modifier, label: String, value: String, accent: Color) {
    Column(
        modifier.padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Mono(label, color = Ash, size = 7.5.sp)
        Spacer(Modifier.height(5.dp))
        Text(
            value,
            color = accent,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
        )
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    accent: Color = Copper
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (enabled) Parchment else Ash,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                color = Ash,
                fontFamily = SpaceGrotesk,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Basalt,
                checkedTrackColor = accent,
                uncheckedThumbColor = Ash,
                uncheckedTrackColor = Field,
                uncheckedBorderColor = Line
            )
        )
    }
}

@Composable
fun LdField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    mono: Boolean = false,
    numeric: Boolean = false,
    singleLine: Boolean = true
) {
    Column(modifier) {
        Mono(label.uppercase(), color = Ash, size = 8.sp)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                color = Parchment,
                fontFamily = if (mono) JetBrainsMono else SpaceGrotesk,
                fontSize = if (mono) 13.sp else 14.5.sp,
                lineHeight = 20.sp
            ),
            cursorBrush = SolidColor(Copper),
            singleLine = singleLine,
            keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(Field)
                .border(1.dp, Line, RoundedCornerShape(2.dp))
                .padding(horizontal = 11.dp, vertical = 10.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            placeholder,
                            color = Ash.copy(alpha = 0.55f),
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
fun Stepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 1,
    max: Int = 100
) {
    Column(modifier) {
        Mono(label.uppercase(), color = Ash, size = 8.sp)
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(Field)
                .border(1.dp, Line, RoundedCornerShape(2.dp))
        ) {
            StepperButton("−") { onChange((value - 1).coerceAtLeast(min)) }
            Text(
                value.toString(),
                color = Parchment,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            StepperButton("+") { onChange((value + 1).coerceAtMost(max)) }
        }
    }
}

@Composable
private fun StepperButton(glyph: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(glyph, color = Copper, fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EmptyState(title: String, body: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .border(1.dp, Line, RoundedCornerShape(2.dp))
            .padding(22.dp)
    ) {
        Mono("NO SIGNAL", color = Copper, weight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(title, color = Parchment, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(6.dp))
        Text(body, color = Ash, fontFamily = SpaceGrotesk, fontSize = 12.5.sp, lineHeight = 18.sp)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            LdButton(actionLabel, onAction, filled = true)
        }
    }
}

@Composable
fun PlayerChip(name: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Field)
            .border(1.dp, Sage.copy(alpha = 0.35f), RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(50))
                .background(Sage.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(initials(name), color = Sage, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 8.sp)
        }
        Spacer(Modifier.width(7.dp))
        Text(name, color = Parchment, fontFamily = SpaceGrotesk, fontSize = 12.sp)
    }
}

@Composable
fun KeyRow(label: String, value: String, modifier: Modifier = Modifier, accent: Color = Parchment) {
    Row(modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Mono(label.uppercase(), color = Ash, size = 8.sp, modifier = Modifier.width(96.dp))
        Text(
            value,
            color = accent,
            fontFamily = SpaceGrotesk,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun AddressBar(address: String, onCopy: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(BasaltDeep)
            .border(1.dp, Copper.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Mono("CONNECT ADDRESS", color = Ash, size = 7.5.sp)
            Spacer(Modifier.height(3.dp))
            Text(address, color = CopperBright, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        LdButton("Copy", onCopy)
    }
}

@Composable
fun ChatLine(time: String, text: String, kind: Int) {
    val color = when (kind) {
        3 -> Rust
        2 -> Ember
        4 -> CopperBright
        1 -> Sage
        else -> Ash
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            time,
            color = Line,
            fontFamily = JetBrainsMono,
            fontSize = 9.sp,
            modifier = Modifier.width(58.dp)
        )
        Text(
            text,
            color = color,
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun InlineNotice(text: String, tint: Color = Copper) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(tint.copy(alpha = 0.08f))
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(2.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(5.dp).clip(RoundedCornerShape(50)).background(tint))
        Spacer(Modifier.width(8.dp))
        Text(text, color = tint, fontFamily = SpaceGrotesk, fontSize = 11.5.sp, lineHeight = 16.sp)
    }
}

@Composable
fun RowScope.StatRow(label: String, value: String, accent: Color) {
    Column(Modifier.weight(1f)) {
        Mono(label, color = Ash, size = 7.5.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = accent, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun MiniTag(text: String, tint: Color = Copper) {
    Text(
        text.uppercase(),
        color = tint,
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        fontSize = 7.5.sp,
        letterSpacing = 1.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(tint.copy(alpha = 0.1f))
            .border(1.dp, tint.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

@Composable
fun RememberedTextFieldPreview() {
    var value by remember { mutableStateOf("") }
    LdField("Label", value, { value = it })
}
