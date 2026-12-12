package com.ankan.nofaptracker

import android.content.Context

/** The alarm tones the player can pick: display name and raw resource name. */
val ALARM_TONES: List<Pair<String, String>> = listOf(
    "Glass marimba rise" to "alarm_01_glass_marimba_rise",
    "Electric piano chimes" to "alarm_02_electric_piano_chimes",
    "Kalimba cascade" to "alarm_03_kalimba_cascade",
    "Synth sunrise" to "alarm_04_synth_sunrise",
    "Bell and pad swell" to "alarm_05_bell_and_pad_swell",
    "Digital ping pattern" to "alarm_06_digital_ping_pattern",
    "Hand bell ring up" to "alarm_07_hand_bell_ring_up",
    "Funk groove wake" to "alarm_08_funk_groove_wake",
    "Harp arpeggios" to "alarm_09_harp_arpeggios",
    "Crystal sequencer" to "alarm_10_crystal_sequencer",
    "Vibraphone sunrise" to "alarm_11_vibraphone_sunrise",
    "Steel drum morning" to "alarm_12_steel_drum_morning",
    "Celesta sparkle" to "alarm_13_celesta_sparkle",
    "Acoustic guitar fingerpick" to "alarm_14_acoustic_guitar_fingerpick",
    "Xylophone bounce" to "alarm_15_xylophone_bounce",
    "Organ and bells rise" to "alarm_16_organ_and_bells_rise",
    "Singing bowl awakening" to "alarm_17_singing_bowl_awakening",
    "Chiptune wake" to "alarm_18_chiptune_wake",
    "Lofi piano morning" to "alarm_19_lofi_piano_morning",
    "Deep house wake" to "alarm_20_deep_house_wake",
    "Pizzicato playful" to "alarm_21_pizzicato_playful",
    "Glockenspiel and harp" to "alarm_22_glockenspiel_and_harp",
    "Taiko and bells" to "alarm_23_taiko_and_bells",
    "Wind chime morning" to "alarm_24_wind_chime_morning",
    "Music box waltz" to "alarm_25_music_box_waltz",
    "Bossa nova wake" to "alarm_26_bossa_nova_wake",
    "Electro pop wake" to "alarm_27_electro_pop_wake",
    "Flute and harp dawn" to "alarm_28_flute_and_harp_dawn",
    "Latin percussion wake" to "alarm_29_latin_percussion_wake",
    "Synthwave sunrise" to "alarm_30_synthwave_sunrise"
)

object AlarmTones {
    /** Resource id for a tone index, or 0 when it cannot be found. */
    fun resId(context: Context, index: Int): Int {
        val name = ALARM_TONES.getOrElse(index) { ALARM_TONES[0] }.second
        return context.resources.getIdentifier(name, "raw", context.packageName)
    }
}
