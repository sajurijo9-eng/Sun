package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EndingType(
    val id: String,
    val title: String,
    val subtitle: String,
    val epilogue: String
) {
    NONE("", "", "", ""),
    DAWN_RESTORED(
        id = "DAWN_RESTORED",
        title = "Dawn Restored",
        subtitle = "The Rift mends beneath a steady golden sky.",
        epilogue = "Together with Lyra and Keeper Oren, you weave every sun shard back into the Solstice Core. The floating spires settle gently over sunlit canyons, and the ancient gate opens not as a wound, but as a bridge to tomorrow."
    ),
    CROWN_OF_EMBERS(
        id = "CROWN_OF_EMBERS",
        title = "Crown of Embers",
        subtitle = "You harness the Rift's wild fire to forge a new horizon.",
        epilogue = "Refusing to seal the rift away, you bind its fierce radiance to your lantern. Above the clouds, twin suns burn amber and cyan. Lyra charts the strange new winds while legends whisper of the Traveler who crowned the storm."
    ),
    QUIET_BALANCE(
        id = "QUIET_BALANCE",
        title = "The Quiet Balance",
        subtitle = "Light and shadow breathe in timeless harmony.",
        epilogue = "Having listened to both ambition and mercy, you suspend the Core between dusk and dawn. Oren smiles as the astrolabe slows to a gentle pulse—neither shattered nor caged, the Solstice Rift endures in serene equilibrium."
    );

    companion object {
        fun fromId(raw: String?): EndingType =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class StorySave(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currentChapter: Long = 1L,
    val highestChapterUnlocked: Long = 1L,
    val shardsCollected: Long = 0L,
    val harmonyScore: Long = 50L,
    val ambitionScore: Long = 50L,
    val relicsFound: List<String> = emptyList(),
    val choicesMade: List<String> = emptyList(),
    val endingsUnlocked: List<String> = emptyList(),
    val playTimeSeconds: Long = 0L,
    val audioMuted: Boolean = false,
    val chapterComplete: Boolean = false,
    val lastEnding: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeChapter: Int get() = currentChapter.toInt().coerceIn(1, 4)
    val safeHighestChapter: Int get() = highestChapterUnlocked.toInt().coerceIn(1, 4)
    val safeShards: Int get() = shardsCollected.toInt().coerceIn(0, 12)
    val safeHarmony: Int get() = harmonyScore.toInt().coerceIn(0, 100)
    val safeAmbition: Int get() = ambitionScore.toInt().coerceIn(0, 100)
    val safePlayTime: Int get() = playTimeSeconds.toInt().coerceAtLeast(0)
    val endingEnum: EndingType get() = EndingType.fromId(lastEnding)
}
