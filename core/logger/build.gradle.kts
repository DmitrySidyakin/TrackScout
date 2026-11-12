plugins {
    id("flow.android.library")
    id("flow.android.hilt")
}

android {
    namespace = "flow.logger"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
}
