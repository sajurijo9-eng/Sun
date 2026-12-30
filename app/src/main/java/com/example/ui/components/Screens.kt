package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.EndingType
import com.example.data.StorySave
import com.example.data.onGoogleSignInClicked
import com.example.game.story.StoryContent
import com.example.ui.theme.CardGlassBorder
import com.example.ui.theme.CardGlassSurface
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.DuskMuted
import com.example.ui.theme.EmberCoral
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.OnSolsticeGold
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.SandstoneCream
import com.example.ui.theme.SolsticeGold
import com.example.ui.theme.SubtleOutline

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_solstice) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_solstice,
            contentDescription = stringResource(R.string.content_desc_hero_art),
            placeholder = previewHero,
            error = previewHero,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianNight.copy(alpha = 0.25f),
                        0.45f to ObsidianNight.copy(alpha = 0.55f),
                        1f to ObsidianNight.copy(alpha = 0.96f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SOLSTICE RIFT",
                style = MaterialTheme.typography.displayLarge,
                color = SolsticeGold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = SandstoneCream,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CardGlassSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CardGlassBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.auth_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DuskMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                    errorMessage = context.getString(R.string.error_sign_in_cancelled)
                                }
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolsticeGold,
                            contentColor = OnSolsticeGold
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = OnSolsticeGold,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.sign_in_with_google),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmberCoral,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TitleOverlay(
    userDisplayName: String,
    save: StorySave,
    isLoadingSave: Boolean,
    syncError: String?,
    onContinue: () -> Unit,
    onNewJourney: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenCodex: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to ObsidianNight.copy(alpha = 0.55f),
                    0.5f to ObsidianNight.copy(alpha = 0.18f),
                    1f to ObsidianNight.copy(alpha = 0.88f)
                )
            )
    ) {
        // Top cloud status chip + sign-out
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardGlassSurface,
                modifier = Modifier.border(1.dp, RiftCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = RiftCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = userDisplayName.ifBlank { stringResource(R.string.cloud_sync_label) },
                        style = MaterialTheme.typography.labelSmall,
                        color = SandstoneCream
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = CardGlassSurface,
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            ) {
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(R.string.sign_out),
                        tint = SandstoneCream,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom menu block floating cleanly over live orbiting 3D scene
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Text(
                text = "SOLSTICE RIFT",
                style = MaterialTheme.typography.displayLarge,
                color = SolsticeGold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "CHAPTER ${save.safeChapter} · ${StoryContent.chapterTitles[save.safeChapter]?.first?.uppercase().orEmpty()}",
                style = MaterialTheme.typography.labelMedium,
                color = RiftCyan
            )
            Spacer(Modifier.height(14.dp))

            // Compact campaign stats strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardGlassSurface)
                    .border(1.dp, CardGlassBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                StatChip(label = "SHARDS", value = "${save.safeShards}/10", color = SolsticeGold)
                StatChip(label = "RELICS", value = "${save.relicsFound.size}/8", color = RiftCyan)
                StatChip(label = "ENDINGS", value = "${save.endingsUnlocked.size}/3", color = SandstoneCream)
            }

            if (syncError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = syncError,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberCoral,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onContinue,
                enabled = !isLoadingSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolsticeGold,
                    contentColor = OnSolsticeGold
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("continue_story_button")
            ) {
                if (isLoadingSave) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = OnSolsticeGold,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (save.safePlayTime > 0 || save.safeChapter > 1 || save.safeShards > 0) {
                            stringResource(R.string.continue_story)
                        } else {
                            "Begin Story Mode"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChapters,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("chapters_button")
                ) {
                    Icon(Icons.Default.Timeline, contentDescription = null, tint = SandstoneCream, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.chapters_label), color = SandstoneCream)
                }
                OutlinedButton(
                    onClick = onOpenCodex,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("codex_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = RiftCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Codex", color = SandstoneCream)
                }
            }

            if (save.safePlayTime > 0 || save.safeChapter > 1 || save.safeShards > 0) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onNewJourney,
                    modifier = Modifier.testTag("new_journey_button")
                ) {
                    Text(
                        text = stringResource(R.string.new_journey),
                        style = MaterialTheme.typography.labelLarge,
                        color = DuskMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = DuskMuted)
    }
}

@Composable
fun ChapterSelectDialog(
    highestUnlocked: Int,
    currentChapter: Int,
    onSelectChapter: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DeepIndigoSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardGlassBorder, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chapters",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SolsticeGold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_chapters_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = SandstoneCream)
                    }
                }
                Spacer(Modifier.height(8.dp))

                val obsPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_observatory) else null
                AsyncImage(
                    model = R.drawable.img_observatory,
                    contentDescription = stringResource(R.string.content_desc_observatory_art),
                    placeholder = obsPreview,
                    error = obsPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7f)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..4).forEach { ch ->
                        val unlocked = ch <= highestUnlocked
                        val (title, desc) = StoryContent.chapterTitles[ch] ?: ("Chapter $ch" to "")
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (ch == currentChapter) SolsticeGold.copy(alpha = 0.14f) else ObsidianNight.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (ch == currentChapter) SolsticeGold else SubtleOutline,
                                    RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = unlocked) { onSelectChapter(ch) }
                                .testTag("chapter_card_$ch")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Default.PlayArrow else Icons.Default.Lock,
                                    contentDescription = if (unlocked) "Unlocked" else "Locked",
                                    tint = if (unlocked) SolsticeGold else DuskMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Chapter $ch · $title",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (unlocked) SandstoneCream else DuskMuted
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DuskMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CodexDialog(
    save: StorySave,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DeepIndigoSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardGlassBorder, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.codex_label),
                        style = MaterialTheme.typography.headlineMedium,
                        color = RiftCyan
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_codex_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = SandstoneCream)
                    }
                }

                // Alignment meter
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("HARMONY ${save.safeHarmony}", style = MaterialTheme.typography.labelSmall, color = RiftCyan)
                    Text("AMBITION ${save.safeAmbition}", style = MaterialTheme.typography.labelSmall, color = SolsticeGold)
                }
                Spacer(Modifier.height(6.dp))
                val totalAlign = (save.safeHarmony + save.safeAmbition).coerceAtLeast(1)
                LinearProgressIndicator(
                    progress = { save.safeHarmony.toFloat() / totalAlign.toFloat() },
                    color = RiftCyan,
                    trackColor = SolsticeGold.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    items(StoryContent.allRelics) { relic ->
                        val found = relic.id in save.relicsFound
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianNight.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (found) RiftCyan.copy(alpha = 0.45f) else SubtleOutline, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (found) Icons.Default.CheckCircle else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (found) RiftCyan else DuskMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (found) relic.title else "Undiscovered Relic · Ch.${relic.chapter}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (found) SandstoneCream else DuskMuted
                                    )
                                    Text(
                                        text = if (found) relic.description else "Explore Chapter ${relic.chapter} and speak with its keepers to uncover this artifact.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DuskMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PauseDialog(
    chapter: Int,
    onResume: () -> Unit,
    onRestartChapter: () -> Unit,
    onOpenChapters: () -> Unit,
    onTitle: () -> Unit
) {
    Dialog(onDismissRequest = onResume) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DeepIndigoSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardGlassBorder, RoundedCornerShape(24.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp)
            ) {
                Text(
                    text = "PAUSED",
                    style = MaterialTheme.typography.headlineLarge,
                    color = SolsticeGold
                )
                Text(
                    text = "Chapter $chapter · ${StoryContent.chapterTitles[chapter]?.first.orEmpty()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DuskMuted
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolsticeGold,
                        contentColor = OnSolsticeGold
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_resume_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.resume_label))
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRestartChapter,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = SandstoneCream)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.restart_chapter), color = SandstoneCream)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenChapters,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Timeline, contentDescription = null, tint = RiftCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.chapters_label), color = SandstoneCream)
                }
                HorizontalDivider(
                    color = SubtleOutline,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
                TextButton(
                    onClick = onTitle,
                    modifier = Modifier.testTag("pause_title_button")
                ) {
                    Text(stringResource(R.string.return_title), color = DuskMuted)
                }
            }
        }
    }
}

@Composable
fun EndingScreenOverlay(
    ending: EndingType,
    save: StorySave,
    onReplayChapters: () -> Unit,
    onTitle: () -> Unit
) {
    val safeEnding = if (ending == EndingType.NONE) EndingType.DAWN_RESTORED else ending
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardGlassSurface,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .border(1.5.dp, SolsticeGold.copy(alpha = 0.75f), RoundedCornerShape(28.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = SolsticeGold,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ENDING UNLOCKED",
                    style = MaterialTheme.typography.labelSmall,
                    color = RiftCyan
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = safeEnding.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = SolsticeGold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = safeEnding.subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = SandstoneCream,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = safeEnding.epilogue,
                    style = MaterialTheme.typography.bodyLarge,
                    color = DuskMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianNight.copy(alpha = 0.6f))
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    StatChip("SHARDS", "${save.safeShards}/10", SolsticeGold)
                    StatChip("RELICS", "${save.relicsFound.size}/8", RiftCyan)
                    StatChip("ENDINGS", "${save.endingsUnlocked.size}/3", SandstoneCream)
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onReplayChapters,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolsticeGold,
                        contentColor = OnSolsticeGold
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ending_chapters_button")
                ) {
                    Text("Explore Chapters & Other Endings")
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onTitle,
                    modifier = Modifier.testTag("ending_title_button")
                ) {
                    Text(stringResource(R.string.return_title), color = SandstoneCream)
                }
            }
        }
    }
}
