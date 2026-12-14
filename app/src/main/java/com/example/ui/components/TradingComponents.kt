package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.DataFeedStatus
import com.example.domain.model.SignalAction
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BearishContainer
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BullishContainer
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LuxuryTradingCard(
    modifier: Modifier = Modifier,
    accentBorder: Color = BorderNavy,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardMod = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(
            brush = Brush.linearGradient(
                colors = listOf(MidnightCard, DeepNavy)
            )
        )
        .border(1.dp, accentBorder, RoundedCornerShape(18.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(16.dp)

    Column(modifier = cardMod, content = content)
}

@Composable
fun StatusBadge(
    text: String,
    textColor: Color,
    containerColor: Color,
    dotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.75.dp, textColor.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun FeedStatusBadge(status: DataFeedStatus, language: AppLanguage) {
    val (label, fg, bg) = when (status) {
        DataFeedStatus.LIVE -> Triple(
            if (language == AppLanguage.URDU) "لائیو" else "LIVE",
            BullishEmerald,
            BullishContainer
        )
        DataFeedStatus.DELAYED -> Triple(
            if (language == AppLanguage.URDU) "تاخیر" else "DELAYED",
            AmberWarning,
            AmberContainer
        )
        DataFeedStatus.UNAVAILABLE -> Triple(
            if (language == AppLanguage.URDU) "بند" else "UNAVAILABLE",
            BearishCrimson,
            BearishContainer
        )
    }
    StatusBadge(text = label, textColor = fg, containerColor = bg, dotColor = fg)
}

@Composable
fun SignalActionBadge(action: SignalAction) {
    val (fg, bg) = when (action) {
        SignalAction.BUY -> BullishEmerald to BullishContainer
        SignalAction.SELL -> BearishCrimson to BearishContainer
        SignalAction.WAIT -> SovereignGold to GoldContainer
    }
    StatusBadge(text = action.name, textColor = fg, containerColor = bg, dotColor = fg)
}

@Composable
fun SparklineChart(
    prices: List<Double>,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isPositive) BullishEmerald else BearishCrimson
    Canvas(modifier = modifier) {
        if (prices.size < 2) return@Canvas
        val minVal = prices.minOrNull() ?: return@Canvas
        val maxVal = prices.maxOrNull() ?: return@Canvas
        val range = (maxVal - minVal).coerceAtLeast(1e-9)
        val stepX = size.width / (prices.size - 1)

        val path = Path()
        prices.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = size.height - (((value - minVal) / range).toFloat() * (size.height - 6f) + 3f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )
        val lastX = (prices.size - 1) * stepX
        val lastY = size.height - (((prices.last() - minVal) / range).toFloat() * (size.height - 6f) + 3f)
        drawCircle(color = lineColor, radius = 4f, center = Offset(lastX, lastY))
    }
}

@Composable
fun LanguageTogglePill(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ElevatedNavy,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, SovereignGold.copy(alpha = 0.45f)),
        modifier = modifier.testTag("language_toggle_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(3.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = lang == current
                val label = if (lang == AppLanguage.ENGLISH) "EN" else "اردو"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) SovereignGold else Color.Transparent)
                        .clickable { onSelect(lang) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("lang_btn_${lang.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) ObsidianBlack else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun FirebaseAiNoticeBanner(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = ElevatedNavy,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "AI Notice",
                tint = ElectricBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun RiskDisclaimerBanner(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = AmberContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Risk Warning",
                tint = AmberWarning,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = BrightGold
            )
        }
    }
}

@Composable
fun PrimaryGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = SovereignGold,
            contentColor = ObsidianBlack,
            disabledContainerColor = SovereignGold.copy(alpha = 0.35f),
            disabledContentColor = ObsidianBlack.copy(alpha = 0.6f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(50.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}
