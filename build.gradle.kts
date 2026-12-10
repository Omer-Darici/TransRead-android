// Surumler tek yerde: AGP ve Kotlin burada sabitlenir.
//
// AGP 9 Kotlin destegini KENDISI getiriyor; `org.jetbrains.kotlin.android`
// eklentisi artik uygulanmaz (uygulanirsa AGP 9 hata veriyor). Compose
// derleyicisi ayri bir eklenti olarak kalir ve KGP surumunu kendisi belirler.
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
