plugins { id("com.android.application") }
android {
 namespace = "br.com.centralv720"
 compileSdk = 35
 defaultConfig { applicationId = "br.com.centralv720"; minSdk = 24; targetSdk = 34; versionCode = 5; versionName = "0.5" }
}

dependencies {
 implementation("com.journeyapps:zxing-android-embedded:4.3.0")
 testImplementation("junit:junit:4.13.2")
}
