plugins { war }

group = "ru.itmo.web3"
java { toolchain.languageVersion.set(JavaLanguageVersion.of(17)) }
repositories { mavenCentral() }
dependencies {
    providedCompile("jakarta.platform:jakarta.jakartaee-api:11.0.0")
}
tasks.war { archiveFileName.set("web3.war") }
tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }