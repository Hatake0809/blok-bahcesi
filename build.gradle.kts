import java.util.Properties

// Kotlin kullanılmıyor; Android eklentisi istediği için önbellekteki sürüme sabitlenir.
buildscript {
    dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21") }
}
plugins { id("com.android.application") version "9.5.3" apply false }

val yerel = Properties().apply { file("local.properties").takeIf { it.exists() }?.reader()?.use(::load) }
extra["imza"] = yerel.getProperty("imza.dosyasi") ?: ""
allprojects {
    yerel.getProperty("derleme.klasoru")?.let { layout.buildDirectory = file("$it/${project.name}") }
}
