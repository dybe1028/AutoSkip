package com.dybe.autoskip.models

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    VIETNAMESE("vi");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code == code } ?: SYSTEM
        }
    }
}
