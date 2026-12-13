package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.GameSettings
import com.example.model.HudButtonLayout
import com.example.model.HudControlId
import com.example.model.HudPreset
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.MoltenAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun HudCustomizerOverlay(
    settings: GameSettings,
    onUpdateButton: (HudControlId, HudButtonLayout) -> Unit,
    onApplyPreset: (HudPreset) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    var selectedControl by remember { mutableStateOf(HudControlId.FIRE) }
    val selectedLayout = settings.hudLayouts[selectedControl] ?: HudButtonLayout(0.5f, 0.5f, 1f)
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Draggable button stage
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val stageW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val stageH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            HudControlId.entries.forEach { controlId ->
                val layout = settings.hudLayouts[controlId] ?: HudButtonLayout(0.5f, 0.5f, 1f)
                val baseDp = when (controlId) {
                    HudControlId.JOYSTICK -> 114f
                    HudControlId.FIRE -> 76f
                    HudControlId.AIM, HudControlId.JUMP, HudControlId.CROUCH -> 52f
                    else -> 48f
                }
                val sizeDp = (baseDp * layout.scale).dp
                val sizePx = with(density) { sizeDp.toPx() }
                val centerX = (layout.xFraction * stageW).roundToInt()
                val centerY = (layout.yFraction * stageH).roundToInt()
                val isSelected = controlId == selectedControl

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (centerX - sizePx * 0.5f).roundToInt(),
                                y = (centerY - sizePx * 0.5f).roundToInt()
                            )
                        }
                        .size(sizeDp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MoltenAmber.copy(alpha = 0.42f)
                            else SlateSurface.copy(alpha = 0.82f)
                        )
                        .border(
                            width = if (isSelected) 2.5.dp else 1.5.dp,
                            color = if (isSelected) SolarGold else CyberCyan.copy(alpha = 0.7f),
                            shape = CircleShape
                        )
                        .testTag("hud_editor_${controlId.name.lowercase()}")
                        .clickable { selectedControl = controlId }
                        .pointerInput(controlId, stageW, stageH) {
                            detectDragGestures(
                                onDragStart = { selectedControl = controlId },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val cur = settings.hudLayouts[controlId] ?: layout
                                    val nextX = (cur.xFraction + dragAmount.x / stageW).coerceIn(0.06f, 0.94f)
                                    val nextY = (cur.yFraction + dragAmount.y / stageH).coerceIn(0.18f, 0.92f)
                                    onUpdateButton(controlId, cur.copy(xFraction = nextX, yFraction = nextY))
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = controlId.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) SolarGold else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Top control bar: Presets, Size Scale for selected control, Reset & Save
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            color = SlateSurface.copy(alpha = 0.95f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MoltenAmber)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DRAG BUTTONS TO MOVE • ${selectedControl.label.uppercase()} (${"%.0f".format(selectedLayout.scale * 100)}%)",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarGold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    HudPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.hudPreset == preset,
                            onClick = { onApplyPreset(preset) },
                            label = { Text(preset.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberCyan,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SIZE", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Slider(
                        value = selectedLayout.scale,
                        onValueChange = { nextScale ->
                            onUpdateButton(selectedControl, selectedLayout.copy(scale = nextScale))
                        },
                        valueRange = 0.72f..1.40f,
                        modifier = Modifier.width(210.dp).height(28.dp),
                        colors = SliderDefaults.colors(thumbColor = MoltenAmber, activeTrackColor = MoltenAmber)
                    )
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier.height(38.dp).testTag("hud_reset_button"),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Text("RESET", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onClose,
                        modifier = Modifier.height(38.dp).testTag("hud_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianBg)
                    ) {
                        Text("SAVE & CLOSE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
