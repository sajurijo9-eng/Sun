package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.engine.GameEngineBridge
import com.example.game.model.GameHudSnapshot
import com.example.game.model.PromptKind
import com.example.ui.theme.CardGlassSurface
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.SandstoneCream
import com.example.ui.theme.SolsticeGold
import kotlin.math.sqrt

@Composable
fun GameTouchControls(
    bridge: GameEngineBridge,
    hud: GameHudSnapshot,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var stickKnob by remember { mutableStateOf(Offset.Zero) }
    val maxStickPx = 110f

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Right half swipe-to-orbit camera drag area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        bridge.addLookDelta(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // Contextual Interact / Talk / Portal chip above bottom center
        AnimatedVisibility(
            visible = hud.promptKind != PromptKind.NONE,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 118.dp)
        ) {
            val isPortal = hud.promptKind == PromptKind.PORTAL
            val accent = if (isPortal) SolsticeGold else RiftCyan
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CardGlassSurface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .border(1.5.dp, accent, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = accent)
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        bridge.requestInteract()
                    }
                    .testTag("interact_prompt_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = when (hud.promptKind) {
                            PromptKind.TALK -> Icons.AutoMirrored.Filled.Chat
                            PromptKind.PORTAL -> Icons.Default.AutoAwesome
                            else -> Icons.Default.BlurOn
                        },
                        contentDescription = hud.promptLabel,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = hud.promptLabel.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = SandstoneCream
                    )
                }
            }
        }

        // Bottom control row: left virtual thumbstick + right action buttons
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Virtual movement thumbstick
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(132.dp)
                    .semantics { contentDescription = "Movement joystick" }
                    .testTag("movement_joystick")
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                stickKnob = Offset.Zero
                                bridge.moveX = 0f
                                bridge.moveY = 0f
                            },
                            onDragCancel = {
                                stickKnob = Offset.Zero
                                bridge.moveX = 0f
                                bridge.moveY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val next = stickKnob + dragAmount
                                val len = sqrt(next.x * next.x + next.y * next.y)
                                val clamped = if (len > maxStickPx) {
                                    Offset(next.x / len * maxStickPx, next.y / len * maxStickPx)
                                } else next
                                stickKnob = clamped
                                bridge.moveX = clamped.x / maxStickPx
                                bridge.moveY = clamped.y / maxStickPx
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.44f
                    drawCircle(
                        color = ObsidianNight.copy(alpha = 0.45f),
                        radius = outerR,
                        center = c
                    )
                    drawCircle(
                        color = SandstoneCream.copy(alpha = 0.28f),
                        radius = outerR,
                        center = c,
                        style = Stroke(width = 3f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SolsticeGold.copy(alpha = 0.92f),
                                SolsticeGold.copy(alpha = 0.55f)
                            ),
                            center = c + stickKnob * 0.45f,
                            radius = outerR * 0.45f
                        ),
                        radius = outerR * 0.40f,
                        center = c + stickKnob * 0.45f
                    )
                }
            }

            // Right-side tactile action buttons (Jump & Relic Pulse)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Jump button
                Surface(
                    shape = CircleShape,
                    color = CardGlassSurface,
                    modifier = Modifier
                        .size(58.dp)
                        .border(1.5.dp, SandstoneCream.copy(alpha = 0.45f), CircleShape)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = SolsticeGold)
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            bridge.requestJump()
                        }
                        .testTag("jump_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Jump",
                            tint = SandstoneCream,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Relic Pulse button with cooldown arc
                val ready = hud.pulseCooldownFraction <= 0.01f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(
                            if (ready) RiftCyan.copy(alpha = 0.24f) else ObsidianNight.copy(alpha = 0.58f)
                        )
                        .border(
                            width = 2.dp,
                            color = if (ready) RiftCyan else RiftCyan.copy(alpha = 0.3f),
                            shape = CircleShape
                        )
                        .clickable(
                            enabled = ready,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = RiftCyan)
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            bridge.requestPulse()
                        }
                        .testTag("pulse_button")
                ) {
                    if (!ready) {
                        CircularProgressIndicator(
                            progress = { 1f - hud.pulseCooldownFraction },
                            modifier = Modifier.size(66.dp),
                            color = RiftCyan,
                            strokeWidth = 3.dp
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.BlurOn,
                            contentDescription = "Relic Pulse",
                            tint = if (ready) RiftCyan else SandstoneCream.copy(alpha = 0.5f),
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "PULSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ready) SandstoneCream else SandstoneCream.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}
