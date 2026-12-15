package org.pulsr

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val blue = Color(0xFF479AFF)
private val green = Color(0xFF39DF91)
private val purple = Color(0xFFB5A3FF)
private val coral = Color(0xFFFF786E)
private val amber = Color(0xFFF5C448)
private val tabs = listOf("Home", "Health", "Sleep", "Device")
private fun Double?.percent() = this?.let { "${it.roundToInt()}%" } ?: "—"
private fun Double?.millis() = this?.let { "%.1f ms".format(it) } ?: "—"
private fun Double?.one() = this?.let { "%.1f".format(it) } ?: "—"
private fun Int?.time() = this?.let { "${it/60}h ${it%60}m" } ?: "—"

@Composable
internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
internal fun Caption(title: String) {
    Text(title.uppercase(), style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun Line(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Ring(label: String, value: String, ratio: Double?, tint: Color, click: () -> Unit) {
    val progress by animateFloatAsState(ratio?.toFloat()?.coerceIn(0f,1f) ?: 0f, label = label)
    Column(Modifier.clickable(onClick = click), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val r = size.minDimension / 2
                val width = r * .145f
                val stroke = Stroke(width,cap=StrokeCap.Butt)
                drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=.16f),Color.Transparent),radius=r))
                drawCircle(Color(0xFF3B4952),style=stroke)
                drawArc(Brush.sweepGradient(listOf(tint,tint.copy(alpha=.65f),tint)), -90f, 360f*progress, false, style=stroke)
                for (i in 0 until 20) {
                    val a = i*Math.PI/10
                    val u = Offset(cos(a).toFloat(),sin(a).toFloat())
                    drawLine(slate.copy(alpha=.48f),center+u*r*.78f,center+u*r*.84f,1.dp.toPx())
                }
            }
            Text(value,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Black,letterSpacing=(-.8).sp)
        }
        Text(label.uppercase(), color=tint, fontWeight=FontWeight.Bold,fontSize=11.sp,letterSpacing=1.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Overview(score: Morning, strain: Load?, log: Map<LocalDate,Night>, today: LocalDate,
                     demo: Boolean, navigate: (Int) -> Unit) {
    var detail by remember { mutableIntStateOf(-1) }
    val labels = listOf("Sleep","Recovery","Strain")
    val tints = listOf(Color(0xFFADD9FF),when {
        score.recovery == null || score.recovery >= 67 -> Color(0xFF57EC89)
        score.recovery >= 34 -> amber
        else -> coral
    },Color(0xFF35B7FF))
    val values = listOf(score.sleep.percent(),score.recovery.percent(),strain?.strain.one())
    val ratios = listOf(score.sleep?.div(100),score.recovery?.div(100),strain?.strain?.div(21))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF273D4B),Color(0xFF10181F),Color(0xFF14252A))))
        .padding(horizontal=12.dp,vertical=20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) {
            Text("D A I L Y   O V E R V I E W",color=frost,fontSize=11.sp,fontWeight=FontWeight.Bold)
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { i,label -> Box(Modifier.weight(1f)) {
                Ring(label,values[i],ratios[i],tints[i]) { detail=i }
            } }
        }
        HorizontalDivider(color=slate.copy(alpha=.23f))
        Text(if (demo) "Simulated day" else "Bracelet data   ·   Experimental estimates",
            color=frost,fontSize=12.sp,modifier=Modifier.align(Alignment.CenterHorizontally))
    }
    if (detail >= 0) {
        val i = detail
        ModalBottomSheet(onDismissRequest={ detail = -1 },containerColor=Color(0xFF121D25),contentColor=frost) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Box(Modifier.width(156.dp).align(Alignment.CenterHorizontally)) {
                    Ring(labels[i],values[i],ratios[i],tints[i]) { detail = -1 }
                }
                if (demo) Text("SYNTHETIC DEMO",color=amber)
                val entry = log[today]
                if (i < 2) {
                    val days = (6L downTo 0L).map { today.minusDays(it) }
                    val series = days.map { morning(it,log).let { m -> if (i==0) m.sleep else m.recovery } }
                    Text("7-day trend",fontWeight=FontWeight.Bold,fontSize=19.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                        days.forEachIndexed { j,day ->
                            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                                Text(series[j]?.roundToInt()?.toString() ?: "—",fontSize=12.sp)
                                Box(Modifier.width(13.dp).height(78.dp).clip(RoundedCornerShape(6.dp))
                                    .background(slate.copy(alpha=.15f)),contentAlignment=Alignment.BottomCenter) {
                                    series[j]?.let { fraction -> Box(Modifier.fillMaxWidth()
                                        .fillMaxHeight((fraction/100).toFloat().coerceIn(0f,1f)).background(tints[i])) }
                                }
                                Text(day.format(DateTimeFormatter.ofPattern("EE")).take(2),fontSize=12.sp)
                            }
                        }
                    }
                    if (i==0) {
                        Line("Estimated sleep",entry?.asleepMinutes.time())
                        Line("Estimated sleep need",score.need.roundToInt().time())
                        if (!demo) Text("Duration compared with estimated need. No sleep-stage or efficiency inputs.")
                    } else {
                        Line(if (demo) "Overnight SDNN" else "5 min RR spread",(entry?.rrSpread ?: entry?.sdnn)?.let { "$it ms" } ?: "—")
                        Line(if (demo) "Resting heart rate" else "Sleeping pulse",entry?.resting?.let { "$it bpm" } ?: "—")
                        Line("Prior nights",score.nights.toString())
                        if (!demo) Text("Experimental RR spread estimate. Needs three earlier qualifying nights. Not measured SDNN.")
                    }
                } else {
                    Text("Time in zones",fontSize=19.sp,fontWeight=FontWeight.Bold)
                    if (strain == null) Text("Waiting for an inferred sleeping pulse and qualifying HR minutes.")
                    strain?.zones?.forEachIndexed { j,n ->
                        Line(if (j == 0) "Below zone 1" else "Zone $j","$n min")
                        LinearProgressIndicator(progress={ n.toFloat()/strain.zones.sum() },modifier=Modifier.fillMaxWidth(),
                            color=listOf(slate,blue,green,amber,coral,purple)[j],trackColor=slate.copy(alpha=.2f))
                    }
                }
                Button(onClick={ detail = -1; navigate(if (i==2) 1 else 2) },modifier=Modifier.fillMaxWidth()) {
                    Text(if (i==2) "Open Health" else "Open Sleep")
                }
            }
        }
    }
}

@Composable
internal fun Epoch(radio: Radio, capture: Boolean, setCapture: (Boolean) -> Unit, scan: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val app = context as EpochApp
    val dbError by app.history.error.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10000)
            today = LocalDate.now()
        }
    }
    var tab by remember { mutableIntStateOf(0) }
    var demo by remember { mutableStateOf(false) }
    var spanOpen by remember(tab, demo) { mutableStateOf(false) }
    val sampleLog = remember(today) {
        (0L..380L).associate { offset ->
            val wave = (4 * sin(offset / 19.0)).roundToInt()
            today.minusDays(offset) to Night(440 + wave*6, 57 + wave, 55 + wave,
                extra = journalExtras.zip(listOf(84 + wave,42 + wave,12 + wave,22 + wave,
                    8200 + wave*340,46 + wave,78 + wave)).toMap())
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val cleared by app.history.cleared.collectAsStateWithLifecycle()
    val nights = remember(today,cleared) { mutableStateMapOf<LocalDate,AutoNight>() }
    LaunchedEffect(today,cleared,demo,lifecycle) {
        if (!demo) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val zone = ZoneId.systemDefault()
            while (true) {
                val now = Instant.now()
                for (offset in 0L..6L) {
                    val date = today.minusDays(offset)
                    if (offset in 1..5 && nights.containsKey(date)) continue
                    app.history.autoNight(date,zone,now)?.let { nights[date] = it }
                }
                delay(180000)
            }
        }
    }
    val log = if (demo) sampleLog else nights.mapNotNull { (day,data) ->
        data.night()?.let { day to it }
    }.toMap()
    val debt = remember(today,log) { sleepDebt(today,log) }
    val score = morning(today, log)
    val entry = log[today]
    val live by radio.latest.collectAsStateWithLifecycle()
    var minutes by remember(today, cleared, demo) { mutableStateOf<List<Double>?>(null) }
    LaunchedEffect(today, cleared, demo, radio.selected, live != null, lifecycle) {
        if (!demo) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val start = today.atStartOfDay(ZoneId.systemDefault()).toInstant()
                minutes = app.history.dailyMinutes(start, Instant.now())
                delay(30000)
            }
        }
    }
    val strain = if (demo) load(List(35) { 145.0 },51,185,false)
        else entry?.resting?.let { load(minutes.orEmpty(),it,187,false) }
    BackHandler(tab != 0 || demo) {
        if (spanOpen) spanOpen = false else if (tab != 0) tab = 0 else demo = false
    }
    Scaffold(modifier = Modifier.imePadding(), bottomBar = {
        NavigationBar {
            tabs.forEachIndexed { i, label ->
                NavigationBarItem(selected = tab == i, onClick = {
                    if (i == 3) demo = false
                    spanOpen = false
                    tab = i
                }, label = { Text(label) }, icon = { NavIcon(i) })
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (tab == 3) {
                Diagnostics(radio, scan, capture, setCapture)
            } else if (spanOpen) {
                SpanScreen(log, today, demo) { spanOpen = false }
            } else key(tab, demo) {
                Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("EPOCH HEALTH", fontSize = 26.sp, letterSpacing = (-1).sp, fontWeight = FontWeight.Black)
                            Text(versionDate(today,BuildConfig.VERSION_NAME),style=MaterialTheme.typography.labelMedium,letterSpacing=.8.sp)
                        }
                        if (demo) Button(onClick = { demo = false }) { Text("Exit demo") }
                        else OutlinedButton(onClick = { tab = 3 }) {
                            Text(if (radio.selected == null) "Connect" else radio.info["Battery"] ?: "Device")
                        }
                    }
                    if (demo) Text("DEMO  •  SYNTHETIC DATA", fontWeight = FontWeight.Bold)
                    if (!demo && dbError) Text("Storage error · some readings may be missing.")
                    when (tab) {
                        0 -> {
                            Overview(score,strain,log,today,demo) { tab = it }
                            PulseChart(app.history,demo,live?.reading?.bpm) { tab = 3 }
                            if (!demo) Panel {
                                Caption("Today   /   Phone recording")
                                Line("Recorder", when {
                                    live != null -> "Receiving HR"
                                    radio.selected != null -> "Waiting for HR"
                                    else -> "Stopped"
                                })
                                Line("Qualifying minutes", minutes?.size?.toString() ?: "—")
                                Text("All phone sessions today · no strap history imported",
                                    style = MaterialTheme.typography.bodySmall)
                                Line("Reconnect attempts", radio.retries.toString())
                                TextButton(onClick = { tab = 1 }) { Text("View saved hours & nights  →") }
                            }
                            Panel {
                                Caption("Overnight   /   Experimental")
                                Line("Estimated sleep",entry?.asleepMinutes.time())
                                Line("Sleep debt · ${debt.observed}/${debt.elapsed} nights",debt.balance.time())
                                Line("Sleeping pulse",entry?.resting?.let { "$it bpm" } ?: "—")
                                Text(if (demo) "Synthetic example" else nightStatus(nights[today]),
                                    style=MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { tab = 2 }) { Text("View sleep  →") }
                            }
                            if (radio.selected == null && !demo && !radio.scanning)
                                TextButton(onClick = { demo = true }) { Text("Explore synthetic demo") }
                        }
                        1 -> {
                            Button(onClick = { spanOpen = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Healthspan  ·  Age & pace  →")
                            }
                            Panel {
                                Caption("Health monitor")
                                Line("Heart rate", if (demo) "Example only" else live?.let { "${it.reading.bpm} bpm" } ?: "—")
                                Line("Latest RR", if (demo) "—" else live?.reading?.rrMs?.lastOrNull()?.let { "${it.roundToInt()} ms" } ?: "—")
                                Line("Sleeping pulse",entry?.resting?.let { "$it bpm" } ?: "—")
                                if (!demo) Line("Breathing · experimental",nights[today]?.breathing?.median?.let { "${it.one()} /min" } ?: "—")
                                if (!demo) Line("Sleep HRV · RMSSD",nights[today]?.hrv?.median.millis())
                                Line(if (demo) "SDNN" else "5 min RR spread", (entry?.rrSpread ?: entry?.sdnn)?.let { "$it ms" } ?: "—")
                                Line("Estimated sleep", entry?.asleepMinutes.time())
                                Text("No verified strap data for SpO₂, blood pressure or sleep stages.",style=MaterialTheme.typography.bodySmall)
                            }
                            if (!demo) {
                                val zone = java.time.ZoneId.systemDefault()
                                val motion by produceState(emptyMap<LocalDate,Int>(),radio.hasArchive,today,zone) {
                                    value = if (radio.hasArchive) motionChanges(radio.previewArchive().orEmpty(),zone) else emptyMap()
                                }
                                WristSteps(today,motion)
                            }
                            Panel {
                                Caption("Daily strain   /   0–21")
                                Line("Strain", strain?.strain.one())
                                if (!demo) {
                                    Text("Uses sleeping pulse and the Pulsr reference formula (187 bpm maximum, 0.64 / 1.92 coefficients). These are fixed model settings, not your measured maximum.")
                                    Line("Qualifying minutes", minutes?.size?.toString() ?: "—")
                                    val stress = if (live != null) stressLevel(radio.trace,entry?.resting,187) else null
                                    Line("Live HR stress proxy",stress?.let { "%.1f / 3".format(it) } ?: "—")
                                    Text("Activity also raises this estimate.",style=MaterialTheme.typography.bodySmall)
                                }
                                strain?.zones?.forEachIndexed { i, minutes ->
                                    Line(if (i == 0) "Below zone 1" else "Zone $i","$minutes min")
                                    LinearProgressIndicator(progress = { minutes.toFloat()/strain.zones.sum() },
                                        modifier = Modifier.fillMaxWidth(), color = blue)
                                }
                            }
                            if (!demo) HistoryPanel(app, today)
                        }
                        2 -> SleepScreen(today,log,debt,if (demo) emptyMap() else nights,demo)
                    }
                    Text("Device → Stop recording ends collection. Saved data stays on this phone.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun NavIcon(index: Int) {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(22.dp)) {
        val unit = size.width / 24
        val stroke = Stroke(2*unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(vararg coords: Int) {
            val path = Path()
            path.moveTo(coords[0]*unit, coords[1]*unit)
            for (i in 2 until coords.size step 2) path.lineTo(coords[i]*unit, coords[i+1]*unit)
            drawPath(path, ink, style = stroke)
        }
        when(index) {
            0 -> line(2,11,12,3,22,11,20,11,20,21,4,21,4,11,2,11)
            1 -> line(1,12,6,12,10,4,14,20,18,12,23,12)
            2 -> line(12,2,6,5,3,11,4,16,8,20,14,21,19,18,22,13,17,14,12,11,10,7,12,2)
            3 -> { drawCircle(ink,7*unit,style=stroke); line(8,6,8,2,16,2,16,6); line(8,18,8,22,16,22,16,18) }
        }
    }
}

private fun nightStatus(data: AutoNight?) = when {
    data == null -> "Checking stored bracelet readings…"
    data.covered < 140 -> "Waiting for overnight readings. Keep recording with the phone nearby."
    data.window == null -> "No clear start and wake pattern yet. Quiet wakefulness can resemble sleep."
    data.variability == null -> "Sleep window inferred. Insufficient continuous RR for recovery."
    else -> "Sleep window inferred. Recovery needs three earlier nights with reliable RR."
}

@Composable
private fun WeekBars(days: List<Pair<LocalDate,Int?>>, colors: List<Color>) {
    val peak = maxOf(1,days.maxOf { it.second ?: 0 })
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        for ((date,count) in days) {
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha=.06f)),
                    contentAlignment=Alignment.BottomCenter) {
                    when (val value = count) {
                        null -> Text("—",modifier=Modifier.align(Alignment.Center))
                        0 -> Text("0",style=MaterialTheme.typography.labelSmall)
                        else -> Box(Modifier.fillMaxWidth().fillMaxHeight(value.toFloat()/peak)
                            .background(Brush.verticalGradient(colors)))
                    }
                }
                Text(date.format(DateTimeFormatter.ofPattern("EE")).take(2),fontSize=12.sp)
            }
        }
    }
}

// Only archived motion changes, never manual entries or phone steps.
@Composable
internal fun WristSteps(today: LocalDate, totals: Map<LocalDate,Int>) {
    val days = (6L downTo 0L).map { today.minusDays(it) }.map { it to totals[it]?.takeIf { n -> n >= 0 } }
    Panel {
        Caption("WHOOP steps   /   7 days")
        Line("Today · observed increments",days.last().second?.toString() ?: "Unavailable")
        Text("Experimental wrist counter · partial archive only. Increments have no confirmed conversion to steps.")
        WeekBars(days,listOf(Color(0xFF67E7CC),Color(0xFF287FBF)))
        if (days.all { it.second == null }) {
            Text("No verified step count or motion data from the bracelet. A dash means unknown.")
        } else {
            days.forEach { (date,n) -> Line(date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),n?.toString() ?: "—") }
        }
    }
}

@Composable
private fun DebtPanel(debt: SleepDebt) {
    Panel {
        Caption("Sleep debt   /   Mon–Sun")
        Text(debt.balance.time(),fontSize=34.sp,fontWeight=FontWeight.Black)
        Text(if (debt.observed == 0) "Waiting for a recorded night."
            else "${debt.observed} of ${debt.elapsed} nights recorded this week" + if (debt.observed < debt.elapsed) " · Partial estimate" else "")
        WeekBars(debt.days.map { it.day to it.balance },listOf(amber,coral))
        if (debt.observed > 0) {
            Line("Total shortfall",debt.shortfall.time())
            Line("Paid back",debt.repaid.time())
            var expanded by remember { mutableStateOf(false) }
            TextButton(onClick={ expanded = !expanded }) { Text(if (expanded) "Hide nightly changes" else "Show nightly changes") }
            if (expanded) debt.days.take(debt.elapsed).forEach { point ->
                val change = point.change
                Line(point.day.format(DateTimeFormatter.ofPattern("EEE, MMM d")),when {
                    change == null -> "—"
                    change > 0 -> "+${change.time()}"
                    change < 0 -> "−${(-change).time()}"
                    else -> "No change"
                })
            }
        }
        Text("Each night below ${BASE_SLEEP_MINUTES.time()} adds to the balance. Extra sleep pays down earlier debt. Missing nights are skipped. The weekly balance resets on Monday by wake date.",
            style=MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SleepScreen(today: LocalDate, log: Map<LocalDate,Night>, debt: SleepDebt, nights: Map<LocalDate,AutoNight>, demo: Boolean) {
    val data = nights[today]
    val current = log[today]
    val window = data?.window
    val clock = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    fun time(minute: Long) = clock.format(Instant.ofEpochSecond(minute*60))
    Panel {
        Caption("Estimated sleep   /   Last night")
        Text(current?.asleepMinutes.time(),fontSize=36.sp,fontWeight=FontWeight.Black)
        if (!demo) Text(nightStatus(data))
        if (window != null) {
            Line("Local time",time(window.start)+" – "+time(window.end))
            val rows = window.minutes
            Line("Average sleeping pulse","${rows.map { it.pulse }.average().one()} bpm")
            Line("Minute range","${rows.minOf { it.pulse }.roundToInt()}–${rows.maxOf { it.pulse }.roundToInt()} bpm")
            val low = rows.minOf { it.pulse }-2
            val range = rows.maxOf { it.pulse }+2-low
            Canvas(Modifier.fillMaxWidth().height(108.dp)) {
                val dx = size.width/(window.end-window.start)
                rows.forEach { row ->
                    val x = dx*(row.minute-window.start)
                    val y = (size.height*(1-(row.pulse-low)/range)).toFloat()
                    drawLine(purple,Offset(x,size.height),Offset(x,y),dx.coerceAtLeast(1f))
                }
            }
            Caption("Sleeping pulse   /   Minute means")
        }
        Line("Median pulse",current?.resting?.let { "$it bpm" } ?: "—")
        if (!demo) {
            Line("Covered minutes · 18:00–12:00",data?.covered?.toString() ?: "—")
            Line("5 min RR spread",data?.variability?.let { "$it ms" } ?: "—")
            Text("Inferred from recorded pulse. Quiet rest can look like sleep. Gaps stay blank. No stage detection or offline backfill.",style=MaterialTheme.typography.bodySmall)
        }
    }
    SleepTimeline(today, window)
    if (!demo) Panel {
        Caption("Sleep HRV   /   RMSSD")
        Text(data?.hrv?.median.millis(),fontSize=30.sp,fontWeight=FontWeight.Black)
        val hrv = data?.hrv
        if (hrv != null) {
            Line("5 min windows passed","${hrv.blocks.size} / ${hrv.eligible}")
            Text(hrv.description)
        }
        Text("Experimental beat-to-beat estimate. Recovery uses a separate RR spread baseline.",style=MaterialTheme.typography.bodySmall)
    }
    if (!demo) Panel {
        Caption("Overnight breathing   /   Experimental")
        val summary = data?.breathing
        Text(summary?.median?.let { "${it.one()} breaths/min" } ?: "—",fontSize=28.sp,fontWeight=FontWeight.Bold)
        if (summary != null) {
            Line("Minutes passed","${summary.rates.size} / ${summary.eligible}")
            if (summary.median == null) Text("Need ${summary.required} minutes with steady beat timing and a clear rhythm.")
        } else Text("Waiting for inferred sleep.")
        val week = (6L downTo 0L).map { today.minusDays(it) }.map { it to nights[it]?.breathing?.median }
        if (week.any { it.second != null }) {
            Caption("Breaths per minute   /   7 nights")
            WeekBars(week.map { (day,rate) -> day to rate?.let { (it*10).roundToInt() } },listOf(purple,blue))
            var expanded by remember { mutableStateOf(false) }
            TextButton(onClick={ expanded = !expanded }) { Text(if (expanded) "Hide rates" else "Show nightly rates") }
            if (expanded) week.forEach { (day,rate) -> Line(day.format(DateTimeFormatter.ofPattern("EEE, MMM d")),rate.one()) }
        }
        Text("Estimated from changes in beat intervals. This cannot detect breathing problems.",style=MaterialTheme.typography.bodySmall)
    }
    DebtPanel(debt)
    Panel {
        Caption("Sleep duration   /   7 nights")
        for (offset in 0L..6L) {
            val day = today.minusDays(offset)
            val n = log[day]?.asleepMinutes
            Line(day.format(DateTimeFormatter.ofPattern("EEE, MMM d")), n.time())
            if (n != null) LinearProgressIndicator(progress={ min(1f,n/720f) },modifier=Modifier.fillMaxWidth(),color=purple)
        }
    }
}

@Composable
private fun HistoryPanel(app: EpochApp, today: LocalDate) {
    var day by remember(today) { mutableStateOf(today) }
    var overnight by remember { mutableStateOf(false) }
    var rows by remember(day, overnight) { mutableStateOf<Coverage?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val zone = ZoneId.systemDefault()
    val clock = DateTimeFormatter.ofPattern("HH:mm").withZone(zone)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    LaunchedEffect(day, overnight, revision, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val start = if (overnight) day.minusDays(1).atTime(20,0) else day.atStartOfDay()
            val end = if (overnight) day.atTime(10,0) else day.plusDays(1).atStartOfDay()
            while (true) {
                rows = app.history.summary(start.atZone(zone).toInstant(), end.atZone(zone).toInstant())
                delay(30000)
            }
        }
    }
    Panel {
        Caption("Saved heart rate   /   Phone")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!overnight, { overnight = false }, { Text("Day") })
            FilterChip(overnight, { overnight = true }, { Text("Overnight") })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = day > today.minusDays(7), onClick = { day = day.minusDays(1) }) { Text("‹ Prev") }
            Text(day.toString(), Modifier.weight(1f))
            TextButton(enabled = day < today, onClick = { day = day.plusDays(1) }) { Text("Next ›") }
        }
        if (overnight) Text("20:00 previous day to 10:00 on this date. Coverage shows reception only.")
        rows?.let { coverage ->
            val hours = coverage.hours
            val seconds = hours.sumOf { it.seconds }
            if (hours.isEmpty()) Text("No saved readings in this window.")
            else {
                Line("Last received", clock.format(Instant.ofEpochSecond(hours.first().last)))
                Line("Seconds with HR", "$seconds")
                Line("Seconds with RR", "${hours.sumOf { it.withRR }}")
                Line("Gaps of 1 min or longer", coverage.gaps.size.toString())
                if (coverage.gaps.isNotEmpty()) {
                    val time = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(zone)
                    Caption("Longest gaps   /   Phone")
                    coverage.gaps.take(if (expanded) 20 else 3).forEach { gap ->
                        val a = time.format(Instant.ofEpochSecond(gap.firstMissing))
                        val b = time.format(Instant.ofEpochSecond(gap.resumed))
                        Line("$a – $b", "${gap.seconds / 60}m ${gap.seconds % 60}s")
                    }
                }
                Text("Between received samples only. Includes intentional stops and phone clock changes.",
                    style = MaterialTheme.typography.bodySmall)
                Caption("Hour   /   Avg BPM · coverage")
                for (hour in hours.take(if (expanded) hours.size else 4)) {
                    Line(clock.format(Instant.ofEpochSecond(hour.start)), "${hour.mean} bpm  ·  ${hour.seconds}s")
                    LinearProgressIndicator(progress = { hour.seconds / 3600f },
                        modifier = Modifier.fillMaxWidth(), color = green)
                }
                if (hours.size > 4 || coverage.gaps.size > 3) TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Show less" else "Show all hours & up to 20 gaps")
                }
            }
        } ?: Text("Checking saved readings…")
        Text("All local sessions · refreshes every 30 seconds. Missing data stays blank. No strap backfill.",
            style = MaterialTheme.typography.bodySmall)
        if (app.radio.selected == null) TextButton(onClick = { confirm = true }) {
            Text("Clear all saved HR and RR")
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Delete all recorded hours?") },
        text = { Text("This permanently removes local heart rate and RR history. The separate history trial sample stays.") },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        confirmButton = { TextButton(onClick = {
            confirm = false
            scope.launch { app.history.clear(); revision++ }
        }) { Text("Delete all") } })
}
