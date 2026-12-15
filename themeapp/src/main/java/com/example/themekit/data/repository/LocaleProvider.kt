package com.example.themekit.data.repository

import java.util.Locale
import javax.inject.Inject

/** Supplies the `lang` / `nation` query params sent with every content request. */
class LocaleProvider @Inject constructor() {
    val lang: String get() = Locale.getDefault().language.ifBlank { "en" }
    val nation: String get() = Locale.getDefault().country.ifBlank { "US" }
}
