plugins {
    id("java")
}

group = "ru.itmo.web2"
version = "1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(files("libs/fastcgi-lib.jar"))
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "ru.itmo.web2.Main"
    }

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })

    archiveFileName = "fcgi-server.jar"
}

