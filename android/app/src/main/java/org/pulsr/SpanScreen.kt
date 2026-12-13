package org.pulsr

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import kotlin.math.*

private val mint = Color(0xFF39DD9A)
private val yellow = Color(0xFFFFCA53)
private val red = Color(0xFFFF746D)
private val ice = Color(0xFF789CEE)
private fun Double?.formatOne() = this?.let { "%.1f".format(it) } ?: "—"

@Composable
internal fun SpanScreen(log: Map<LocalDate,Night>, today: LocalDate, demo: Boolean,
                        back: () -> Unit, journal: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("span-v1",0) }
    var profile by remember {
        val age = prefs.getInt("age",0)
        mutableStateOf(if (demo) AgeProfile(36,true) else if (age in 18..120)
            AgeProfile(age,prefs.getString("norm",null)?.toBooleanStrictOrNull()) else null)
    }
    var ageText by remember { mutableStateOf("") }
    var norm by remember { mutableStateOf<Boolean?>(null) }
    var graph by remember { mutableStateOf<String?>(null) }
    var longRange by remember { mutableStateOf(false) }
    val data = log.toMap()
    val result = remember(today, data, profile) { healthspan(today,data,profile) }
    val age = result.age
    val delta = age?.let { it - profile!!.years }
    val color = when {
        delta == null -> ice
        delta < -.05 -> mint
        delta > .05 -> red
        else -> yellow
    }
    BackHandler(graph != null) { graph = null }
    key(graph) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TextButton(onClick = { if (graph != null) graph = null else back() }) {
                Text(if (graph == null) "‹  Health" else "‹  Healthspan")
            }
            if (demo) Text("DEMO  •  SYNTHETIC DATA",fontWeight = FontWeight.Bold)
            Text(graph ?: "Healthspan", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            if (graph != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!longRange,{ longRange = false },{ Text("1 month") })
                    FilterChip(longRange,{ longRange = true },{ Text("6 months") })
                }
                val series = remember(graph,longRange,data,profile,today) {
                    val first = today.minusMonths(if (longRange) 6L else 1L)
                    val metric = Contributor.entries.find { it.label == graph }
                    val sundays = generateSequence(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))) {
                        it.minusWeeks(1)
                    }.takeWhile { it >= first }.toList().reversed()
                    (sundays + today).distinct().map { day ->
                        val snapshot = healthspan(day,data,profile)
                        day to when {
                            metric != null -> snapshot.factors[metric]?.mean
                            graph == "EPOCH Age" -> snapshot.age
                            else -> snapshot.pace
                        }
                    }
                }
                Trend(series)
            } else if (profile == null) {
                Panel {
                    Caption("Adult profile   /   18+")
                    Text("EPOCH Age uses your current age and journal history. Age and optional VO₂ reference stay on this phone.")
                    NumberField("Age in years",ageText) { ageText = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(norm == false,{ norm = if (norm == false) null else false },{ Text("Male norm") })
                        FilterChip(norm == true,{ norm = if (norm == true) null else true },{ Text("Female norm") })
                    }
                    Button(enabled = ageText.toIntOrNull() in 18..120, onClick = {
                        val n = ageText.toInt()
                        prefs.edit().putInt("age",n).putString("norm",norm?.toString()).apply()
                        profile = AgeProfile(n,norm)
                    }) { Text("Save adult profile") }
                    Text("For a preview without saving a profile, use the synthetic demo on Home.")
                }
            } else {
                Box(Modifier.fillMaxWidth().clickable { graph = "EPOCH Age" }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(226.dp)) {
                        drawCircle(Brush.radialGradient(0f to color.copy(alpha=.04f),
                            .68f to color.copy(alpha=.12f), .80f to color.copy(alpha=.65f),
                            .84f to color.copy(alpha=.9f), 1f to Color.Transparent))
                        drawCircle(color,size.minDimension*.41f,style = Stroke(2.dp.toPx()))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Caption("EPOCH Age")
                        Text(age.formatOne(),fontSize=46.sp,fontWeight=FontWeight.Bold)
                        Text(if (delta == null) "Calibrating" else when {
                            abs(delta) < .05 -> "On track"
                            else -> "${abs(delta).formatOne()} yr " + if (delta < 0) "younger" else "older"
                        })
                    }
                }
                Panel {
                    Line("Current age", "${profile!!.years} years")
                    Line("Recovery dates · 31 days", "${result.recoveries} / 21")
                    LinearProgressIndicator(progress = { min(1f,result.recoveries / 21f) },modifier = Modifier.fillMaxWidth())
                    Text(when {
                        result.recoveries < 21 -> "Log overnight SDNN on 21 distinct dates in 31 days to unlock estimates."
                        age == null -> "Need seven entries for a supported factor, such as sleep duration or resting HR."
                        else -> "Through ${result.asOf} · updated Sundays. Uses available entries across six months."
                    })
                    if (!demo) TextButton(onClick = journal) { Text("Add journal data  →") }
                }
                Panel {
                    TextButton(onClick = { graph = "Pace of Aging" }) { Text("Pace of Aging   ›") }
                    Text(result.pace?.let { "${it.formatOne()}×" } ?: "—",style = MaterialTheme.typography.headlineMedium)
                    Canvas(Modifier.fillMaxWidth().height(26.dp).padding(horizontal=10.dp)) {
                        val y = size.height/2
                        drawLine(Brush.horizontalGradient(listOf(mint,yellow,red)), Offset(0f,y),
                            Offset(size.width,y), 7.dp.toPx(),StrokeCap.Round)
                        result.pace?.let {
                            val center = Offset(size.width * ((it+1)/4).toFloat(),y)
                            drawCircle(Color.Black,10.dp.toPx(),center)
                            drawCircle(Color.White,7.dp.toPx(),center)
                        }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("−1.0×"); Text("1.0×"); Text("3.0×")
                    }
                    Text(if (result.pace == null) "Requires older entries and at least seven recent values per scored factor."
                        else "Projects the last 30 days over six months. 1.0× means unchanged habits.")
                }
                Text("Contributors",style = MaterialTheme.typography.titleLarge)
                Text("Pulsr-based wellness estimates. A dash means insufficient data. Tracked-only metrics have no age weight.")
                Contributor.entries.forEach { k ->
                    when (k) {
                        Contributor.SLEEP -> Caption("Sleep")
                        Contributor.EASY -> Caption("Strain")
                        Contributor.REST -> Caption("Fitness")
                        else -> Unit
                    }
                    val value = result.factors.getValue(k)
                    Surface(onClick = { graph = k.label },shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Line(k.label + "  ›", value.mean?.let { "${it.formatOne()} ${k.unit}" } ?: "—")
                            Text(when {
                                k in listOf(Contributor.EASY,Contributor.HARD,Contributor.STRENGTH,Contributor.LEAN) ->
                                    "Tracked only"
                                k == Contributor.VO2 && profile?.femaleNorm == null -> "Choose a VO₂ reference"
                                else -> value.years?.let { "%+.1f years".format(it) } ?: "Age impact pending"
                            } + " · ${value.count} entries",style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text("Experimental estimate from manually entered data. No biological age measurement or clinical prediction. Update your age each birthday.")
                if (!demo) TextButton(onClick = {
                    prefs.edit().clear().apply()
                    profile = null
                    ageText = ""
                    norm = null
                }) { Text("Remove age profile") }
            }
        }
    }
}

@Composable
private fun Trend(series: List<Pair<LocalDate,Double?>>) {
    val points = series.mapNotNull { it.second }
    val min = points.minOrNull() ?: 0.0
    val max = points.maxOrNull() ?: 0.0
    Panel {
        Caption("Weekly history   /   local")
        if (points.isEmpty()) Text("No history for this window.")
        else Canvas(Modifier.fillMaxWidth().height(146.dp).padding(8.dp)) {
            var last: Offset? = null
            val start = series.first().first.toEpochDay()
            val days = (series.last().first.toEpochDay()-start).coerceAtLeast(1)
            series.forEach { (day,value) ->
                last = value?.let {
                    val point = Offset(size.width*(day.toEpochDay()-start)/days,
                        if (max == min) size.height/2 else size.height*((max-it)/(max-min)).toFloat())
                    last?.let { line -> drawLine(ice,line,point,3.dp.toPx()) }
                    drawCircle(ice,4.dp.toPx(),point)
                    point
                }
            }
        }
        Text("Rolling estimates reconstructed with your current profile. Missing weeks break the line.")
        series.reversed().forEach { (day,value) -> Line(day.toString(),value.formatOne()) }
    }
}
