import com.android.tools.r8.CompilationMode
import com.android.tools.r8.D8
import com.android.tools.r8.D8Command
import com.android.tools.r8.OutputMode
import com.android.tools.r8.utils.ArchiveResourceProvider
import ru.vyarus.gradle.plugin.animalsniffer.AnimalSniffer

plugins {
    // Fails the build if the patches file uses JDK APIs that do not exist on Android.
    alias(libs.plugins.animalsniffer)
}

group = "app.template"

patches {
    // TODO: Update this section with your project details.
    about {
        name = "UserXYZ Patches"
        description = "Patches for apps I like"
        source = "git@github.com:UserXYZ/morphe-patches.git"
        author = "Awesome dev"
        contact = "na"
        website = "na"
        license = "GPLv3"
    }
}

// Separate configuration so gson is available at runtime for the
// generatePatchesList task but never bundled into the APK.
val patchListGeneratorClasspath = configurations.create("patchListGeneratorClasspath")

dependencies {
    compileOnly(libs.gson)
    patchListGeneratorClasspath(libs.gson)

    // Android API level 26 is the minimum API the patches are compiled for (see buildAndroid).
    signature(libs.android.api.signature) { artifact { type = "signature" } }
}

animalsniffer {
    // Checking only the compiled sources would miss bundled dependencies,
    // so the whole patches file is checked by checkAndroidApi below.
    sourceSets = emptyList()
}

tasks {
    val patchesFile = jar.flatMap { it.archiveFile }

    register<JavaExec>("generatePatchesList") {
        description = "Build patch with patch list"

        dependsOn(build)

        classpath = sourceSets["main"].runtimeClasspath + patchListGeneratorClasspath
        mainClass.set("util.PatchListGeneratorKt")
        argumentProviders.add(CommandLineArgumentProvider {
            listOf(patchesFile.get().asFile.absolutePath)
        })
    }

    // Runs D8 on every class in the patches file (the patches and all bundled dependencies)
    // but outputs class files instead of dex, so the check sees the code as it runs on Android,
    // after D8 has replaced methods it backports such as List.of() and Optional.isEmpty().
    val desugarPatchesClasses = register("desugarPatchesClasses") {
        val classpath = sourceSets["main"].compileClasspath
        val output = layout.buildDirectory.file("animalsniffer/patches-desugared.jar")

        inputs.file(patchesFile)
        inputs.files(classpath)
        outputs.file(output)
package app.template.patches.permissions

import app.morphe.patcher.patch.resourcePatch
import org.w3c.dom.Element

/**
 * TEST PATCH - removes <uses-permission> entries from the app's AndroidManifest.xml.
 *
 * An app can only ask for (and use) permissions it declares. Once a permission is
 * removed here, Android never grants it and never shows the prompt for it, and the
 * app treats it as "denied".
 *
 * Written against SIMOSA / Jazz World 3.3.7 (com.jazz.jazzworld), but it has no
 * compatibleWith() on purpose so there is less to go wrong in a first build.
 * It only removes the permissions listed below, so on other apps it does nothing
 * except remove whichever of these happen to be declared.
 *
 * To change what is removed: move a line between the two lists.
 */

// Removed by this patch.
private val permissionsToRemove = setOf(
    // Advertising ID and ad-attribution APIs (used by ad and tracking SDKs).
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_ADSERVICES_CUSTOM_AUDIENCE",
    "android.permission.ACCESS_ADSERVICES_TOPICS",
    // Play install-referrer service (used for install attribution).
    "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
    // Vendor-store / vendor-launcher data that a Jazz app has no need for.
    "com.huawei.appmarket.service.commondata.permission.GET_COMMON_DATA",
    "com.samsung.android.mapsagent.permission.READ_APP_INFO",
    // Microphone.
    "android.permission.RECORD_AUDIO",
)

// NOT removed by default. Move a line up into permissionsToRemove to remove it too.
// The note says what could stop working if you do.
@Suppress("unused")
private val permissionsKeptForNow = setOf(
    "android.permission.ACCESS_FINE_LOCATION",      // nearby offers / store locator
    "android.permission.ACCESS_COARSE_LOCATION",    // same
    "android.permission.READ_CONTACTS",             // picking a contact to recharge / send load
    "android.permission.CAMERA",                    // QR scan, ID/KYC photo
    "android.permission.READ_EXTERNAL_STORAGE",     // picking files / images
    "android.permission.WRITE_EXTERNAL_STORAGE",    // saving files on old Android
    "android.permission.READ_MEDIA_IMAGES",         // picking images on Android 13+
    "android.permission.READ_MEDIA_VIDEO",          // picking videos on Android 13+
    "android.permission.BLUETOOTH",                 // rarely needed
    "android.permission.READ_BASIC_PHONE_STATE",    // SIM / phone info - risky to remove
    "android.permission.RECEIVE_BOOT_COMPLETED",    // restarting background work after reboot
    "android.permission.SCHEDULE_EXACT_ALARM",      // exact-time reminders
    "android.permission.USE_EXACT_ALARM",           // exact-time reminders
)

@Suppress("unused")
val removeUnusedPermissionsPatch = resourcePatch(
    name = "Remove unused permissions",
    description = "Removes advertising, vendor-specific and microphone permissions from the manifest.",
) {
    execute {
        document("AndroidManifest.xml").use { document ->
            val nodes = document.getElementsByTagName("uses-permission")

            // Collect first, remove second: the node list is live and shrinks as we remove.
            val toRemove = mutableListOf<Element>()
            for (i in 0 until nodes.length) {
                val element = nodes.item(i) as Element
                if (element.getAttribute("android:name") in permissionsToRemove) {
                    toRemove.add(element)
                }
            }

            toRemove.forEach { it.parentNode.removeChild(it) }
        }
    }
}

"].compileClasspath
        animalsnifferSignatures = configurations["signature"]
        animalsnifferClasspath = configurations["animalsniffer"]
        // Only used to show source lines in the report.
        sourcesDirs = sourceSets["main"].allSource.sourceDirectories
        reports.text.outputLocation = layout.buildDirectory.file("reports/animalsniffer/patches.text")
        reports.csv.outputLocation = layout.buildDirectory.file("reports/animalsniffer/patches.csv")
    }

    check {
        dependsOn(checkAndroidApi)
    }

    // buildAndroid does not depend on check.
    named("buildAndroid") {
        dependsOn(checkAndroidApi)
    }

    // Used by gradle-semantic-release-plugin.
    publish {
        dependsOn("generatePatchesList")
    }
}
