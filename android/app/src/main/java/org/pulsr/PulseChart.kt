package org.pulsr

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*
import kotlinx.coroutines.delay

internal data class Band(val low: Float, val high: Float, val mean: Float, val seconds: Int, val rr: Int)
internal data class PulseWindow(val start: Long, val step: Int, val bins: List<Band?>) {
    val active = bins.filterNotNull()
    val count = active.sumOf { it.seconds }
    val average = if (count == 0) null else (active.sumOf { it.mean.toDouble()*it.seconds } / count).roundToInt()
    val min = active.minOfOrNull { it.low }?.roundToInt()
    val max = active.maxOfOrNull { it.high }?.roundToInt()
    fun selectionTime(i: Int, zone: ZoneId = ZoneId.systemDefault()) =
        Instant.ofEpochSecond(start + i.toLong()*step).atZone(zone)
            .format(DateTimeFormatter.ofPattern("HH:mm:ss"))
    fun time(i: Int): String = Instant.ofEpochSecond(start + i.toLong()*step)
        .atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(if (step == 1) "HH:mm:ss" else "HH:mm"))
}

private val rose = Color(0xFFFF667D)
internal val frost = Color(0xFFDCE7EF)
internal val slate = Color(0xFF99ABB9)

@Composable
internal fun PulseChart(history: History, demo: Boolean, live: Int?, connect: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) }
    val step = listOf(1,12,288)[mode]
    val clear by history.cleared.collectAsStateWithLifecycle()
    var window by remember(mode,clear,demo) { mutableStateOf<PulseWindow?>(null) }
    var index by remember(mode,clear,demo) { mutableIntStateOf(-1) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(step,clear,demo,lifecycle,index >= 0) {
        if (index >= 0) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val end = Instant.now().epochSecond
                window = if (demo) PulseWindow(end - 300L*step,step,List(300) { i ->
                    val v = (76 + 8*sin(i*.08) + 3*cos(i*.41) + 32*exp(-((i-172)/29.0).pow(2))).toFloat()
                    Band(v-2,v+2,v,step,0)
                }) else history.pulse(end,step)
                delay(if (step == 1) 1000L else 15000L)
            }
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF202B36),Color(0xFF10171E))))
        .padding(17.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Heart rate",fontWeight = FontWeight.Bold,color = frost,fontSize = 19.sp,modifier=Modifier.weight(1f))
            listOf("5m","1h","24h").forEachIndexed { i,label ->
                Box(Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (mode == i) Color(0xFF405061) else Color.Transparent)
                    .clickable { mode = i }.padding(horizontal=11.dp,vertical=9.dp)) {
                    Text(label,color=if (mode==i) Color.White else slate,fontSize=13.sp,fontWeight=FontWeight.Bold)
                }
            }
        }
        val w = window
        val picked = w?.bins?.getOrNull(index)
        val current = if (index >= 0) picked?.mean?.roundToInt() else if (!demo && live != null) live
            else w?.active?.lastOrNull()?.mean?.roundToInt()
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(current?.toString() ?: "—",fontSize=39.sp,fontWeight=FontWeight.Black,color=Color.White)
            Text("  BPM",color=rose,fontSize=13.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (index >= 0 && w != null) {
                Column(horizontalAlignment=Alignment.End) {
                    Text(w.selectionTime(index),fontSize=25.sp,fontWeight=FontWeight.Bold,color=frost)
                    val date = Instant.ofEpochSecond(w.start + index.toLong()*step)
                        .atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                    Text(date,color=slate,fontSize=12.sp)
                }
            } else {
                val label = when {
                    demo -> "SYNTHETIC"
                    live != null -> "●  LIVE"
                    w != null && w.count > 0 -> "LAST  " + w.time(w.bins.indexOfLast { it != null })
                    else -> "PHONE HISTORY"
                }
                Text(label,color=frost,fontSize=12.sp)
            }
        }
        if (w == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        else if (w.count == 0) {
            Text("No phone readings in this window. Try a longer range or connect your strap.",color=slate)
            OutlinedButton(onClick=connect) { Text("Open device",color=frost) }
        } else {
            val top = (w.max!! + 6).toFloat()
            val span = top - w.min!! + 6
            Canvas(Modifier.fillMaxWidth().height(142.dp)
                .semantics { contentDescription = "Heart rate from ${w.min} to ${w.max} BPM. Average ${w.average}." }
                .pointerInput(mode) { detectTapGestures { index = (it.x / size.width * 299).roundToInt().coerceIn(0,299) } }
                .pointerInput(mode) { detectHorizontalDragGestures { change,_ ->
                    index = (change.position.x / size.width * 299).roundToInt().coerceIn(0,299)
                } }) {
                fun y(v: Float) = size.height*(top-v)/span
                val dx = size.width/299
                for (j in 0..4) {
                    val yy = size.height*j/4
                    drawLine(slate.copy(alpha=.16f),Offset(0f,yy),Offset(size.width,yy))
                }
                val fill = Brush.verticalGradient(listOf(rose.copy(alpha=.36f),Color.Transparent))
                var previous: Offset? = null
                w.bins.forEachIndexed { i,b ->
                    if (b == null) { previous=null; return@forEachIndexed }
                    val here = Offset(dx*i,y(b.mean))
                    drawLine(rose.copy(alpha=.45f),Offset(here.x,y(b.low)),Offset(here.x,y(b.high)),dx)
                    previous?.let { p ->
                        drawPath(Path().apply {
                            moveTo(p.x,size.height); lineTo(p.x,p.y); lineTo(here.x,here.y); lineTo(here.x,size.height); close()
                        },fill)
                        drawLine(rose,p,here,1.6.dp.toPx(),StrokeCap.Round)
                    } ?: drawCircle(rose,1.5.dp.toPx(),here)
                    previous = here
                }
                if (index >= 0) drawLine(frost,Offset(dx*index,0f),Offset(dx*index,size.height),1.dp.toPx())
                val at = if (index>=0) index else w.bins.indexOfLast { it != null }
                w.bins[at]?.let {
                    val p = Offset(dx*at,y(it.mean))
                    drawCircle(rose.copy(alpha=.22f),10.dp.toPx(),p)
                    drawCircle(Color.White,4.dp.toPx(),p)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                listOf(0,100,200,299).forEach { Text(w.time(it),color=slate,fontSize=11.sp) }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                listOf("LOW" to w.min,"AVG" to w.average,"HIGH" to w.max).forEach { (label,value) ->
                    Text("$label  $value",color=frost,fontWeight=FontWeight.Bold,fontSize=13.sp)
                }
            }
            if (index < 0) {
                Text("Drag to inspect  ·  ${step}s bins  ·  ${w.count}s recorded",fontSize=12.sp,color=slate)
            } else {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        val label = when {
                            picked == null -> "No reading here"
                            step == 1 -> "Selected second"
                            else -> "${step}s average from shown time"
                        }
                        Text(label,color=frost,fontSize=13.sp)
                        if (picked != null) Text("${picked.seconds}s recorded  ·  ${picked.rr}s with RR  ·  ${picked.low.roundToInt()}–${picked.high.roundToInt()} bpm",fontSize=12.sp,color=slate)
                        if (!demo && live != null) Text("Live · $live BPM",color=rose,fontSize=13.sp)
                    }
                    TextButton(onClick={ index = -1 }) { Text("Resume",color=frost) }
                }
            }
        }
    }
}

@Composable
internal fun ArchiveView(radio: Radio, history: History) {
    var rows by remember { mutableStateOf<List<HistoricalCandidate>?>(null) }
    var fields by remember { mutableStateOf<List<ArchiveFields>>(emptyList()) }
    var comparison by remember { mutableStateOf<ReplayAudit?>(null) }
    var failed by remember { mutableStateOf(false) }
    val clear by history.cleared.collectAsStateWithLifecycle()
    LaunchedEffect(clear) {
        comparison = null
        val decoded = radio.previewFields()
        fields = decoded.orEmpty()
        val preview = decoded?.mapNotNull { it.cardiac }
        rows = preview
        failed = preview == null
        if (!preview.isNullOrEmpty()) comparison = history.compare(preview)
    }
    Text("Private sample  ·  Unverified",fontWeight=FontWeight.Bold)
    if (fields.isNotEmpty()) {
        val temperatures = fields.mapNotNull { it.temperatureC }.sorted()
        val stateCount = fields.mapNotNull { it.state }.groupingBy { it }.eachCount()
        Text("Layout 18 · ${fields.size} unique seconds")
        if (temperatures.isNotEmpty()) {
            val median = (temperatures[(temperatures.size-1)/2]+temperatures[temperatures.size/2])/2
            Text("Candidate wrist temperature · %.2f °C (${temperatures.size} samples)".format(median))
        }
        Text("Band states · seconds, not sleep stages")
        for (state in BandState.entries) {
            Text("${state.name.lowercase()} · ${stateCount[state] ?: "—"}")
        }
        Text("Nonzero optical codes · ${fields.count { it.opticalCode != null }} · SpO₂ unavailable")
    }
    val samples = rows
    when {
        failed -> Text("Could not open the private sample.")
        samples == null -> LinearProgressIndicator()
        samples.isEmpty() -> Text("No unique recent layout 18 pulse readings recognized. The saved records may use a different layout or clock.")
        else -> {
            var selected by remember { mutableIntStateOf(0) }
            val sample = samples[selected.coerceIn(samples.indices)]
            val time = Instant.ofEpochSecond(sample.epochSecond).atZone(ZoneId.systemDefault())
            Text("Possible HR · ${sample.bpm} bpm",fontSize=22.sp,fontWeight=FontWeight.Black)
            Text(time.format(DateTimeFormatter.ofPattern("MMM d  HH:mm:ss")) + "  ·  Candidate device time")
            val low = samples.minOf { it.bpm } - 4
            val high = samples.maxOf { it.bpm } + 4
            Canvas(Modifier.fillMaxWidth().height(100.dp).background(Color(0xFF16232C),RoundedCornerShape(12.dp)).padding(10.dp)) {
                var prior: Offset? = null
                samples.forEachIndexed { i,value ->
                    val p = Offset(i * size.width / max(1,samples.lastIndex),size.height*(high-value.bpm)/(high-low))
                    if (i > 0 && value.epochSecond == samples[i-1].epochSecond+1)
                        drawLine(rose,prior!!,p,2.dp.toPx())
                    drawCircle(if (i == selected) Color.White else rose,if (i==selected) 4.dp.toPx() else 1.5.dp.toPx(),p)
                    prior = p
                }
            }
            if (samples.size > 1) Slider(value=selected.toFloat(),onValueChange={ selected=it.roundToInt() },
                valueRange=0f..samples.lastIndex.toFloat(),steps=samples.size-2)
            Line("Record order · gaps unjoined","${selected+1} / ${samples.size}")
            comparison?.let {
                Line("Same second and BPM",it.matched.toString())
                Line("Different BPM",it.conflicts.toString())
                Line("No phone reading",it.uncovered.size.toString())
            }
            Text("Compared against all phone sessions. Clock alignment and device identity are unverified. Excluded from scores.",fontSize=12.sp)
        }
    }
}
