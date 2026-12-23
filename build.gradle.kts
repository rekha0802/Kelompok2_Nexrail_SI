// Pengaturan plugin untuk seluruh proyek.
plugins {
    alias(libs.plugins.android.application) apply false

    // Plugin untuk membaca konfigurasi Firebase.
    id("com.google.gms.google-services") version "4.6.0" apply false
}