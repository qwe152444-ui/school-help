plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.aboutlibraries)
}

android {
    namespace = "com.schoolhelp.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.schoolhelp.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        // AGP 8+ 默认不生成 BuildConfig 了，需要显式打开才能在代码里读 BuildConfig.VERSION_NAME（关于页要用）。
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)

    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.work.runtime.ktx)

    // 桌面小组件——Glance 是独立于 Compose 应用 UI 的另一套渲染系统，不能复用 Material3 主题，
    // 小组件的颜色由 WidgetTheme.kt 手动从 ThemeRegistry 读取并转换成 Glance 的 ColorProvider。
    implementation(libs.glance.appwidget)
    // 开源许可证页面——AboutLibraries 在编译时自动扫描全部依赖生成清单，不用手动维护，
    // 以后加依赖会自动出现在许可证页里，不会漏掉或忘记同步。
    implementation(libs.aboutlibraries.compose.m3)
    testImplementation(libs.junit)
    // Android 单元测试里 org.json.* 只是空壳实现（调用即抛 "not mocked"），
    // ScheduleJsonCodec 用到了 org.json——这里加真实的 org.json 库到测试classpath，
    // 让它在单元测试时覆盖掉 Android 的空壳实现，不需要引入 Robolectric。
    testImplementation(libs.json.org)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
