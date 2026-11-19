package com.cbferz.mushokutensei.physics

import kotlin.math.floor

/**
 * Immovable collision shapes (trees, rocks, house walls, platforms).
 * [group] lets a streamed world chunk remove everything it added in one call.
 */
sealed class StaticCollider(
    val group: Int,
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val bottom: Float,
    val top: Float
) {
    /** Query stamp used by [StaticIndex] to de-duplicate colliders spanning several cells. */
    internal var stamp = 0
}

/** Vertical cylinder: trunk, pillar, barrel. */
class CylinderCollider(
    group: Int,
    val cx: Float,
    val cz: Float,
    val radius: Float,
    bottom: Float,
    top: Float
) : StaticCollider(group, cx - radius, cx + radius, cz - radius, cz + radius, bottom, top)

/** Axis-aligned box: wall, crate, step, platform. */
class BoxCollider(
    group: Int,
    minX: Float,
    minY: Float,
    minZ: Float,
    maxX: Float,
    maxY: Float,
    maxZ: Float
) : StaticCollider(group, minX, maxX, minZ, maxZ, minY, maxY)

/** Uniform XZ grid so a query only looks at colliders near the body instead of all of them. */
internal class StaticIndex(private val cell: Float = 8f) {
    private val cells = HashMap<Long, ArrayList<StaticCollider>>()
    private val all = ArrayList<StaticCollider>()
    private var stampCounter = 0

    val size: Int get() = all.size

    private fun key(cx: Int, cz: Int): Long = (cx.toLong() shl 32) xor (cz.toLong() and 0xffffffffL)
    private fun cellOf(v: Float): Int = floor(v / cell).toInt()

    fun add(collider: StaticCollider) {
        all.add(collider)
        for (cx in cellOf(collider.minX)..cellOf(collider.maxX)) {
            for (cz in cellOf(collider.minZ)..cellOf(collider.maxZ)) {
                cells.getOrPut(key(cx, cz)) { ArrayList() }.add(collider)
            }
        }
    }

    fun removeGroup(group: Int) {
        var i = all.size - 1
        while (i >= 0) {
            val collider = all[i]
            if (collider.group == group) {
                all.removeAt(i)
                for (cx in cellOf(collider.minX)..cellOf(collider.maxX)) {
                    for (cz in cellOf(collider.minZ)..cellOf(collider.maxZ)) {
                        val k = key(cx, cz)
                        val list = cells[k] ?: continue
                        list.remove(collider)
                        if (list.isEmpty()) cells.remove(k)
                    }
                }
            }
            i--
        }
    }

    fun clear() {
        all.clear()
        cells.clear()
    }

    /** Fills [out] with the distinct colliders whose XZ bounds touch the query rectangle. */
    fun gather(minX: Float, maxX: Float, minZ: Float, maxZ: Float, out: ArrayList<StaticCollider>) {
        out.clear()
        stampCounter++
        for (cx in cellOf(minX)..cellOf(maxX)) {
            for (cz in cellOf(minZ)..cellOf(maxZ)) {
                val list = cells[key(cx, cz)] ?: continue
                for (i in 0 until list.size) {
                    val collider = list[i]
                    if (collider.stamp != stampCounter) {
                        collider.stamp = stampCounter
                        if (collider.maxX >= minX && collider.minX <= maxX &&
                            collider.maxZ >= minZ && collider.minZ <= maxZ
                        ) {
                            out.add(collider)
                        }
                    }
                }
            }
        }
    }
}
