plugins {
    id("flow.android.feature")
    id("flow.android.library.compose")
}

android {
    namespace = "flow.forum.bookmarks"
}

dependencies {
    implementation(libs.reorderable)
}
