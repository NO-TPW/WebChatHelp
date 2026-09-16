plugins {
    id("java")
    kotlin("jvm") version "1.9.24"
    id("org.jetbrains.intellij") version "1.17.4"

}

intellij {
    version.set("2024.1.4")
    type.set("IC") // 社区版，或 "IU" 旗舰版
    plugins.set(listOf("com.intellij.java"))
}

tasks {
    patchPluginXml {
        sinceBuild.set("241")
        untilBuild.set("242.*")
    }
}

group = "com.tpw"
version = "1.0"

repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {

}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(17)
}
