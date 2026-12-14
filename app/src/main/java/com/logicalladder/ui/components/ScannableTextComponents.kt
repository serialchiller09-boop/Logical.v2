package com.logicalladder.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logicalladder.ui.theme.BorderSlate
import com.logicalladder.ui.theme.IndustrialCyan
import com.logicalladder.ui.theme.IndustrialCyanDim
import com.logicalladder.ui.theme.LogixGreen
import com.logicalladder.ui.theme.ObsidianBg
import com.logicalladder.ui.theme.OffWhiteText
import com.logicalladder.ui.theme.RecessedRail
import com.logicalladder.ui.theme.SteelMuted

/**
 * Extracts a crisp, scannable first sentence or clause from a prose paragraph.
 */
fun summarizeForScan(text: String, maxLength: Int = 96): String {
    val clean = text.trim().replace(Regex("\\s+"), " ")
    if (clean.length <= maxLength) return clean
    val sentenceEnd = Regex("[.!?](?=\\s|$)").find(clean)?.range?.first
    if (sentenceEnd != null && sentenceEnd in 24..maxLength) {
        return clean.substring(0, sentenceEnd + 1)
    }
    val cut = clean.take(maxLength)
    val lastSpace = cut.lastIndexOf(' ')
    val base = if (lastSpace > 24) cut.substring(0, lastSpace) else cut
    return "$base..."
}

/**
 * Breaks a dense technical paragraph into concise scannable bullet takeaways.
 */
fun extractBulletPoints(text: String, maxBullets: Int = 3): List<String> {
    val clean = text.trim().replace(Regex("\\s+"), " ")
    if (clean.isEmpty()) return emptyList()

    // Handle numbered steps like "(1) ... (2) ... (3) ..."
    val numberedMatches = Regex("\\(\\d+\\)\\s*([^()]+)").findAll(clean).toList()
    if (numberedMatches.size >= 2) {
        return numberedMatches
            .map { it.groupValues[1].trim().trimEnd(',', ';', '.') }
            .filter { it.isNotBlank() }
            .take(maxBullets)
    }

    val sentences = clean
        .split(Regex("(?<=[.!?])\\s+"))
        .map { it.trim() }
        .filter { it.isNotBlank() }

    if (sentences.isEmpty()) return listOf(clean)
    return sentences.take(maxBullets).map { sentence ->
        if (sentence.length > 108) summarizeForScan(sentence, 108) else sentence
    }
}

/**
 * Provides a crisp ASCII/symbol cue for lesson concept badges when no full preview ladder is attached.
 */
fun visualSchematicForBadge(badge: String): String? {
    val upper = badge.uppercase()
    return when {
        "SCAN" in upper -> "1. Read inputs  →  2. Solve rungs  →  3. Write outputs"
        "XIC" in upper -> "──] [ Tag ──   Pass power when Tag = 1 (TRUE)"
        "XIO" in upper -> "──]/[ Tag ──   Pass power when Tag = 0 (FALSE)"
        "OTE" in upper -> "──( ) Tag ──    1 when rung TRUE, 0 when FALSE"
        "OTL" in upper || "OTU" in upper -> "──(L) Set ──    |    ──(U) Unlatch ──"
        "TON" in upper -> "──[TON]──  EN (Active)  •  TT (Timing)  •  DN (Done)"
        "TOF" in upper -> "──[TOF]──  Starts delay when rung goes FALSE"
        "RTO" in upper -> "──[RTO]──  Holds ACC on power loss  •  (RES) clears"
        "CTU" in upper || "CTD" in upper -> "──[CTU/CTD]──  Counts 0→1 false-to-true transitions"
        "OSR" in upper -> "──[OSR]──  1-scan pulse on 0 → 1 rising edge"
        "OSF" in upper -> "──[OSF]──  1-scan pulse on 1 → 0 falling edge"
        "ONS" in upper -> "──[ONS]──  Inline 1-scan pulse inside rung"
        "EQU" in upper || "GRT" in upper || "LES" in upper || "LIM" in upper ->
            "──[CMP A ? B]──  Evaluates numeric condition inline"
        "MOV" in upper || "ADD" in upper || "MATH" in upper ->
            "──[SRC -> DST]──  Writes result while rung is TRUE"
        "PID" in upper -> "SP − PV = Error  ->  [PID]  ->  Valve CV (0–100%)"
        "JSR" in upper || "SBR" in upper -> "Main ──[JSR Sub]──> Subroutine ──> Return"
        "JMP" in upper || "LBL" in upper -> "──[JMP L0]──  Skips rungs until  ──[LBL L0]──"
        "BSL" in upper -> "[Bit 0..N] << Shift Left 1 bit per pulse"
        "SQO" in upper -> "Step 0 -> Step 1 -> Step 2 ... (Mask & Output)"
        "FFL" in upper || "FFU" in upper -> "Queue In [FFL] -> [Buffer] -> [FFU] Oldest Out"
        else -> null
    }
}

@Composable
fun ScannableBulletList(
    bullets: List<String>,
    accent: Color = IndustrialCyan,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        bullets.forEach { bullet ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.22f),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(7.dp)
                ) {}
                Text(
                    text = bullet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffWhiteText.copy(alpha = 0.94f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Default collapsed copy pattern for optional reading.
 *
 * Use this for notes, tips, and long explanations so the primary viewport
 * stays visual-first. Warning/miss accents may pass PanelAmber / FaultRed;
 * informational copy keeps cyan.
 */
@Composable
fun ExpandableDetailsBlock(
    fullText: String,
    modifier: Modifier = Modifier,
    collapsedLabel: String = "Details",
    expandedLabel: String = "Hide Details",
    accent: Color = IndustrialCyan
) {
    ExpandableDetailsBlock(
        expandKey = fullText,
        collapsedLabel = collapsedLabel,
        expandedLabel = expandedLabel,
        accent = accent,
        modifier = modifier
    ) {
        Text(
            text = fullText,
            style = MaterialTheme.typography.bodySmall,
            color = SteelMuted
        )
    }
}

@Composable
fun ExpandableDetailsBlock(
    modifier: Modifier = Modifier,
    expandKey: Any? = Unit,
    collapsedLabel: String = "Details",
    expandedLabel: String = "Hide Details",
    accent: Color = IndustrialCyan,
    content: @Composable () -> Unit
) {
    var expanded by remember(expandKey) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = RecessedRail,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) expandedLabel else collapsedLabel,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (expanded) expandedLabel else collapsedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accent
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
fun VisualCueStrip(
    cueText: String,
    accent: Color = LogixGreen,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = cueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                ),
                color = accent
            )
        }
    }
}

@Composable
fun CompactStatPill(
    label: String,
    accent: Color = IndustrialCyan,
    containerColor: Color = IndustrialCyanDim,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
