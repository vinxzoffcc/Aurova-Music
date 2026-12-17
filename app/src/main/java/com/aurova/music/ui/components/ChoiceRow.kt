package com.aurova.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.aurova.music.ui.theme.AppTheme

/** A settings row with a value on the right; tap it to pick from a popup list with a check mark. */
@Composable
fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    val c = AppTheme.colors
    var open by remember { mutableStateOf(false) }
    var anchorH by remember { mutableIntStateOf(0) }
    Box(modifier.onSizeChanged { anchorH = it.height }) {
        Row(
            Modifier.fillMaxWidth().clickable { open = true }.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = AppTheme.type.body, color = c.label)
                if (hint != null) Text(hint, style = AppTheme.type.footnote, color = c.secondaryLabel)
            }
            Text(label(selected), style = AppTheme.type.body, color = c.secondaryLabel)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.UnfoldMore, null, tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
        }
        GlassMenu(
            expanded = open,
            onDismiss = { open = false },
            anchorHeight = anchorH,
            items = options.map { o -> GlassMenuItem(label(o), checked = o == selected) { onSelect(o) } },
        )
    }
}
