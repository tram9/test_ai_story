package com.example.themekit.ui.apply


/** App người dùng đã gán nhưng chưa Apply, theo từng bộ icon; chỉ giữ trong lần chạy này. */
class IconDraftStore {
    private val drafts = mutableMapOf<String, Map<String, String>>()

    /** id dòng -> package đã gán. */
    fun get(setKey: String): Map<String, String> = drafts[setKey].orEmpty()

    fun keep(setKey: String, choices: Map<String, String>) {
        drafts[setKey] = get(setKey) + choices
    }
}
