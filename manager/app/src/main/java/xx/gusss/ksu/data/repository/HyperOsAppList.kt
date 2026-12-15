package xx.gusss.ksu.data.repository

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import xx.gusss.ksu.data.model.HYPEROS_PACKAGE

private data class Revision(
    val packageName: String,
    val uid: Int,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val version: Long,
    val sourceDir: String?,
    val splitSourceDirs: List<String>?,
)

private fun PackageInfo.codeLessRevision(): Revision? {
    val app = applicationInfo ?: return null
    if (app.flags and ApplicationInfo.FLAG_HAS_CODE != 0) return null
    return Revision(
        packageName, app.uid, firstInstallTime, lastUpdateTime, longVersionCode,
        app.sourceDir, app.splitSourceDirs?.toList(),
    )
}

internal class HyperOsAppList {
    // The root service is unbound after each scan. Keep marker decisions in the Manager process.
    @Volatile
    private var markers: Map<Revision, Boolean>? = null

    class Loaded(
        val packages: List<PackageInfo>,
        private val isMarked: (PackageInfo) -> Boolean,
    ) {
        // True only for code-less packages marked hyperos_package in their manifest.
        fun isHyperOsMarked(pkg: PackageInfo): Boolean = isMarked(pkg)
    }

    suspend fun load(fetch: suspend (readMetadata: Boolean) -> List<PackageInfo>): Loaded {
        var previous = markers
        var packages = fetch(previous == null)
        if (previous != null && packages.any { pkg ->
                val revision = pkg.codeLessRevision()
                revision != null && revision !in previous
            }
        ) {
            // A new or updated code-less package needs a fresh manifest decision.
            previous = null
            packages = fetch(true)
        }

        val next = mutableMapOf<Revision, Boolean>()
        for (pkg in packages) {
            val revision = pkg.codeLessRevision() ?: continue
            val app = pkg.applicationInfo!!
            next[revision] = previous?.get(revision)
                ?: (app.metaData?.getBoolean(HYPEROS_PACKAGE) == true)
            app.metaData = null
        }
        markers = next
        return Loaded(packages) { pkg ->
            val revision = pkg.codeLessRevision() ?: return@Loaded false
            next[revision] == true
        }
    }
}
