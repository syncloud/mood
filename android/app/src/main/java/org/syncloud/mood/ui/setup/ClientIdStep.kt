package org.syncloud.mood.ui.setup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.syncloud.mood.setup.ClientIdCheck
import org.syncloud.mood.ui.cube.CubePalette

@Composable
fun ClientIdStep(clientId: String, onChange: (String) -> Unit, onPaste: () -> Unit) {
    val problem = ClientIdCheck.problem(clientId)
    StepTitle("Paste the Client ID")
    OutlinedTextField(
        value = clientId,
        onValueChange = { onChange(ClientIdCheck.clean(it)) },
        label = { Text("Client ID") },
        singleLine = true,
        isError = problem != null,
        supportingText = { Text(problem ?: "From your app's page. Not the Client secret.") },
        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = CubePalette.onSurface,
            unfocusedTextColor = CubePalette.onSurface,
            focusedBorderColor = CubePalette.accent,
            unfocusedBorderColor = CubePalette.onSurface.copy(alpha = 0.3f),
            focusedLabelColor = CubePalette.accent,
            unfocusedLabelColor = CubePalette.muted,
            cursorColor = CubePalette.accent,
            focusedSupportingTextColor = CubePalette.muted,
            unfocusedSupportingTextColor = CubePalette.muted,
        ),
        modifier = Modifier.fillMaxWidth().testTag("setup-client-id"),
    )
    SecondaryButton("Paste", onPaste)
}
