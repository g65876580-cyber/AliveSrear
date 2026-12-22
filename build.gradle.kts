import java.io.File

plugins {
    id("com.android.application") version "9.2.1" apply false
    id("com.android.library") version "9.2.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}

/**
 * 本地构建输出重定向：默认写到 ~/.aura-build/<项目名>，避免仓库位于移动盘或
 * exFAT 文件系统时 build 目录的权限、伴随文件与增量构建问题；源码仍留在仓库内。
 *
 * CI 或 -Palive.useProjectBuildDir=true 时使用项目内默认的 build/ 输出目录。
 */
val isCi = System.getenv("GITHUB_ACTIONS")?.equals("true", ignoreCase = true) == true
val useProjectBuildDir = providers.gradleProperty("alive.useProjectBuildDir").orNull?.toBoolean() == true
if (!isCi && !useProjectBuildDir) {
    val outRoot = File(System.getProperty("user.home"), ".aura-build").resolve(rootProject.name)
    layout.buildDirectory.set(File(outRoot, "root"))
    subprojects {
        layout.buildDirectory.set(File(outRoot, project.name))
    }
}
