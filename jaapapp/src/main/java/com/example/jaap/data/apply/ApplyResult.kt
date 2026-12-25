package com.example.jaap.data.apply

/** Kết quả của một lần ghi cài đặt hệ thống (đặt chuông...). */
sealed interface ApplyResult {
    data object Success : ApplyResult
    data class Failure(val message: String) : ApplyResult
}
