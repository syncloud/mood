package org.syncloud.mood.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.settings.MainView
import org.syncloud.mood.ui.cube.CubePalette

@Composable
fun ViewChoice(view: MainView, name: String, text: String, tag: String, selected: Boolean, onChoose: (MainView) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clip(shape)
            .background(CubePalette.surface)
            .background(if (selected) CubePalette.accent.copy(alpha = 0.08f) else Color.Transparent)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) CubePalette.accent else CubePalette.onSurface.copy(alpha = 0.14f), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = { onChoose(view) })
            .padding(14.dp),
    ) {
        ViewPicture(view, Modifier.size(64.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = CubePalette.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                RadioButton(
                    selected = selected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = CubePalette.accent, unselectedColor = CubePalette.muted),
                )
            }
            Text(text, color = CubePalette.onSurface.copy(alpha = 0.86f), fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}
