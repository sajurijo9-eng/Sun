package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueLine
import com.example.game.model.Speaker
import com.example.ui.theme.CardGlassBorder
import com.example.ui.theme.CardGlassSurface
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.DuskMuted
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.SandstoneCream
import com.example.ui.theme.SolsticeGold
import kotlinx.coroutines.delay

@Composable
fun DialogueOverlay(
    line: DialogueLine?,
    onAdvance: () -> Unit,
    onSelectChoice: (DialogueChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = line != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (line != null) {
            var visibleChars by remember(line.text) { mutableIntStateOf(0) }
            val fullText = line.text
            LaunchedEffect(fullText) {
                visibleChars = 0
                for (i in 1..fullText.length) {
                    visibleChars = i
                    delay(14L)
                }
            }
            val finishedTyping = visibleChars >= fullText.length

            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CardGlassSurface,
                    tonalElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .border(1.2.dp, CardGlassBorder, RoundedCornerShape(24.dp))
                        .clickable(enabled = line.choices.isEmpty()) {
                            if (!finishedTyping) {
                                visibleChars = fullText.length
                            } else {
                                onAdvance()
                            }
                        }
                        .testTag("dialogue_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SpeakerPortrait(speaker = line.speaker)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = line.speaker.displayName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = SolsticeGold
                                )
                                Text(
                                    text = line.speaker.role.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DuskMuted
                                )
                            }
                            if (line.choices.isEmpty() && finishedTyping) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Continue dialogue",
                                    tint = SolsticeGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = fullText.take(visibleChars),
                            style = MaterialTheme.typography.bodyLarge,
                            color = SandstoneCream
                        )

                        if (finishedTyping && line.choices.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                line.choices.forEachIndexed { idx, choice ->
                                    val isHarmony = choice.harmonyDelta > choice.ambitionDelta
                                    val accent = when {
                                        choice.unlocksEnding == "QUIET_BALANCE" -> RiftCyan
                                        isHarmony -> RiftCyan
                                        else -> SolsticeGold
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = DeepIndigoSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectChoice(choice) }
                                            .testTag("dialogue_choice_$idx")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                        ) {
                                            Text(
                                                text = choice.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = SandstoneCream,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = choice.alignmentTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (line.choices.isEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (finishedTyping) "TAP TO CONTINUE" else "TAP TO SKIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = DuskMuted.copy(alpha = 0.8f),
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeakerPortrait(speaker: Speaker) {
    val drawableRes = when (speaker) {
        Speaker.LYRA -> R.drawable.img_portrait_lyra
        Speaker.OREN -> R.drawable.img_portrait_oren
        else -> null
    }
    if (drawableRes != null) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
        AsyncImage(
            model = drawableRes,
            contentDescription = speaker.displayName,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(1.5.dp, SolsticeGold.copy(alpha = 0.7f), CircleShape)
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(RiftCyan.copy(alpha = 0.16f))
                .border(1.5.dp, RiftCyan.copy(alpha = 0.65f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = speaker.displayName,
                tint = RiftCyan,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
