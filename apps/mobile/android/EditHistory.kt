package studio.omnilens.engine

import java.util.Arrays

/** Bounded per-photo recipes. Snapshots never retain a bitmap. */
class EditHistory {
    class State(sliders: IntArray, @JvmField val filter: Int, @JvmField val strength: Int,
                @JvmField val match: Int, @JvmField val portrait: Int, reference: DoubleArray?) {
        @JvmField val sliders = sliders.clone()
        @JvmField val reference = reference?.clone()

        fun adjustsColor(defaults: IntArray) =
            match > 0 || (filter != 0 && strength > 0) || !Arrays.equals(sliders, defaults)

        fun summary(defaults: IntArray): String {
            val parts = java.util.ArrayList<String>()
            if (!Arrays.equals(sliders, defaults)) parts.add("Adjustments")
            if (match > 0) parts.add("Match $match%")
            if (filter != 0 && strength > 0) parts.add("${Filters.names[filter]} $strength%")
            if (portrait != 0) parts.add(arrayOf("", "Cutout", "Background blur", "Color pop")[portrait])
            return java.lang.String.join(" • ", parts) ?: ""
        }

        fun same(other: State) = Arrays.equals(sliders, other.sliders) && filter == other.filter &&
            strength == other.strength && match == other.match && portrait == other.portrait &&
            Arrays.equals(reference, other.reference)
    }

    private val entries = java.util.ArrayList<State>()
    private var cursor = -1

    fun start(first: State) {
        entries.clear()
        cursor = -1
        commit(first)
    }
    fun current(): State = entries[cursor] ?: throw IllegalStateException("Missing edit")
    fun canUndo() = cursor > 0
    fun canRedo() = cursor + 1 < entries.size

    fun commit(state: State) {
        if (cursor >= 0 && state.same(current())) return
        entries.subList(cursor + 1, entries.size).clear()
        entries.add(state)
        if (entries.size > 51) entries.removeAt(0)
        cursor = entries.size - 1
    }

    fun step(forward: Boolean): State {
        if (forward && canRedo()) cursor++
        if (!forward && canUndo()) cursor--
        return current()
    }
}
