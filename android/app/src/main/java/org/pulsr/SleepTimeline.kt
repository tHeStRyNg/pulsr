package org.pulsr

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

internal fun sleepViewport(selected: Int, width: Int) =
    (selected - width / 2).coerceIn(0,1440-width)

@Composable
internal fun SleepTimeline(today: LocalDate, window: SleepWindow?) {
    val zone = ZoneId.systemDefault()
    val start = today.atTime(12,0).atZone(zone).toEpochSecond()/60 - 1440
    val minutes = remember(window) { window?.minutes.orEmpty().associateBy { it.minute } }
    val anchor = ((window?.start ?: (start+720)) - start).toInt().coerceIn(0,1439)
    var selected by remember(start,anchor) { mutableIntStateOf(anchor) }
    var width by remember { mutableIntStateOf(1440) }
    var left by remember(start,anchor,width) { mutableIntStateOf(sleepViewport(selected,width)) }
    val clock = remember(zone) { DateTimeFormatter.ofPattern("HH:mm").withZone(zone) }
    fun instant(i: Int) = Instant.ofEpochSecond((start+i)*60)
    val row = minutes[start+selected]
    val accent = MaterialTheme.colorScheme.primary
    val dim = MaterialTheme.colorScheme.onSurface.copy(alpha=.08f)
    val lilac = Color(0xFF9678EA)
    Panel {
        Text("Sleep timeline",style=MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            for ((span,label) in listOf(5 to "5m",60 to "1h",1440 to "24h")) {
                FilterChip(selected=width==span,onClick={ width=span; left=sleepViewport(selected,span) },
                    label={ Text(label) },modifier=Modifier.weight(1f))
            }
        }
        Text(instant(selected).atZone(zone).format(DateTimeFormatter.ofPattern("EEE, MMM d  ·  HH:mm")),
            style=MaterialTheme.typography.titleLarge)
        Text(if (row == null) "No sleep estimate here" else "Inferred sleep · ${row.pulse.roundToInt()} bpm")
        Row {
            Column(Modifier.width(72.dp)) {
                for (label in listOf("Inferred","Awake","REM","Light","Deep")) {
                    Box(Modifier.height(34.dp),contentAlignment=Alignment.CenterStart) {
                        Text(label,style=MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Canvas(Modifier.fillMaxWidth().height(170.dp)
                    .semantics { contentDescription = "Inspect sleep timeline" }
                    .pointerInput(left,width) {
                        detectTapGestures { selected=left+(it.x/size.width*width).toInt().coerceIn(0,width-1) }
                    }.pointerInput(left,width) {
                        detectHorizontalDragGestures { change,_ ->
                            selected=left+(change.position.x/size.width*width).toInt().coerceIn(0,width-1)
                        }
                    }) {
                    val h=size.height/5
                    val dx=size.width/width
                    repeat(5) { i ->
                        drawRoundRect(dim,Offset(0f,h*i+h*.15f),Size(size.width,h*.7f),CornerRadius(5.dp.toPx()))
                    }
                    for (minute in minutes.keys) {
                        val pos=(minute-start-left).toInt()
                        if (pos in 0 until width) drawRect(lilac,Offset(dx*pos,h*.15f),Size(dx,h*.7f))
                    }
                    val x=(selected-left+.5f)*dx
                    drawLine(accent,Offset(x,0f),Offset(x,size.height),1.dp.toPx())
                    drawCircle(accent,4.dp.toPx(),Offset(x,h*.5f))
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(clock.format(instant(left)),style=MaterialTheme.typography.labelSmall)
                    Text(clock.format(instant(left+width)),style=MaterialTheme.typography.labelSmall)
                }
            }
        }
        Slider(value=selected.toFloat(),onValueChange={
            selected=it.roundToInt()
            left=sleepViewport(selected,width)
        },valueRange=0f..1439f,modifier=Modifier.semantics { contentDescription="Browse full sleep day" })
        Text("Drag the chart to inspect a minute. Use the slider to move across 24 hours.",style=MaterialTheme.typography.bodySmall)
        Text("Sleep stages unavailable · Empty lanes are placeholders. Gaps do not indicate wakefulness.",
            style=MaterialTheme.typography.bodySmall)
    }
}
