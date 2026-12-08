plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.yunshu"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.yunshu"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // 后端地址：模拟器用 10.0.2.2，真机改成电脑局域网 IP（也可在 App 内登录页修改）
        buildConfigField("String", "DEFAULT_BASE_URL", "\"http://10.0.2.2:8080\"")
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // 调试签名：如果工程根目录放了 debug.keystore 就用它（本机沙箱不能写 ~/.android），否则走默认
    val localKeystore = file("${rootProject.projectDir}/debug.keystore")
    if (localKeystore.exists()) {
        signingConfigs {
            getByName("debug") {
                storeFile = localKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}