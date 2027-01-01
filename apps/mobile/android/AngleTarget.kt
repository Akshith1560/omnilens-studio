package studio.omnilens.engine

/** Rotation matrices map device axes to world space. Rear lens faces -Z. */
class AngleTarget {
    private var saved: FloatArray? = null
    @JvmField var right = 0.0
    @JvmField var up = 0.0
    @JvmField var roll = 0.0
    @JvmField var error = 0.0

    fun pinned() = saved != null
    fun clear() { saved = null }
    fun pin(matrix: FloatArray) {
        saved = matrix.clone()
        update(matrix)
    }

    fun update(current: FloatArray) {
        val target = saved ?: return
        fun dot(axis: Int, other: Int): Double {
            var sum = 0.0
            for (row in 0..2) sum += current[3 * row + axis] * target[3 * row + other]
            return sum
        }
        val x = -dot(0, 2)
        val y = -dot(1, 2)
        val z = dot(2, 2)
        val lateral = Math.hypot(x, y)
        error = Math.toDegrees(Math.atan2(lateral, z))
        if (lateral < 1e-6) {
            right = if (z < 0) 180.0 else 0.0
            up = 0.0
        } else {
            right = error * x / lateral
            up = error * y / lateral
        }
        roll = Math.toDegrees(Math.atan2(dot(0, 1), dot(1, 1)))
    }
    fun aligned() = pinned() && error <= 2 && Math.abs(roll) <= 2
}
