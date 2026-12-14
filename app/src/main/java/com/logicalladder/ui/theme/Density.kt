package com.logicalladder.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared workbench density tokens.
 *
 * Keeps Sandbox / Bench / Fault Lab height caps and panel chrome aligned
 * without a full design-system rewrite. Later surface PRs should reuse these
 * instead of inventing new magic numbers.
 */
object WorkbenchDensity {
    val ShortHeightBreakpoint: Dp = 760.dp
    val WideBreakpoint: Dp = 760.dp

    val PanelPadding: Dp = 10.dp
    val PanelPaddingCompact: Dp = 8.dp
    val PanelHeaderGap: Dp = 4.dp
    val PanelContentGap: Dp = 6.dp
    val PanelCorner: Dp = 12.dp
    val PanelCornerCompact: Dp = 10.dp

    val CompactMachineCap: Dp = 64.dp
    val ComfortableMachineCap: Dp = 132.dp
    val CompactBuilderCap: Dp = 84.dp
    val ComfortableBuilderCap: Dp = 188.dp
    val CompactLadderMin: Dp = 88.dp
    val ComfortableLadderMin: Dp = 160.dp
    val CompactTicketCap: Dp = 72.dp
    val ComfortableTicketCap: Dp = 148.dp
    val CompactRepairCap: Dp = 84.dp
    val ComfortableRepairCap: Dp = 180.dp

    val PanelContentPadding = PaddingValues(PanelPadding)
    val PanelContentPaddingCompact = PaddingValues(PanelPaddingCompact)

    fun isShort(maxHeight: Dp): Boolean = maxHeight < ShortHeightBreakpoint

    fun isWide(maxWidth: Dp): Boolean = maxWidth >= WideBreakpoint

    fun machineCap(short: Boolean): Dp =
        if (short) CompactMachineCap else ComfortableMachineCap

    fun builderCap(short: Boolean): Dp =
        if (short) CompactBuilderCap else ComfortableBuilderCap

    fun ladderMin(short: Boolean): Dp =
        if (short) CompactLadderMin else ComfortableLadderMin

    fun ticketCap(short: Boolean): Dp =
        if (short) CompactTicketCap else ComfortableTicketCap

    fun repairCap(short: Boolean): Dp =
        if (short) CompactRepairCap else ComfortableRepairCap
}
