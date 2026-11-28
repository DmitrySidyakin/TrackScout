plugins {
    id("flow.android.feature")
    id("flow.android.library.compose")
}

android {
    namespace = "flow.forum"
}

dependencies {
    implementation(libs.reorderable)
}
