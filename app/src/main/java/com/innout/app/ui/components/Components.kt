package com.innout.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.innout.app.data.FinanceCategory
import com.innout.app.data.PaymentMethod
import com.innout.app.ui.theme.InNOutTheme
import com.innout.app.ui.theme.parseHexColor
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

object IslandGeometry {
    val CardOuter = 24.dp
    val CardPadding = 14.dp
    val CardInner = 10.dp // CardOuter - CardPadding

    val HeroOuter = 28.dp
    val HeroPadding = 16.dp
    val HeroInner = 12.dp // HeroOuter - HeroPadding

    val IconStandard = 20.dp
    val IconCompact = 16.dp
}

/** Soft, spread-out tinted shadow (light mode) + concentric Island card geometry. */
fun Modifier.softIslandShadow(
    cornerRadius: Dp,
    shadowColor: Color,
    isDark: Boolean,
    elevation: Dp = 10.dp,
): Modifier = if (isDark) {
    this
} else {
    this.shadow(
        elevation = elevation,
        shape = RoundedCornerShape(cornerRadius),
        ambientColor = shadowColor.copy(alpha = 0.08f),
        spotColor = shadowColor.copy(alpha = 0.07f),
    )
}

/** The rounded Obsidian / Mist Island card every section sits in. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = InNOutTheme.colors
    Card(
        modifier = modifier
            .fillMaxWidth()
            .softIslandShadow(IslandGeometry.CardOuter, colors.softShadow, colors.isDark, elevation = 10.dp),
        shape = RoundedCornerShape(IslandGeometry.CardOuter),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(IslandGeometry.CardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
fun CategoryBadge(category: FinanceCategory, size: Dp = 30.dp, modifier: Modifier = Modifier) {
    val base = parseHexColor(category.colorHex)
    val isDark = InNOutTheme.colors.isDark
    Box(
        modifier = modifier
            .size(size)
            .background(
                color = base.copy(alpha = if (isDark) 0.22f else 0.14f),
                shape = RoundedCornerShape(size * 0.32f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(category.iconKey, modifier = Modifier.size(size * 0.56f), tint = base)
    }
}

@Composable
fun PaymentMethodBadge(
    paymentMethod: PaymentMethod,
    cardLast4: String? = null,
    nickname: String? = null,
    modifier: Modifier = Modifier,
) {
    if (paymentMethod == PaymentMethod.UNSPECIFIED) return
    val colors = InNOutTheme.colors
    val dotColor = if (paymentMethod == PaymentMethod.DEBIT_CARD) colors.debitCoral else colors.creditBlue
    val bgColor = dotColor.copy(alpha = if (colors.isDark) 0.15f else 0.10f)
    val label = buildString {
        if (!nickname.isNullOrBlank()) {
            append(nickname)
        } else {
            append(paymentMethod.shortLabel)
        }
        if (!cardLast4.isNullOrBlank()) append(" $cardLast4")
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.8.dp, dotColor.copy(alpha = 0.40f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(dotColor, CircleShape),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = dotColor,
            )
        }
    }
}

@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
    )
}

/** "<  March 2026  >" — steps one month at a time. */
@Composable
fun MonthSwitcher(
    month: YearMonth,
    onChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    earliest: YearMonth? = null,
    latest: YearMonth? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = { onChange(month.minusMonths(1)) },
            enabled = earliest == null || month.isAfter(earliest),
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(
            text = "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}",
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(
            onClick = { onChange(month.plusMonths(1)) },
            enabled = latest == null || month.isBefore(latest),
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}
