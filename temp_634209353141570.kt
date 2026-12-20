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
