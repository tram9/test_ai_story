package com.example.themekit.ui.apply

import javax.inject.Inject
import javax.inject.Singleton

/** App người dùng đã gán nhưng chưa Apply, theo từng bộ icon; chỉ giữ trong lần chạy này. */
@Singleton
class IconDraftStore @Inject constructor() {
    private val drafts = mutableMapOf<String, Map<String, String>>()

    /** id dòng -> package đã gán. */
    fun get(setKey: String): Map<String, String> = drafts[setKey].orEmpty()

    fun keep(setKey: String, choices: Map<String, String>) {
        drafts[setKey] = get(setKey) + choices
    }
}
