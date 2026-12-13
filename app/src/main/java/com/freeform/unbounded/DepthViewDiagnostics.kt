package com.freeform.unbounded

import android.graphics.Bitmap
import android.graphics.Rect
import android.annotation.SuppressLint
import android.os.SystemClock
import android.util.Log
import androidx.annotation.WorkerThread
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import java.io.File
import java.lang.reflect.Modifier
import java.util.IdentityHashMap
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.Executors

/** One capture per real foreground TextureView; never records notification text. */
internal object DepthViewDiagnostics {
    private val writer = Executors.newSingleThreadExecutor { task ->
        Thread(task, "FreeformDepthDiagnostics").apply { isDaemon = true }
    }
    private val captured = Collections.newSetFromMap(WeakHashMap<TextureView, Boolean>())
    private val loggedAt = mutableMapOf<String, Long>()

    @Synchronized
    fun shouldLog(key: String): Boolean {
        val now = SystemClock.uptimeMillis()
        val previous = loggedAt[key]
        if (previous != null && now - previous < 3_000) return false
        loggedAt[key] = now
        return true
    }

    fun capture(view: TextureView, submitted: Bitmap, holderState: String) {
        if (!captured.add(view)) return
        val submittedSnapshot = runCatching { submitted.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return
        view.postDelayed({
            runCatching {
                val tree = StringBuilder("holder $holderState\n")
                var count = 0
                fun walk(node: View, depth: Int) {
                    if (++count > 700) return
                    val xy = IntArray(2).also(node::getLocationOnScreen)
                    val visible = Rect()
                    val shown = node.getGlobalVisibleRect(visible)
                    val id = runCatching { node.resources.getResourceName(node.id) }.getOrDefault("-")
                    tree.append(" ".repeat(depth)).append(node.javaClass.name)
                        .append(" id=$id xy=${xy.joinToString()} size=${node.width}x${node.height}")
                        .append(" visibility=${node.visibility} alpha=${node.alpha} z=${node.z}")
                        .append(" translation=${node.translationX},${node.translationY}")
                        .append(" scale=${node.scaleX},${node.scaleY} clip=${node.clipBounds}")
                        .append(" visible=$shown:$visible")
                    if (node is TextureView) tree.append(" opaque=${node.isOpaque} transform=${node.getTransform(null)}")
                    if (node is ViewGroup) tree.append(" clipChildren=${node.clipChildren} clipPadding=${node.clipToPadding}")
                    tree.append('\n')
                    if (node is ViewGroup) for (i in 0 until node.childCount) walk(node.getChildAt(i), depth + 1)
                }
                walk(view.rootView, 0)
                val textureSnapshot = view.getBitmap(236, 512)
                writer.execute {
                    writeEvidence(
                        cacheDirectory = view.context.cacheDir,
                        tree = tree.toString(),
                        submitted = submittedSnapshot,
                        texture = textureSnapshot,
                        nodeCount = count,
                    )
                }
            }.onFailure {
                submittedSnapshot.recycle()
                Log.w("FreeformUnbounded", "Foreground view evidence failed", it)
            }
        }, 1_500)
    }

    @WorkerThread
    @SuppressLint("ThreadConstraint")
    private fun writeEvidence(
        cacheDirectory: File,
        tree: String,
        submitted: Bitmap,
        texture: Bitmap?,
        nodeCount: Int,
    ) {
        try {
            runCatching {
                val out = File(cacheDirectory, "freeform-depth-view").apply { mkdirs() }
                File(out, "tree.txt").writeText(tree)
                File(out, "submitted.png").outputStream().use {
                    submitted.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                texture?.let { bitmap ->
                    File(out, "texture.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
                Log.i("FreeformUnbounded", "CI65 one-time foreground view evidence saved=$out nodes=$nodeCount")
            }.onFailure { Log.w("FreeformUnbounded", "Foreground view evidence failed", it) }
        } finally {
            submitted.recycle()
            texture?.recycle()
        }
    }
    /**
     * Dumps only names and shallow runtime types when a private MIUI holder
     * cannot be resolved. This is diagnostic evidence for obfuscated builds;
     * it does not retain the object or change rendering state.
     */
    fun describeReflectionObject(target: Any): String {
        val visited = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
        return describeReflectionObject(target, visited, 0)
    }

    private fun describeReflectionObject(
        target: Any,
        visited: MutableSet<Any>,
        depth: Int,
    ): String {
        if (!visited.add(target)) return "<cycle>"
        val fields = mutableListOf<String>()
        var type: Class<*>? = target.javaClass
        while (type != null && depth <= 1) {
            type.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers) || field.isSynthetic) return@forEach
                val value = runCatching {
                    field.isAccessible = true
                    field.get(target)
                }.getOrNull()
                val rendered = when (value) {
                    null -> "null"
                    is android.view.Surface ->
                        "Surface@${System.identityHashCode(value)} valid=${value.isValid}"
                    else -> {
                        val valueType = value.javaClass.name
                        if (depth == 0 &&
                            (valueType.contains("VideoDepthSurfaceHolder") ||
                                valueType.contains("DepthSurface") ||
                                valueType.contains("SurfaceHolder"))
                        ) {
                            "$valueType@${System.identityHashCode(value)}{" +
                                describeReflectionObject(value, visited, depth + 1) + "}"
                        } else {
                            "$valueType@${System.identityHashCode(value)}"
                        }
                    }
                }
                fields += "${field.name}:$rendered"
            }
            type = type.superclass
        }
        return "${target.javaClass.name}{${fields.joinToString(",")}}"
    }

}
