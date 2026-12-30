package com.example.game.story

import com.example.data.EndingType
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueLine
import com.example.game.model.RelicLore
import com.example.game.model.Speaker

object StoryContent {

    val chapterTitles: Map<Int, Pair<String, String>> = mapOf(
        1 to ("The Shattered Gate" to "Gather the three fallen Sun Shards and awaken the canyon archway."),
        2 to ("Whispering Spire" to "Cross the floating bridge, ignite the Lantern Pillars, and evade the Sentinels."),
        3 to ("Sunken Observatory" to "Collect the Astral Shards beneath the turning brass astrolabe."),
        4 to ("The Solstice Core" to "Shatter the three Rift Tethers while dodging the Core's sweeping beam.")
    )

    val allRelics: List<RelicLore> = listOf(
        RelicLore(
            id = "sundial_fragment",
            title = "Sun-Dial Fragment",
            chapter = 1,
            description = "A warm bronze wedge etched with dawn meridians. It hums quietly whenever held toward the southern horizon."
        ),
        RelicLore(
            id = "cartographer_seal",
            title = "Cartographer's Seal",
            chapter = 1,
            description = "Lyra's waxed brass stamp bearing twin compass needles—one drawn to north, the other to the Solstice Rift."
        ),
        RelicLore(
            id = "compass_of_echoes",
            title = "Compass of Echoes",
            chapter = 2,
            description = "Recovered beside the whispering lanterns. Its cyan needle vibrates when a sentinel stalks nearby."
        ),
        RelicLore(
            id = "spire_key_glyph",
            title = "Spire Key Glyph",
            chapter = 2,
            description = "A levitating obsidian slate inscribed by builders who believed stone could remember sunlight."
        ),
        RelicLore(
            id = "astrolabe_lens",
            title = "Astrolabe Lens",
            chapter = 3,
            description = "Cut from deep cavern quartz, this lens bends dusklight into faint maps of vanished constellations."
        ),
        RelicLore(
            id = "oren_signet",
            title = "Oren's Signet",
            chapter = 3,
            description = "A ring worn by seven generations of Observatory Keepers, still warm from decades of quiet vigil."
        ),
        RelicLore(
            id = "ember_crown_shard",
            title = "Ember Crown Shard",
            chapter = 4,
            description = "A splinter drawn from the heart of the Solstice Core—wild, incandescent, and hungry for a purpose."
        ),
        RelicLore(
            id = "solstice_prism",
            title = "Solstice Prism",
            chapter = 4,
            description = "Refracts amber dawn and indigo twilight into a single steady beam of silver light."
        )
    )

    fun relicById(id: String): RelicLore? = allRelics.firstOrNull { it.id == id }

    fun introDialogue(chapter: Int, choicesMade: List<String>): List<DialogueLine> = when (chapter) {
        1 -> listOf(
            DialogueLine(
                Speaker.NARRATOR,
                "Twilight has frozen across the canyon of Solis. The great archway ahead fractures with golden dust."
            ),
            DialogueLine(
                Speaker.LYRA,
                "Over here, Lantern Bearer! Three Sun Shards fell when the gate cracked. Gather them so we can open the path to the Spire."
            )
        )
        2 -> {
            val sealed = "c1_restore_seal" in choicesMade
            listOf(
                DialogueLine(
                    Speaker.NARRATOR,
                    "High above the cloud floor, ancient obsidian obelisks drift beside a ruined stone bridge."
                ),
                DialogueLine(
                    Speaker.LYRA,
                    if (sealed) {
                        "Your steady hand calmed the gate, and the canyon winds feel lighter. Still—the Spire's sentinels have woken. Pulse your lantern to ignite all three pillars!"
                    } else {
                        "The energy you siphoned gave us speed, though the Spire answered with thunder. Watch the patrolling sentinels—and use Pulse to ignite all three pillars!"
                    }
                )
            )
        }
        3 -> listOf(
            DialogueLine(
                Speaker.NARRATOR,
                "Beneath the mountains, cyan crystals mirror a vast brass astrolabe still turning in silence."
            ),
            DialogueLine(
                Speaker.OREN,
                "So a new lantern reaches the Observatory. Gather the three Astral Shards glowing along the cavern ledges, then speak with me beneath the dome."
            )
        )
        else -> listOf(
            DialogueLine(
                Speaker.NARRATOR,
                "Beyond the vault lies the Solstice Core—floating above a sea of dawn clouds, lashing the sky with sweeping beams."
            ),
            DialogueLine(
                Speaker.LYRA,
                "Three Tether Crystals lock the Core in instability! Dash around the sweeping light beams and shatter each crystal with your Pulse!"
            )
        )
    }

    fun npcDialogue(
        chapter: Int,
        objectiveDone: Boolean,
        choicesMade: List<String>,
        harmony: Int,
        ambition: Int
    ): List<DialogueLine> = when (chapter) {
        1 -> {
            if (!objectiveDone) {
                listOf(
                    DialogueLine(
                        Speaker.LYRA,
                        "Follow the golden compass marker at the top of your screen. Walk through each glowing Sun Shard to gather it!"
                    )
                )
            } else {
                listOf(
                    DialogueLine(
                        Speaker.LYRA,
                        "You found all three! The archway hums again. Wait—listen to the fracture. We can either stitch the seal gently, or draw the raw rift flame into your lantern.",
                        rewardRelicId = "cartographer_seal",
                        choices = listOf(
                            DialogueChoice(
                                id = "c1_restore_seal",
                                label = "Restore the ancient seal gently",
                                harmonyDelta = 15,
                                ambitionDelta = 0,
                                alignmentTag = "Harmony +15",
                                nextLines = listOf(
                                    DialogueLine(
                                        Speaker.LYRA,
                                        "Wise choice. Look—the stones exhale soft gold! The portal to the Whispering Spire is open ahead."
                                    )
                                ),
                                completesChapter = true
                            ),
                            DialogueChoice(
                                id = "c1_siphon_gate",
                                label = "Siphon the Rift's power forward",
                                harmonyDelta = 0,
                                ambitionDelta = 15,
                                alignmentTag = "Ambition +15",
                                nextLines = listOf(
                                    DialogueLine(
                                        Speaker.LYRA,
                                        "Bold... the archway burns twice as bright now! Stay sharp on the ridges ahead—the portal is ready."
                                    )
                                ),
                                completesChapter = true
                            )
                        )
                    )
                )
            }
        }
        2 -> {
            if (!objectiveDone) {
                listOf(
                    DialogueLine(
                        Speaker.LYRA,
                        "Ride the floating bridge toward the far ridge and tap PULSE near each unlit lantern pillar. A pulse also stuns patrolling Sentinels!"
                    )
                )
            } else {
                listOf(
                    DialogueLine(
                        Speaker.LYRA,
                        "All three beacons blaze against the fog! The sentinels are retreating. Whose map should guide our descent into the Observatory?",
                        rewardRelicId = "spire_key_glyph",
                        choices = listOf(
                            DialogueChoice(
                                id = "c2_trust_lyra",
                                label = "Trust Lyra and share the lantern's weight",
                                harmonyDelta = 15,
                                ambitionDelta = 0,
                                alignmentTag = "Harmony +15",
                                nextLines = listOf(
                                    DialogueLine(
                                        Speaker.LYRA,
                                        "Thank you. Whatever waits beneath the mountain, we face it together. Step into the glowing portal!"
                                    )
                                ),
                                completesChapter = true
                            ),
                            DialogueChoice(
                                id = "c2_claim_spire",
                                label = "Claim the Spire's crest for yourself",
                                harmonyDelta = 0,
                                ambitionDelta = 15,
                                alignmentTag = "Ambition +15",
                                nextLines = listOf(
                                    DialogueLine(
                                        Speaker.LYRA,
                                        "I've never seen the beacons bend to one traveler like that. Lead on—the vault portal awaits."
                                    )
                                ),
                                completesChapter = true
                            )
                        )
                    )
                )
            }
        }
        3 -> {
            if (!objectiveDone) {
                listOf(
                    DialogueLine(
                        Speaker.OREN,
                        "Three Astral Shards rest around the astrolabe chamber. Collect them so the vault ceiling may align with the Solstice Core."
                    )
                )
            } else {
                val leanedHarmony = harmony >= ambition
                listOf(
                    DialogueLine(
                        Speaker.OREN,
                        if (leanedHarmony) {
                            "Your lantern glows calm and gold. I feel generations of patience in it. Yet the Core above cannot stay paused forever."
                        } else {
                            "Your lantern cracks with ember and defiance. Power like yours breaks cycles—sometimes to save them, sometimes to burn them."
                        },
                        rewardRelicId = "oren_signet",
                        choices = listOf(
                            DialogueChoice(
                                id = "c3_honor_vow",
                                label = "Honor the Keepers' vow to heal the sky",
                                harmonyDelta = 15,
                                ambitionDelta = 0,
                                alignmentTag = "Harmony +15",
                                nextLines = listOf(
                                    DialogueLine(
                                        Speaker.OREN,
                                        "Then ascend with my blessing, Traveler. The upper portal awaits beside the eastern colonnade."
                                    )
                                ),
                                completesChapter = true
                            ),
                            DialogueChoice(
                                id = "c3_rewrite_orbit",
                                label = "Rewrite the astrolabe's ancient orbit",
                                harmonyDelta = 0,
                                ambitionDelta = 15,
                                alignmentTag = "Ambition +15",
                                nextLines = listOf(
                                    DialogueLine(
                                        Speaker.OREN,
                                        "So be it... the rings turn faster than I have seen in a century. Ascend carefully into the dawn."
                                    )
                                ),
                                completesChapter = true
                            )
                        )
                    )
                )
            }
        }
        else -> {
            if (!objectiveDone) {
                listOf(
                    DialogueLine(
                        Speaker.LYRA,
                        "Jump or sprint around the golden-crimson Core beams and hit PULSE right next to each floating Tether Crystal!"
                    )
                )
            } else {
                val canBalance = harmony >= 50 && ambition >= 50
                val choices = mutableListOf(
                    DialogueChoice(
                        id = "c4_dawn",
                        label = "Restore the golden dawn across Solis",
                        harmonyDelta = 10,
                        ambitionDelta = 0,
                        alignmentTag = "Dawn Ending",
                        nextLines = listOf(
                            DialogueLine(
                                Speaker.NARRATOR,
                                "Warm light sweeps effortlessly across every shattered spire. The Solstice Rift closes like a quiet sigh."
                            )
                        ),
                        completesChapter = true,
                        unlocksEnding = EndingType.DAWN_RESTORED.id
                    ),
                    DialogueChoice(
                        id = "c4_embers",
                        label = "Crown yourself with the Rift's wild embers",
                        harmonyDelta = 0,
                        ambitionDelta = 10,
                        alignmentTag = "Ember Ending",
                        nextLines = listOf(
                            DialogueLine(
                                Speaker.NARRATOR,
                                "The Core bends into a blazing halo above your lantern, igniting twin suns across the horizon."
                            )
                        ),
                        completesChapter = true,
                        unlocksEnding = EndingType.CROWN_OF_EMBERS.id
                    )
                )
                if (canBalance) {
                    choices.add(
                        DialogueChoice(
                            id = "c4_balance",
                            label = "Suspend light and rift in quiet balance",
                            harmonyDelta = 5,
                            ambitionDelta = 5,
                            alignmentTag = "Secret Ending",
                            nextLines = listOf(
                                DialogueLine(
                                    Speaker.OREN,
                                    "You listened to both sides of the horizon... look how still the sky becomes."
                                )
                            ),
                            completesChapter = true,
                            unlocksEnding = EndingType.QUIET_BALANCE.id
                        )
                    )
                }
                listOf(
                    DialogueLine(
                        Speaker.OREN,
                        "The tethers are broken! Now the Solstice Core awaits your final decree, Lantern Bearer.",
                        rewardRelicId = "solstice_prism",
                        choices = choices
                    )
                )
            }
        }
    }
}
