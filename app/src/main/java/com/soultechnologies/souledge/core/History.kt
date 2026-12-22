package com.soultechnologies.souledge.core

/**
 * One change to the job, kept whole so it can be put back on its own.
 *
 * This is the undo he asked for: not one button that walks the whole drawing
 * backwards, but a list where every line is a single change and he decides which
 * one goes back. Undoing a line leaves every other line exactly as it is now.
 */
data class EditStep(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val before: Project,
    val after: Project,
    val atMs: Long = System.currentTimeMillis(),
    /** True while this change is undone, so the screen can offer to put it back. */
    val undone: Boolean = false
) {
    /** The shape this change touched, when it touched exactly one. */
    val roomId: String?
        get() {
            val changed = History.changedRoomIds(before, after)
            return if (changed.size == 1) changed.first() else null
        }
}

object History {

    /** How many changes are kept. Enough to cover a session of drawing, not the whole file. */
    const val MAX = 80

    fun changedRoomIds(before: Project, after: Project): Set<String> {
        val a = before.rooms.associateBy { it.id }
        val b = after.rooms.associateBy { it.id }
        val out = LinkedHashSet<String>()
        for (id in a.keys + b.keys) {
            if (a[id] != b[id]) out.add(id)
        }
        return out
    }

    /**
     * Puts back the change [step] made, and nothing else: the shapes it touched go
     * back to what they were, a shape it added goes away, a shape it removed comes
     * back, and the job's own fields it changed go back to their old values.
     */
    fun revert(current: Project, step: EditStep): Project = apply(current, step.before, step.after)

    /** Puts the change back again, after it was undone. */
    fun reapply(current: Project, step: EditStep): Project = apply(current, step.after, step.before)

    private fun apply(current: Project, target: Project, other: Project): Project {
        val ids = changedRoomIds(other, target)
        var rooms = current.rooms.toMutableList()
        for (id in ids) {
            val want = target.rooms.firstOrNull { it.id == id }
            val at = rooms.indexOfFirst { it.id == id }
            if (want == null) {
                if (at >= 0) rooms.removeAt(at)
            } else if (at >= 0) {
                rooms[at] = want
            } else {
                rooms.add(want)
            }
        }
        // A shape that came back may point at a parent that went away; keep the
        // tree honest rather than leaving a dangling reference behind.
        val known = rooms.map { it.id }.toSet()
        rooms = rooms.map { r ->
            if (r.parentId != null && !known.contains(r.parentId)) r.copy(parentId = null) else r
        }.toMutableList()

        var out = current.copy(rooms = rooms)
        if (other.name != target.name) out = out.copy(name = target.name)
        if (other.customer != target.customer) out = out.copy(customer = target.customer)
        if (other.customerPhone != target.customerPhone) out = out.copy(customerPhone = target.customerPhone)
        if (other.customerAddress != target.customerAddress) out = out.copy(customerAddress = target.customerAddress)
        if (other.marginPercent != target.marginPercent) out = out.copy(marginPercent = target.marginPercent)
        if (other.paid != target.paid) out = out.copy(paid = target.paid)
        if (other.overrides != target.overrides) out = out.copy(overrides = target.overrides)
        if (other.photos != target.photos) out = out.copy(photos = target.photos)
        if (other.notes != target.notes) out = out.copy(notes = target.notes)
        if (other.backdrop != target.backdrop) out = out.copy(backdrop = target.backdrop)
        if (other.dateMs != target.dateMs) out = out.copy(dateMs = target.dateMs)
        return out
    }

    /** Adds a step, merging a repeat of the same change made moments ago into one line. */
    fun add(steps: List<EditStep>, step: EditStep, mergeWindowMs: Long = 2500): List<EditStep> {
        val last = steps.lastOrNull()
        val merged = if (
            last != null &&
            !last.undone &&
            last.labelAr == step.labelAr &&
            step.atMs - last.atMs <= mergeWindowMs &&
            changedRoomIds(last.after, step.before).isEmpty()
        ) {
            steps.dropLast(1) + last.copy(after = step.after, atMs = step.atMs)
        } else {
            steps + step
        }
        return if (merged.size > MAX) merged.takeLast(MAX) else merged
    }
}
