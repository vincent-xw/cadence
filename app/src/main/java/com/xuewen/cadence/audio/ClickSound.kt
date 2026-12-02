package com.xuewen.cadence.audio

enum class ClickSound(val storageKey: String, val label: String, val hint: String) {
    BEEP("beep", "滴", "清脆电子音"),
    WOOD("wood", "哒", "木质敲击音");

    companion object {
        fun fromKey(key: String?): ClickSound =
            entries.firstOrNull { it.storageKey == key } ?: BEEP
    }
}
