package com.nuttynest.storage.domain.model

/** 用户可选的应用语言。实际持久化交给 Android 的 per-app locale。 */
enum class AppLanguage {
    SYSTEM,
    ZH_CN,
    EN,
}
