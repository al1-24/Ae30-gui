package com.example.ae30settings.settings

import com.example.ae30settings.midi.RolandSysex

data class ParameterChoice(val value: Int, val label: String)

data class ParameterDef(
    val id: String,
    val label: String,
    val category: Category,
    val address: IntArray,
    val min: Int,
    val max: Int,
    val defaultValue: Int,
    val unit: String = "",
    val signed: Boolean = false,
    val choices: List<ParameterChoice> = emptyList()
) {
    fun labelFor(value: Int): String =
        choices.firstOrNull { it.value == value }?.label ?: "$value$unit"
}

enum class Category(val label: String) {
    BREATH("Capteur de souffle"),
    KEYS("Touches"),
    PERFORMANCE("Jeu"),
    MIDI("MIDI")
}

object Ae30Parameters {

    private const val SYSTEM_BASE_0 = 0x01
    private const val SYSTEM_BASE_1 = 0x00
    private const val SYSTEM_BASE_2 = 0x00

    private fun addr(b3: Int) = intArrayOf(SYSTEM_BASE_0, SYSTEM_BASE_1, SYSTEM_BASE_2, b3)

    val all: List<ParameterDef> = listOf(
        ParameterDef(
            id = "breath_sensitivity",
            label = "Sensibilité du capteur de souffle",
            category = Category.BREATH,
            address = addr(0x00),
            min = 1, max = 10, defaultValue = 5
        ),
        ParameterDef(
            id = "breath_curve",
            label = "Courbe du souffle",
            category = Category.BREATH,
            address = addr(0x01),
            min = 0, max = 3, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "Linéaire"),
                ParameterChoice(1, "Exp1"),
                ParameterChoice(2, "Exp2"),
                ParameterChoice(3, "Log1")
            )
        ),
        ParameterDef(
            id = "breath_threshold",
            label = "Seuil de déclenchement",
            category = Category.BREATH,
            address = addr(0x02),
            min = 0, max = 20, defaultValue = 5
        ),
        ParameterDef(
            id = "key_sensitivity",
            label = "Sensibilité des touches",
            category = Category.KEYS,
            address = addr(0x10),
            min = 1, max = 10, defaultValue = 5
        ),
        ParameterDef(
            id = "vibrato_switch",
            label = "Bascule vibraphone",
            category = Category.KEYS,
            address = addr(0x11),
            min = 0, max = 1, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "Off"),
                ParameterChoice(1, "On")
            )
        ),
        ParameterDef(
            id = "transpose",
            label = "Transposition",
            category = Category.PERFORMANCE,
            signed = true,
            address = addr(0x20),
            min = -12, max = 12, defaultValue = 0,
            unit = " demi-tons"
        ),
        ParameterDef(
            id = "octave_shift",
            label = "Décalage d'octave",
            category = Category.PERFORMANCE,
            signed = true,
            address = addr(0x21),
            min = -2, max = 2, defaultValue = 0
        ),
        ParameterDef(
            id = "midi_channel",
            label = "Canal MIDI",
            category = Category.MIDI,
            address = addr(0x30),
            min = 1, max = 16, defaultValue = 1
        ),
        ParameterDef(
            id = "local_switch",
            label = "Local Control",
            category = Category.MIDI,
            address = addr(0x31),
            min = 0, max = 1, defaultValue = 1,
            choices = listOf(
                ParameterChoice(0, "Off"),
                ParameterChoice(1, "On")
            )
        )
    )

    val deviceId: Int = RolandSysex.DEVICE_ID_DEFAULT

    fun byId(id: String): ParameterDef? = all.firstOrNull { it.id == id }
}
