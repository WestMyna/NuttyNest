plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.compose.screenshot)
}

val releaseKeystoreFile = providers.environmentVariable("NUTTYNEST_KEYSTORE_FILE")
val releaseKeystorePassword = providers.environmentVariable("NUTTYNEST_KEYSTORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("NUTTYNEST_KEY_ALIAS")
val releaseKeyPassword = providers.environmentVariable("NUTTYNEST_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    releaseKeystoreFile,
    releaseKeystorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { it.isPresent }

android {
    namespace = "com.nuttynest.storage"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.nuttynest.storage"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    /**
     * PRD §6.1 双轨发行。权限声明差异放在 src/cn 与 src/gp 的 Manifest，
     * 文件访问能力差异放在两个 flavor 各自的 StorageAccessor 实现。
     */
    flavorDimensions += "market"
    productFlavors {
        create("cn") {
            dimension = "market"
        }
        create("gp") {
            dimension = "market"
            // 便于两个包同机并存对比降级表现
            applicationIdSuffix = ".gp"
            versionNameSuffix = "-gp"
        }
    }

    signingConfigs {
        // 发布密钥只从本机/CI 环境变量读取，不进入源码仓库。
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystoreFile.get())
                storePassword = releaseKeystorePassword.get()
                keyAlias = releaseKeyAlias.get()
                keyPassword = releaseKeyPassword.get()
            }
        }
    }

    buildTypes {
        release {
            optimization {
                // AGP 9 的统一优化入口：启用 R8 代码压缩、混淆、优化与资源收缩。
                // 项目规则统一放在 src/main/keepRules，避免散落在构建脚本里。
                enable = true
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        // minSdk 24 上 java.time 需要脱糖，UI_DESIGN §12.6 的 DateTimeFormatter 依赖它
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        // 只用来读 FLAVOR 与 DEBUG。功能差异一律走 CapabilityFlags，
        // 业务代码里不允许出现 if (BuildConfig.FLAVOR == "cn")
        buildConfig = true
    }

    lint {
        // UI_DESIGN §12.9 要求 values-en 与 values 的键完全对齐，不允许抑制
        error += "MissingTranslation"
        warningsAsErrors = false
        abortOnError = true
    }

    experimentalProperties["android.experimental.enableScreenshotTest"] = true
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    // 真实资产就位前，导航与顶栏用 Material Symbols 占位
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    // PRD §7：Room 是索引与业务状态的单一事实来源；长列表统一走 Paging 3，
    // 可续扫与每日采样交给 WorkManager。flavor 只负责 StorageAccessor 的能力差异。
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    implementation(libs.androidx.documentfile)
    implementation(libs.coil.compose)
    implementation(libs.coil.video)
    // P-20：Commons Compress 负责 7z，Zip4j 负责 AES/ZipCrypto ZIP；
    // XZ 是 Commons Compress 的 7z/LZMA2 可选运行时，必须显式加入。
    implementation(libs.commons.compress)
    implementation(libs.zip4j)
    implementation(libs.xz)

    coreLibraryDesugaring(libs.desugar.jdk.libs)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    screenshotTestImplementation(platform(libs.androidx.compose.bom))
    screenshotTestImplementation(libs.androidx.compose.ui.tooling)
    screenshotTestImplementation(libs.screenshot.validation.api)
}
