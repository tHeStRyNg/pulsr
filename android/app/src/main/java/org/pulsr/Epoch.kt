package org.pulsr

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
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
private val tabs = listOf("Home", "Health", "Journal", "Device")
private fun Double?.percent() = this?.let { "${it.roundToInt()}%" } ?: "—"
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
        Text(if (demo) "Simulated day" else "Journal sleep & recovery   ·   Recorded strain",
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
                        Line("Asleep · journal",entry?.asleepMinutes.time())
                        Line("Estimated sleep need",score.need.roundToInt().time())
                    } else {
                        Line("Overnight SDNN",entry?.sdnn?.let { "$it ms" } ?: "—")
                        Line("Resting heart rate",entry?.resting?.let { "$it bpm" } ?: "—")
                        Line("Prior nights",score.nights.toString())
                    }
                } else {
                    Text("Time in zones",fontSize=19.sp,fontWeight=FontWeight.Bold)
                    if (strain == null) Text("Set maximum HR and formula in Health, then add resting HR in Journal. Each minute needs 30 recorded seconds.")
                    strain?.zones?.forEachIndexed { j,n ->
                        Line(if (j == 0) "Below zone 1" else "Zone $j","$n min")
                        LinearProgressIndicator(progress={ n.toFloat()/strain.zones.sum() },modifier=Modifier.fillMaxWidth(),
                            color=listOf(slate,blue,green,amber,coral,purple)[j],trackColor=slate.copy(alpha=.2f))
                    }
                }
                Button(onClick={ detail = -1; navigate(if (i==2) 1 else 2) },modifier=Modifier.fillMaxWidth()) {
                    Text(if (i==2) "Open Health" else "Open Journal")
                }
            }
        }
    }
}

@Composable
internal fun Epoch(radio: Radio, scan: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val app = context as EpochApp
    val dbError by app.history.error.collectAsStateWithLifecycle()
    val journal = remember { Journal(context) }
    var ready by remember { mutableStateOf(false) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        journal.read()
        ready = true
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
    val log = if (demo) sampleLog else journal.entries
    val score = morning(today, log)
    val entry = log[today]
    val live by radio.latest.collectAsStateWithLifecycle()
    val preferences = remember { context.getSharedPreferences("strain-v1", 0) }
    var maxHr by remember { mutableStateOf(preferences.getString("max", "") ?: "") }
    var female by remember { mutableStateOf<Boolean?>(
        if (preferences.contains("formula")) preferences.getBoolean("formula", false) else null
    ) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val cleared by app.history.cleared.collectAsStateWithLifecycle()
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
        else female?.let { load(minutes.orEmpty(), entry?.resting ?: 0, maxHr.toIntOrNull() ?: 0, it) }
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
                Diagnostics(radio, scan)
            } else if (spanOpen) {
                SpanScreen(log, today, demo, { spanOpen = false }, { tab = 2 })
            } else key(tab, demo) {
                Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("EPOCH Health", fontSize = 26.sp, letterSpacing = (-1).sp, fontWeight = FontWeight.Black)
                            Caption(today.format(DateTimeFormatter.ofPattern("EEE, MMM d")))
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
                                Caption("Coach   /   Today")
                                Text(when {
                                    entry?.sdnn == null -> "Add an overnight SDNN reading to estimate recovery. Leave it blank if you only have RMSSD."
                                    score.nights < 7 -> "Calibrating · ${score.nights} of 7 prior nights. Use the same overnight measurement method."
                                    else -> "Recovery uses ${score.nights} prior nights. Open Journal to compare recent mornings."
                                })
                                entry?.asleepMinutes?.let {
                                    val shortfall = (score.need.roundToInt() - it).coerceAtLeast(0)
                                    Text(if (shortfall == 0) "You met the estimated sleep goal." else
                                        "Your logged sleep was ${shortfall.time()} below estimated need.")
                                }
                                score.recovery?.takeIf { score.nights >= 7 }?.let {
                                    val band = if (it >= 67) "14–18" else if (it >= 34) "10–14" else "4–10"
                                    Text("Pulsr daily strain reference $band. Gaps may reduce recorded strain.")
                                }
                                TextButton(onClick = { tab = 2 }) { Text("Open journal  →") }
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
                                Line("Resting HR · journal", entry?.resting?.let { "$it bpm" } ?: "—")
                                Line("SDNN · journal", entry?.sdnn?.let { "$it ms" } ?: "—")
                                Line("Sleep · journal", entry?.asleepMinutes.time())
                                Line("SpO₂ · manual", entry?.oxygen?.let { "$it%" } ?: "—")
                                Line("BP · manual", entry?.systolic?.let { "$it/${entry.diastolic} mmHg" } ?: "—")
                                Text("Enter cuff and oximeter readings in Journal. No automatic BP or SpO₂.", style = MaterialTheme.typography.bodySmall)
                            }
                            if (!demo) {
                                HistoryPanel(app, today)
                                Monitor(app,radio,entry?.resting,maxHr.toIntOrNull(),live != null)
                                CyclePanel(today)
                            }
                            Panel {
                                Caption("Daily strain   /   0–21")
                                Line("Strain", strain?.strain.one())
                                if (!demo) {
                                    Text("Add resting HR in Journal, enter your maximum HR and choose the Banister formula. Each completed minute needs 30 seconds of HR. Refreshes every 30 seconds.")
                                    NumberField("Maximum HR · bpm", maxHr) {
                                        maxHr = it
                                        preferences.edit().putString("max", it).apply()
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(female == false, { female = false; preferences.edit().putBoolean("formula", false).apply() }, { Text("Male") })
                                        FilterChip(female == true, { female = true; preferences.edit().putBoolean("formula", true).apply() }, { Text("Female") })
                                    }
                                    if (maxHr.isNotEmpty() && ((maxHr.toIntOrNull() ?: 0) !in 80..240 ||
                                        maxHr.toInt() <= (entry?.resting ?: 0))) Text("Use 80–240 bpm, above resting HR.")
                                    Line("Qualifying minutes", minutes?.size?.toString() ?: "—")
                                }
                                strain?.zones?.forEachIndexed { i, minutes ->
                                    Line(if (i == 0) "Below zone 1" else "Zone $i", "$minutes min")
                                    LinearProgressIndicator(progress = { minutes.toFloat()/strain.zones.sum() },
                                        modifier = Modifier.fillMaxWidth(), color = blue)
                                }
                            }
                        }
                        2 -> if (ready) JournalScreen(journal, log, today, score, demo)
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
            2 -> { line(5,2,20,2,20,22,5,22,5,2); line(9,8,16,8); line(9,13,14,13) }
            3 -> { drawCircle(ink,7*unit,style=stroke); line(8,6,8,2,16,2,16,6); line(8,18,8,22,16,22,16,18) }
        }
    }
}

@Composable
internal fun NumberField(label: String, value: String, update: (String) -> Unit) {
    OutlinedTextField(value, { input ->
        if (input.length <= 6 && input.all { it in '0'..'9' }) update(input)
    }, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
private fun JournalScreen(journal: Journal, log: Map<LocalDate, Night>, today: LocalDate,
                          score: Morning, demo: Boolean) {
    var day by remember(today) { mutableStateOf(today) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Panel {
        Caption("Today   /   Morning estimates")
        Line("Sleep need", score.need.roundToInt().time())
        Line("Performance", score.sleep.percent())
        Line("Recovery", score.recovery.percent())
        Line("Prior SDNN nights", "${score.nights} / 30")
        Text("Sleep uses a 7h 45m goal, recent shortfalls and default consistency and efficiency. Recovery calibrates over 7 prior nights.",
            style = MaterialTheme.typography.bodySmall)
    }
    if (!demo) Panel {
        Caption("Manual entry   /   Wake date")
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = !busy, onClick = { day = day.minusDays(1); message = "" }) { Text("‹ Prev") }
            Text(day.toString(), Modifier.weight(1f))
            TextButton(enabled = !busy && day < today, onClick = { day = day.plusDays(1); message = "" }) { Text("Next ›") }
        }
        val old = log[day]
        key(day,old) {
            var sleep by remember { mutableStateOf(old?.asleepMinutes?.toString().orEmpty()) }
            var sdnn by remember { mutableStateOf(old?.sdnn?.toString().orEmpty()) }
            var rest by remember { mutableStateOf(old?.resting?.toString().orEmpty()) }
            var oxygen by remember { mutableStateOf(old?.oxygen?.toString().orEmpty()) }
            var sys by remember { mutableStateOf(old?.systolic?.toString().orEmpty()) }
            var dia by remember { mutableStateOf(old?.diastolic?.toString().orEmpty()) }
            var more by remember { mutableStateOf(false) }
            val extra = remember { mutableStateMapOf<Contributor,String>().also { fields ->
                old?.extra?.forEach { (k,v) -> fields[k] = v.toString() }
            } }
            NumberField("Time asleep · minutes",sleep) { sleep = it; message = "" }
            NumberField("Overnight SDNN · ms",sdnn) { sdnn = it; message = "" }
            NumberField("Resting HR · bpm",rest) { rest = it; message = "" }
            NumberField("Oximeter SpO₂ · %",oxygen) { oxygen = it; message = "" }
            NumberField("Cuff systolic · mmHg",sys) { sys = it; message = "" }
            NumberField("Cuff diastolic · mmHg",dia) { dia = it; message = "" }
            TextButton(onClick = { more = !more }) {
                Text(if (more) "Hide Healthspan inputs" else "Healthspan inputs  +")
            }
            if (more) {
                Text("Daily totals or measurements. Leave unknown values blank. Whole numbers only.")
                journalExtras.forEach { k ->
                    NumberField("${k.label} · ${k.unit}", extra[k].orEmpty()) { extra[k] = it; message = "" }
                }
            }
            Text("Optional fields. Use SDNN only. Save keeps this entry locally until you delete it.", style = MaterialTheme.typography.bodySmall)
            fun write(entry: Night?) {
                busy = true
                scope.launch {
                    message = if (journal.save(day,entry)) {
                        if (entry == null) "Deleted" else "Saved on this phone"
                    } else "Save failed"
                    busy = false
                }
            }
            Row {
                Button(enabled = !busy, onClick = {
                    when {
                        (listOf(sleep,rest,sdnn,oxygen,sys,dia) + extra.values).all { it.isEmpty() } -> message = "Enter at least one value."
                        sleep.isNotEmpty() && sleep.toInt() !in 120..1200 -> message = "Use 120–1200 minutes."
                        sdnn.isNotEmpty() && sdnn.toInt() !in 1..500 -> message = "Use 1–500 ms."
                        rest.isNotEmpty() && rest.toInt() !in 20..180 -> message = "Use 20–180 bpm."
                        oxygen.isNotEmpty() && oxygen.toInt() !in 1..100 -> message = "Check percentage."
                        sys.isEmpty() != dia.isEmpty() -> message = "Enter both cuff values."
                        sys.isNotEmpty() && (dia.toInt() !in 1..299 || sys.toInt() !in (dia.toInt()+1)..300) ->
                            message = "Check systolic and diastolic values."
                        extra.any { (k,v) -> v.isNotEmpty() && v.toInt() !in k.range } ->
                            message = "Check Healthspan values and units."
                        (extra[Contributor.EASY]?.toIntOrNull() ?: 0) + (extra[Contributor.HARD]?.toIntOrNull() ?: 0) > 1440 ->
                            message = "Zone time exceeds one day."
                        else -> write(Night(sleep.toIntOrNull(),sdnn.toIntOrNull(),rest.toIntOrNull(),
                            oxygen.toIntOrNull(),sys.toIntOrNull(),dia.toIntOrNull(),
                            extra.filterValues { it.isNotEmpty() }.mapValues { it.value.toInt() }))
                    }
                }) { Text("Save entry") }
                if (old != null) TextButton(enabled = !busy, onClick = { write(null) }) { Text("Delete entry") }
            }
            if (message.isNotEmpty()) Text(message)
        }
    }
    Panel {
        Caption("Last 7 days   /   Sleep · Recovery")
        repeat(7) { i ->
            val date = today.minusDays(i.toLong())
            val data = morning(date,log)
            Line(date.format(DateTimeFormatter.ofPattern("EEE d")), "${data.sleep.percent()}   ·   ${data.recovery.percent()}")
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
        if (overnight) Text("20:00 previous day to 10:00 on this date. Coverage shows reception only. Log actual sleep manually.")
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
        text = { Text("This permanently removes local heart rate and RR history. Journal entries stay.") },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        confirmButton = { TextButton(onClick = {
            confirm = false
            scope.launch { app.history.clear(); revision++ }
        }) { Text("Delete all") } })
}
