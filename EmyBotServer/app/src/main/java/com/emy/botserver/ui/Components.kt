package com.emy.botserver.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emy.botserver.R
import com.emy.botserver.ui.theme.EmyColors

@Composable
fun Ic(@DrawableRes id: Int, desc: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current, size: Dp = 22.dp) =
    Icon(painterResource(id), desc, modifier.size(size), tint)

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(onClick = onBack) { Ic(R.drawable.ic_arrow_left, "Kembali") }
        else Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Surface(
        modifier, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) { Column(Modifier.padding(14.dp), content = content) }

@Composable
fun MetricTile(label: String, value: String, modifier: Modifier = Modifier, progress: Float? = null, accent: Color = EmyColors.Cyan) =
    Panel(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium)
        if (progress != null) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) }, color = accent,
                trackColor = MaterialTheme.colorScheme.outline, modifier = Modifier.fillMaxWidth().height(4.dp),
            )
        }
    }

@Composable
fun StatusDot(color: Color) = Box(Modifier.size(8.dp).background(color, CircleShape))

@Composable
fun PendingFeature(title: String, stage: String, onBack: (() -> Unit)? = null, detail: String) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack)
        Column(Modifier.padding(16.dp)) {
            Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic(R.drawable.ic_info, null, tint = EmyColors.Yellow)
                    Spacer(Modifier.width(10.dp))
                    Text("Belum diimplementasikan ($stage)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
