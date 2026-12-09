package com.logicalladder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicalladder.plc.BslNode
import com.logicalladder.plc.CtdNode
import com.logicalladder.plc.CtuNode
import com.logicalladder.plc.EquNode
import com.logicalladder.plc.FflNode
import com.logicalladder.plc.FfuNode
import com.logicalladder.plc.GrtNode
import com.logicalladder.plc.JsrNode
import com.logicalladder.plc.LadderNode
import com.logicalladder.plc.LadderProgram
import com.logicalladder.plc.LadderRung
import com.logicalladder.plc.LesNode
import com.logicalladder.plc.LimNode
import com.logicalladder.plc.MathNode
import com.logicalladder.plc.MovNode
import com.logicalladder.plc.OnsNode
import com.logicalladder.plc.OsfNode
import com.logicalladder.plc.OsrNode
import com.logicalladder.plc.OteNode
import com.logicalladder.plc.OtlNode
import com.logicalladder.plc.OtuNode
import com.logicalladder.plc.ParallelBranchNode
import com.logicalladder.plc.PidNode
import com.logicalladder.plc.PlcSnapshot
import com.logicalladder.plc.RtoNode
import com.logicalladder.plc.SqoNode
import com.logicalladder.plc.TofNode
import com.logicalladder.plc.TonNode
import com.logicalladder.plc.XicNode
import com.logicalladder.plc.XioNode
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.ElevatedCard
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.LogixGreenDim
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.PanelAmber
import com.logicalladder.ui.theme.PanelAmberDim
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted

enum class WaveformChannelKind {
    OUTPUT_BIT,
    INPUT_BIT,
    NUMERIC_REG
}

data class WaveformChannelSpec(
    val key: String,
    val label: String,
    val kind: WaveformChannelKind
)

data class ScanWaveformSample(
    val scanCount: Long,
    val boolValues: Map<String, Boolean>,
    val numericValues: Map<String, Int>
)

object WaveformChannelExtractor {
    const val MAX_HISTORY_SAMPLES = 36
    const val MAX_TREND_SAMPLES = 150
    const val MAX_CHANNELS = 6

    fun extractChannels(
        rungs: List<LadderRung>,
        snapshot: PlcSnapshot,
        program: LadderProgram? = null,
        maxChannels: Int = MAX_CHANNELS
    ): List<WaveformChannelSpec> {
        val seen = linkedSetOf<String>()
        val outputs = mutableListOf<WaveformChannelSpec>()
        val numerics = mutableListOf<WaveformChannelSpec>()
        val inputs = mutableListOf<WaveformChannelSpec>()

        fun addOutput(tag: String) {
            if (tag.isNotBlank() && seen.add(tag)) {
                outputs += WaveformChannelSpec(tag, tag, WaveformChannelKind.OUTPUT_BIT)
            }
        }

        fun addNumeric(tag: String) {
            if (tag.isNotBlank() && seen.add(tag)) {
                numerics += WaveformChannelSpec(tag, tag, WaveformChannelKind.NUMERIC_REG)
            }
        }

        fun addInput(tag: String) {
            if (tag.isNotBlank() && seen.add(tag)) {
                inputs += WaveformChannelSpec(tag, tag, WaveformChannelKind.INPUT_BIT)
            }
        }

        fun scanInputs(nodes: List<LadderNode>) {
            nodes.forEach { node ->
                when (node) {
                    is XicNode -> addInput(node.tag)
                    is XioNode -> addInput(node.tag)
                    is OsrNode -> addOutput(node.outputBitTag)
                    is OsfNode -> addOutput(node.outputBitTag)
                    is OnsNode -> addOutput(node.tag)
                    is GrtNode -> addNumeric(node.tag)
                    is LesNode -> addNumeric(node.tag)
                    is EquNode -> addNumeric(node.tag)
                    is LimNode -> addNumeric(node.tag)
                    is ParallelBranchNode -> node.branches.forEach(::scanInputs)
                    else -> Unit
                }
            }
        }

        val allRungs = program?.allRoutines()?.flatMap { it.rungs } ?: rungs
        allRungs.forEach { rung ->
            rung.outputs.forEach { out ->
                when (out) {
                    is OteNode -> addOutput(out.tag)
                    is OtlNode -> addOutput(out.tag)
                    is OtuNode -> addOutput(out.tag)
                    is TonNode -> addOutput("${out.tag}.DN")
                    is TofNode -> addOutput("${out.tag}.DN")
                    is RtoNode -> addOutput("${out.tag}.DN")
                    is CtuNode -> addOutput("${out.tag}.DN")
                    is CtdNode -> addOutput("${out.tag}.CD")
                    is MovNode -> {
                        addNumeric(out.destTag)
                        out.sourceTag?.let { addNumeric(it) }
                    }
                    is MathNode -> {
                        addNumeric(out.destTag)
                        out.sourceATag?.let { addNumeric(it) }
                        out.sourceBTag?.let { addNumeric(it) }
                    }
                    is BslNode -> {
                        addInput(out.bitTag)
                        addNumeric(out.arrayTag)
                        addOutput("${out.arrayTag}.UL")
                    }
                    is SqoNode -> {
                        addNumeric(out.destTag)
                        addNumeric("${out.sequencerTag}.POS")
                    }
                    is FflNode -> {
                        addNumeric(out.sourceTag)
                        addNumeric("${out.fifoTag}.LEN")
                    }
                    is FfuNode -> {
                        addNumeric(out.destTag)
                        addNumeric("${out.fifoTag}.LEN")
                    }
                    is PidNode -> {
                        addNumeric(out.pvTag)
                        addNumeric(out.spTag)
                        addNumeric(out.cvTag)
                    }
                    else -> Unit
                }
            }
            scanInputs(rung.inputs)
        }

        // Balance outputs, numerics, and inputs within maxChannels
        val combined = mutableListOf<WaveformChannelSpec>()
        val halfOut = (maxChannels / 2).coerceAtLeast(2)
        val halfNum = (maxChannels / 2).coerceAtLeast(2)
        combined += outputs.take(halfOut)
        combined += numerics.take(halfNum)
        combined += inputs
        if (combined.size < maxChannels) {
            outputs.drop(halfOut).forEach { if (combined.size < maxChannels) combined += it }
            numerics.drop(halfNum).forEach { if (combined.size < maxChannels) combined += it }
        }
        if (combined.isEmpty()) {
            snapshot.boolTags.keys.take(maxChannels).forEach { key ->
                combined += WaveformChannelSpec(key, key, WaveformChannelKind.OUTPUT_BIT)
            }
        }
        return combined.take(maxChannels)
    }

    fun captureSample(
        channels: List<WaveformChannelSpec>,
        snapshot: PlcSnapshot
    ): ScanWaveformSample {
        val boolMap = buildMap {
            channels.filter { it.kind != WaveformChannelKind.NUMERIC_REG }.forEach { ch ->
                put(ch.key, resolveBool(snapshot, ch.key))
            }
        }
        val numMap = buildMap {
            channels.filter { it.kind == WaveformChannelKind.NUMERIC_REG }.forEach { ch ->
                put(ch.key, resolveNumeric(snapshot, ch.key))
            }
        }
        return ScanWaveformSample(
            scanCount = snapshot.scanCount,
            boolValues = boolMap,
            numericValues = numMap
        )
    }

    fun appendSample(
        history: List<ScanWaveformSample>,
        channels: List<WaveformChannelSpec>,
        snapshot: PlcSnapshot,
        maxHistory: Int = MAX_HISTORY_SAMPLES
    ): List<ScanWaveformSample> {
        val sample = captureSample(channels, snapshot)
        val last = history.lastOrNull()
        val updated = when {
            last == null || snapshot.scanCount < last.scanCount -> listOf(sample)
            snapshot.scanCount == last.scanCount -> history.dropLast(1) + sample
            else -> (history + sample).takeLast(maxHistory)
        }
        return updated
    }

    private fun resolveBool(snapshot: PlcSnapshot, tag: String): Boolean {
        if (tag.contains('.')) {
            val parts = tag.split('.', limit = 2)
            val base = parts[0]
            val member = parts[1]
            snapshot.timers[base]?.let { t ->
                return when (member) {
                    "EN" -> t.en
                    "TT" -> t.tt
                    "DN" -> t.dn
                    else -> false
                }
            }
            snapshot.counters[base]?.let { c ->
                return when (member) {
                    "CU" -> c.cu
                    "CD" -> c.cd
                    "DN" -> c.dn
                    else -> false
                }
            }
            snapshot.shiftRegisters[base]?.let { sr ->
                if (member == "UL") return sr.unloadedBit
                val bitIdx = member.toIntOrNull()
                if (bitIdx != null) return sr.bits.getOrElse(bitIdx) { false }
            }
            snapshot.sequencers[base]?.let { sq ->
                if (member == "DN") return sq.dn
            }
            snapshot.fifos[base]?.let { q ->
                return when (member) {
                    "EM" -> q.em
                    "DN" -> q.dn
                    else -> false
                }
            }
        }
        return snapshot.boolTags[tag] == true
    }

    private fun resolveNumeric(snapshot: PlcSnapshot, tag: String): Int {
        if (tag.contains('.')) {
            val parts = tag.split('.', limit = 2)
            val base = parts[0]
            val member = parts[1]
            if (member == "ACC") {
                snapshot.timers[base]?.let { return it.accMs.toInt() }
                snapshot.counters[base]?.let { return it.acc }
            } else if (member == "PRE") {
                snapshot.timers[base]?.let { return it.presetMs.toInt() }
                snapshot.counters[base]?.let { return it.preset }
            }
            snapshot.sequencers[base]?.let { sq ->
                return when (member) {
                    "POS" -> sq.pos
                    "LEN" -> sq.length
                    "OUT" -> sq.currentWord
                    else -> 0
                }
            }
            snapshot.fifos[base]?.let { q ->
                return when (member) {
                    "POS", "LEN", "COUNT" -> q.items.size
                    "VAL", "OUT" -> q.lastUnloaded
                    else -> 0
                }
            }
            snapshot.pidLoops[base]?.let { p ->
                return when (member) {
                    "PV" -> p.pv.toInt()
                    "SP" -> p.sp.toInt()
                    "CV" -> p.cv.toInt()
                    "ERR" -> p.error.toInt()
                    else -> 0
                }
            }
        }
        return snapshot.intTags[tag] ?: snapshot.analogTags[tag] ?: 0
    }
}

@Composable
fun WaveformScopeSection(
    channels: List<WaveformChannelSpec>,
    samples: List<ScanWaveformSample>,
    isFrozen: Boolean,
    onToggleFreeze: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
            .fillMaxWidth()
            .testTag("waveform_scope_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ShowChart,
                        contentDescription = null,
                        tint = LogixGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "TIMING SCOPE (${samples.size} SCANS)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LogixGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isFrozen) PanelAmberDim else IndustrialCyanDim,
                    border = BorderStroke(1.dp, if (isFrozen) PanelAmber.copy(alpha = 0.7f) else IndustrialCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onToggleFreeze)
                        .testTag("waveform_freeze_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isFrozen) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isFrozen) "Resume scope" else "Freeze scope",
                            tint = if (isFrozen) PanelAmber else IndustrialCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isFrozen) "FROZEN" else "CAPTURE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isFrozen) PanelAmber else IndustrialCyan
                        )
                    }
                }
            }

            if (channels.isEmpty() || samples.isEmpty()) {
                Text(
                    text = "Run or step scans to record bit transitions and register jumps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted
                )
            } else {
                channels.forEach { ch ->
                    WaveformChannelRow(
                        channel = ch,
                        samples = samples
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveformChannelRow(
    channel: WaveformChannelSpec,
    samples: List<ScanWaveformSample>
) {
    val accent = when (channel.kind) {
        WaveformChannelKind.OUTPUT_BIT -> LogixGreen
        WaveformChannelKind.INPUT_BIT -> IndustrialCyan
        WaveformChannelKind.NUMERIC_REG -> PanelAmber
    }
    val latestSample = samples.lastOrNull()
    val latestText = if (channel.kind == WaveformChannelKind.NUMERIC_REG) {
        "${latestSample?.numericValues?.get(channel.key) ?: 0}"
    } else {
        if (latestSample?.boolValues?.get(channel.key) == true) "1" else "0"
    }
    val isCurrentlyHigh = channel.kind == WaveformChannelKind.NUMERIC_REG ||
        (latestSample?.boolValues?.get(channel.key) == true)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.width(86.dp)) {
            Text(
                text = channel.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (isCurrentlyHigh) OffWhiteText else SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(RecessedRail)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val count = samples.size
                val maxSlots = WaveformChannelExtractor.MAX_HISTORY_SAMPLES.coerceAtLeast(count)
                val stepW = size.width / maxSlots.toFloat()
                val startOffsetX = size.width - (count * stepW)
                val topY = 3.dp.toPx()
                val bottomY = size.height - 3.dp.toPx()

                // Subtle vertical grid every 6 scans
                for (g in 6 until maxSlots step 6) {
                    val gx = g * stepW
                    drawLine(
                        color = BorderSlate.copy(alpha = 0.4f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = 1f
                    )
                }

                if (channel.kind == WaveformChannelKind.NUMERIC_REG) {
                    val values = samples.map { it.numericValues[channel.key] ?: 0 }
                    val minVal = (values.minOrNull() ?: 0).coerceAtMost(0)
                    val maxVal = (values.maxOrNull() ?: 100).coerceAtLeast(minVal + 10)
                    val span = (maxVal - minVal).coerceAtLeast(1).toFloat()

                    val path = Path()
                    values.forEachIndexed { idx, v ->
                        val norm = ((v - minVal).toFloat() / span).coerceIn(0f, 1f)
                        val y = bottomY - norm * (bottomY - topY)
                        val x0 = startOffsetX + idx * stepW
                        val x1 = x0 + stepW
                        if (idx == 0) {
                            path.moveTo(x0, y)
                        } else {
                            path.lineTo(x0, y)
                        }
                        path.lineTo(x1, y)
                    }
                    drawPath(
                        path = path,
                        color = accent,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
                    )
                } else {
                    val states = samples.map { it.boolValues[channel.key] == true }
                    val path = Path()
                    states.forEachIndexed { idx, high ->
                        val y = if (high) topY else bottomY
                        val x0 = startOffsetX + idx * stepW
                        val x1 = x0 + stepW
                        if (high) {
                            drawRect(
                                color = accent.copy(alpha = 0.16f),
                                topLeft = Offset(x0, topY),
                                size = androidx.compose.ui.geometry.Size(stepW, bottomY - topY)
                            )
                        }
                        if (idx == 0) {
                            path.moveTo(x0, y)
                        } else {
                            path.lineTo(x0, y)
                        }
                        path.lineTo(x1, y)
                    }
                    drawPath(
                        path = path,
                        color = accent,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(4.dp),
            color = when {
                channel.kind == WaveformChannelKind.NUMERIC_REG -> PanelAmberDim
                isCurrentlyHigh && channel.kind == WaveformChannelKind.OUTPUT_BIT -> LogixGreenDim
                isCurrentlyHigh -> IndustrialCyanDim
                else -> RecessedRail
            }
        ) {
            Text(
                text = latestText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isCurrentlyHigh) accent else SteelMuted,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
