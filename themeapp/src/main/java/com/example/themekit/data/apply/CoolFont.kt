package com.example.themekit.data.apply

/**
 * "Icon Fonts" kiểu bản mẫu (CoolFontTransformer): KHÔNG phải font thật, mà THAY ký tự A–Z/a–z/0–9
 * bằng ký tự Unicode tương ứng. Áp lên NHÃN của icon shortcut.
 */
enum class CoolFont(val label: String) {
    NONE("Mặc định"),
    BOLD("Đậm"),
    ITALIC_BOLD("Đậm nghiêng"),
    SCRIPT("Thư pháp"),
    MONO("Monospace"),
    CIRCLED("Vòng tròn");

    fun transform(input: String): String {
        if (this == NONE) return input
        val sb = StringBuilder(input.length)
        for (c in input) {
            val cp = when (c) {
                in 'A'..'Z' -> upperBase()?.plus(c - 'A')
                in 'a'..'z' -> lowerBase()?.plus(c - 'a')
                in '0'..'9' -> digitBase()?.plus(c - '0')
                else -> null
            }
            if (cp != null) sb.appendCodePoint(cp) else sb.append(c)
        }
        return sb.toString()
    }

    /** Mẫu hiển thị trong màn chọn font. */
    fun sample(): String = transform("Aa1")

    private fun upperBase(): Int? = when (this) {
        BOLD -> 0x1D400; ITALIC_BOLD -> 0x1D468; SCRIPT -> 0x1D4D0; MONO -> 0x1D670; CIRCLED -> 0x24B6
        else -> null
    }

    private fun lowerBase(): Int? = when (this) {
        BOLD -> 0x1D41A; ITALIC_BOLD -> 0x1D482; SCRIPT -> 0x1D4EA; MONO -> 0x1D68A; CIRCLED -> 0x24D0
        else -> null
    }

    private fun digitBase(): Int? = when (this) {
        BOLD -> 0x1D7CE; MONO -> 0x1D7F6
        else -> null
    }
}
