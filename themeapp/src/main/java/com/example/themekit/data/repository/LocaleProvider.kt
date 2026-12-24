package com.example.themekit.data.repository

import java.util.Locale

/** Supplies the `lang` / `nation` query params sent with every content request. */
class LocaleProvider {
    val lang: String get() = Locale.getDefault().language.ifBlank { "en" }
    val nation: String get() = Locale.getDefault().country.ifBlank { "US" }
}
