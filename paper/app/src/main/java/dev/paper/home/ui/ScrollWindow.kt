package dev.paper.home.ui

data class ScrollWindow(val firstVisible: Int, val capacity: Int) {

    init {
        require(capacity >= 1)
    }

    fun following(focused: Int): ScrollWindow = when {
        focused < firstVisible -> copy(firstVisible = focused)
        focused > lastVisible -> copy(firstVisible = focused - capacity + 1)
        else -> this
    }

    fun withCapacity(rows: Int): ScrollWindow = copy(capacity = rows.coerceAtLeast(1))

    private val lastVisible get() = firstVisible + capacity - 1
}
