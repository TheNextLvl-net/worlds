plugins {
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24" apply false
}

dependencies {
    compileOnly("dev.faststats.metrics:bukkit:0.33.1")
    compileOnly("io.papermc.paper:paper-api:26.3.build.278.+")
    compileOnly(project(":api"))
}

subprojects {
    apply(plugin = "io.papermc.paperweight.userdev")

    dependencies {
        "compileOnly"("dev.faststats.metrics:bukkit:0.33.1")
        "compileOnly"(project(":api"))
        "compileOnlyApi"(project(":version-specifics"))
    }
}
