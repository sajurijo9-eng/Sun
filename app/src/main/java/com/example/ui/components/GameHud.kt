package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.GameHudSnapshot
import com.example.ui.theme.CardGlassBorder
import com.example.ui.theme.CardGlassSurface
import com.example.ui.theme.EmberCoral
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.SandstoneCream
import com.example.ui.theme.SolsticeGold

@Composable
fun GameHudOverlay(
    hud: GameHudSnapshot,
    totalShards: Int,
    audioMuted: Boolean,
    toastMessage: String?,
    onToggleMute: () -> Unit,
    onOpenCodex: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Damage vignette flash
        if (hud.hitFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EmberCoral.copy(alpha = (hud.hitFlash * 0.28f).coerceIn(0f, 0.35f)))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Chapter & shard status pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardGlassSurface,
                    modifier = Modifier.border(1.dp, CardGlassBorder, RoundedCornerShape(20.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "CH ${hud.chapter}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SolsticeGold
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Sun shards",
                            tint = SolsticeGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$totalShards",
                            style = MaterialTheme.typography.labelMedium,
                            color = SandstoneCream
                        )
                    }
                }

                // Right action icons (each >= 48.dp touch target)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CardGlassSurface,
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.testTag("hud_mute_button")
                        ) {
                            Icon(
                                imageVector = if (audioMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.content_desc_audio),
                                tint = SandstoneCream,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = CardGlassSurface,
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onOpenCodex,
                            modifier = Modifier.testTag("hud_codex_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = stringResource(R.string.content_desc_codex),
                                tint = RiftCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = CardGlassSurface,
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier.testTag("hud_pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = stringResource(R.string.content_desc_pause),
                                tint = SandstoneCream,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Objective compass bar
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardGlassSurface,
                modifier = Modifier.border(1.dp, RiftCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = "Objective direction",
                        tint = if (hud.portalActive) SolsticeGold else RiftCyan,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(hud.compassBearingDeg)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = hud.objectiveTitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = SandstoneCream
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${hud.objectiveCurrent}/${hud.objectiveTarget}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SolsticeGold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${hud.compassDistance.toInt()}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = RiftCyan
                    )
                }
            }

            // Hazard health pips (shown on Chapter 2 & 4)
            if (hud.chapter == 2 || hud.chapter == 4) {
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardGlassSurface)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    repeat(hud.maxHealth) { idx ->
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Health",
                            tint = if (idx < hud.health) EmberCoral else Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Transient toast banner
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                toastMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardGlassSurface,
                        modifier = Modifier.border(1.dp, SolsticeGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge,
                            color = SolsticeGold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
