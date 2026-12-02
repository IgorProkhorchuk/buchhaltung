package org.ichderbuchhalter.core.posting

/** Rectangular Hungarian assignment: one distinct column per row, maximum total integer weight. */
internal class MaximumAssignment(private val weights: Array<IntArray>) {
    private val rowCount = weights.size
    private val columnCount = weights.first().size
    private val rowPotential = IntArray(rowCount + 1)
    private val columnPotential = IntArray(columnCount + 1)
    private val columnRow = IntArray(columnCount + 1)
    private val predecessor = IntArray(columnCount + 1)

    fun solve(): IntArray {
        for (row in 1..rowCount) augment(row)
        val result = IntArray(rowCount) { -1 }
        for (column in 1..columnCount) {
            if (columnRow[column] != 0) result[columnRow[column] - 1] = column - 1
        }
        return result
    }

    private fun augment(row: Int) {
        columnRow[0] = row
        val distances = IntArray(columnCount + 1) { Int.MAX_VALUE }
        val visited = BooleanArray(columnCount + 1)
        var column = 0
        do {
            visited[column] = true
            val next = nearestColumn(column, distances, visited)
            updatePotentials(distances[next], distances, visited)
            column = next
        } while (columnRow[column] != 0)
        do {
            val previous = predecessor[column]
            columnRow[column] = columnRow[previous]
            column = previous
        } while (column != 0)
    }

    private fun nearestColumn(column: Int, distances: IntArray, visited: BooleanArray): Int {
        val row = columnRow[column]
        var nearest = 0
        for (candidate in 1..columnCount) {
            if (visited[candidate]) continue
            val cost = -weights[row - 1][candidate - 1] - rowPotential[row] - columnPotential[candidate]
            if (cost < distances[candidate]) {
                distances[candidate] = cost
                predecessor[candidate] = column
            }
            if (nearest == 0 || distances[candidate] < distances[nearest]) nearest = candidate
        }
        return nearest
    }

    private fun updatePotentials(delta: Int, distances: IntArray, visited: BooleanArray) {
        for (column in 0..columnCount) {
            if (visited[column]) {
                rowPotential[columnRow[column]] += delta
                columnPotential[column] -= delta
            } else if (column != 0) {
                distances[column] -= delta
            }
        }
    }
}
