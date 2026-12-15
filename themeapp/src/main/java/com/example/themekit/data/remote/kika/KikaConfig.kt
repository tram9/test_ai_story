package com.example.themekit.data.remote.kika

import java.security.MessageDigest

/**
 * Cấu hình gọi thẳng API Kika (server thật của app mẫu). Dùng để demo nội dung thật.
 *
 * Lưu ý: đây là hạ tầng nội bộ của Kika, chỉ dùng để học/demo. App thật nên có backend riêng.
 * sign KHÔNG phụ thuộc endpoint/offset nên cố định theo thiết bị; đổi [DUID_RAW] khi đổi máy.
 */
object KikaConfig {
    const val BASE_URL = "https://backend-wallpaper.kika-backend.com"

    const val APP_KEY = "dcbedc53960e9e3547d8d1e330ffd5fe"
    const val APP_VERSION = "815"
    const val DUID_RAW = "42e28f766d6d0a4bfd72149f7f7d32e404a46e74" // id thiết bị (hash đầu trong User-Agent)
    const val OBID = "7f1ba79f289cb6806eb3a8b6cd509d220cf0eefb"
    const val CHANNEL = "com.icons.widgets.control.center.pink.black.themely"
    const val ANDROID_VERSION = "37"
    const val MANUFACTURER = "Google"

    /** sign = MD5("app_key"+appKey+"app_version"+appVersion+"duid"+DUID_RAW). */
    val sign: String by lazy { md5("app_key$APP_KEY" + "app_version$APP_VERSION" + "duid$DUID_RAW") }

    /** Param duid trong URL = MD5(DUID_RAW). */
    val duid: String by lazy { md5(DUID_RAW) }

    val userAgent: String =
        "$CHANNEL/$APP_VERSION ($DUID_RAW/$APP_KEY) Country/US Language/en System/android Version/$ANDROID_VERSION Screen/420"

    /** Các tham số query gắn vào mọi request. */
    fun commonParams(offset: Int, fetchSize: Int, lang: String, nation: String): Map<String, String> = linkedMapOf(
        "offset" to offset.toString(),
        "fetch_size" to fetchSize.toString(),
        "sign" to sign,
        "obid" to OBID,
        "duid" to duid,
        "appKey" to APP_KEY,
        "nation" to nation,
        "androidVersion" to ANDROID_VERSION,
        "language" to lang,
        "manufacturer" to MANUFACTURER,
        "appVersion" to APP_VERSION,
        "channel" to CHANNEL,
        "packageName" to CHANNEL,
        "isDebug" to "false",
    )

    fun md5(input: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
