package com.example.ae30settings.settings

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
    val displayOffset: Int = 0,
    val displayShift: Int = 0,
    val choices: List<ParameterChoice> = emptyList()
) {
    fun labelFor(value: Int): String {
        choices.firstOrNull { it.value == value }?.let { return it.label }
        val shown = value + displayShift
        val sign = if (shown > 0) "+" else ""
        return sign + shown + unit
    }
}

enum class Category(val label: String) {
    BREATH("Souffle & bite"),
    KEYS("Touches & jeu"),
    SOUND("Son & écran"),
    MIDI("MIDI")
}

object Ae30Parameters {

    private const val SYSTEM_BASE_0 = 0x00
    private const val SYSTEM_BASE_1 = 0x00
    private const val SYSTEM_BASE_2 = 0x00
    private const val SYSTEM_BASE_3 = 0x00

    private fun addr(b3: Int) = intArrayOf(SYSTEM_BASE_0, SYSTEM_BASE_1, SYSTEM_BASE_2, b3)

    val SYSTEM_SAVE_ADDRESS = intArrayOf(0x0F, 0x00, 0x10, 0x00)

    val all: List<ParameterDef> = listOf(
        ParameterDef(
            id = "breath_adjust",
            label = "Sensibilité du souffle",
            category = Category.BREATH,
            address = addr(0x3D),
            min = 0, max = 49, defaultValue = 4,
            displayShift = 1
        ),
        ParameterDef(
            id = "breath_curve",
            label = "Courbe du souffle",
            category = Category.BREATH,
            address = addr(0x3E),
            min = 0, max = 10, defaultValue = 5,
            choices = listOf(
                ParameterChoice(0, "L5"),
                ParameterChoice(1, "L4"),
                ParameterChoice(2, "L3"),
                ParameterChoice(3, "L2"),
                ParameterChoice(4, "L1"),
                ParameterChoice(5, "M"),
                ParameterChoice(6, "H1"),
                ParameterChoice(7, "H2"),
                ParameterChoice(8, "H3"),
                ParameterChoice(9, "H4"),
                ParameterChoice(10, "H5")
            )
        ),
        ParameterDef(
            id = "bite_control_mode",
            label = "Mode de contrôle bite",
            category = Category.BREATH,
            address = addr(0x41),
            min = 0, max = 2, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "Sax"),
                ParameterChoice(1, "E-Wind"),
                ParameterChoice(2, "Off")
            )
        ),
        ParameterDef(
            id = "ewind_bite_sense",
            label = "Sensibilité bite E-Wind",
            category = Category.BREATH,
            address = addr(0x42),
            min = 0, max = 9, defaultValue = 4,
            displayShift = 1
        ),
        ParameterDef(
            id = "fingering_mode",
            label = "Mode de doigté",
            category = Category.KEYS,
            address = addr(0x39),
            min = 0, max = 5, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "Sax"),
                ParameterChoice(1, "Recorder"),
                ParameterChoice(2, "E-Wind"),
                ParameterChoice(3, "Trumpet"),
                ParameterChoice(4, "Flute"),
                ParameterChoice(5, "Clarinet")
            )
        ),
        ParameterDef(
            id = "key_delay",
            label = "Délai des touches",
            category = Category.KEYS,
            address = addr(0x3A),
            min = 0, max = 10, defaultValue = 0
        ),
        ParameterDef(
            id = "octave_key",
            label = "Touche d'octave",
            category = Category.KEYS,
            address = addr(0x3B),
            min = 0, max = 3, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "Oct2"),
                ParameterChoice(1, "Oct3"),
                ParameterChoice(2, "Sax1"),
                ParameterChoice(3, "Sax2")
            )
        ),
        ParameterDef(
            id = "hold_mode",
            label = "Mode Hold",
            category = Category.KEYS,
            address = addr(0x53),
            min = 0, max = 2, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "Off"),
                ParameterChoice(1, "Breath"),
                ParameterChoice(2, "Key")
            )
        ),
        ParameterDef(
            id = "system_transpose",
            label = "Transposition système",
            category = Category.KEYS,
            address = addr(0x77),
            min = -5, max = 6, defaultValue = 0,
            displayOffset = 64
        ),
        ParameterDef(
            id = "master_key_shift",
            label = "Key Shift général",
            category = Category.KEYS,
            address = addr(0x0C),
            min = -24, max = 24, defaultValue = 0,
            unit = " demi-tons",
            displayOffset = 64
        ),
        ParameterDef(
            id = "display_contrast",
            label = "Contraste de l'écran",
            category = Category.SOUND,
            address = addr(0x00),
            min = 1, max = 5, defaultValue = 3
        ),
        ParameterDef(
            id = "output_volume",
            label = "Volume de sortie",
            category = Category.SOUND,
            address = addr(0x0E),
            min = -96, max = 12, defaultValue = 0,
            unit = " dB",
            displayOffset = 128
        ),
        ParameterDef(
            id = "midi_ctrl_sound",
            label = "Son interne en mode MIDI",
            category = Category.MIDI,
            address = addr(0x05),
            min = 0, max = 1, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "Off"),
                ParameterChoice(1, "On")
            )
        ),
        ParameterDef(
            id = "transpose_mode",
            label = "Source de transposition",
            category = Category.MIDI,
            address = addr(0x06),
            min = 0, max = 1, defaultValue = 0,
            choices = listOf(
                ParameterChoice(0, "System"),
                ParameterChoice(1, "Scene")
            )
        ),
        ParameterDef(
            id = "midi_speed",
            label = "Vitesse MIDI",
            category = Category.MIDI,
            address = addr(0x52),
            min = 0, max = 14, defaultValue = 0,
            unit = " ms",
            displayShift = 1
        ),
        ParameterDef(
            id = "midi_out_velocity",
            label = "Vélocité MIDI OUT",
            category = Category.MIDI,
            address = addr(0x22),
            min = 0, max = 127, defaultValue = 0
        )
    )

    val deviceId: Int = RolandSysex.DEVICE_ID_DEFAULT

    fun byId(id: String): ParameterDef? = all.firstOrNull { it.id == id }
}
