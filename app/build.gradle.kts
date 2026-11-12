
plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.digitalcookbook"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.digitalcookbook"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("com.google.android.material:material:1.13.0")
    implementation(libs.androidx.material3)
}
