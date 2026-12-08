// 顶层构建脚本：只声明插件版本，不在这里加依赖
plugins {
    alias(libs.plugins.android.application) apply false
}