package com.polarhrwidget.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState

private val monitorColors = darkColorScheme(
    surface = Color.Black,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFBDBFC6),
    primary = Color(0xFFFF7078),
    onPrimary = Color.Black,
    secondaryContainer = Color(0xFF292A2E),
    onSecondaryContainer = Color.White,
    outline = Color(0xFF616267)
)

@Composable
internal fun MonitorSurface(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = monitorColors) {
        Surface(Modifier.fillMaxSize(), content = content)
    }
}

@Composable
internal fun HeartLabel(@StringRes label: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_heart_rate),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(stringResource(label), fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun StatusText(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        lineHeight = 24.sp
    )
}

@StringRes
internal fun HrState.statusMessage(): Int = when (this) {
    HrState.Stopped -> R.string.monitoring_stopped
    HrState.NoSignal -> R.string.no_signal
    HrState.Connecting -> R.string.connecting
    HrState.Disconnected -> R.string.disconnected
    is HrState.Connected -> R.string.monitoring_active
}

@Composable
internal fun BpmNumber(reading: String, expanded: Boolean, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val style = TextStyle(
            color = Color.White,
            fontSize = 96.sp,
            fontWeight = if (expanded) FontWeight.SemiBold else FontWeight.Light,
            fontFeatureSettings = "tnum"
        )
        // Size by digit count so changes in the reading don't make the text jump.
        val sample = rememberTextMeasurer().measure("8".repeat(reading.length), style)
        val fit = minOf(
            constraints.maxWidth.toFloat() / sample.size.width,
            constraints.maxHeight.toFloat() / sample.size.height
        )
        val scale = if (expanded) fit else minOf(1f, fit)
        val size = with(LocalDensity.current) { (style.fontSize.toPx() * scale * 0.98f).toSp() }
        BasicText(
            reading,
            modifier = Modifier.fillMaxWidth(),
            style = style.copy(fontSize = size, textAlign = TextAlign.Center),
            maxLines = 1
        )
    }
}
