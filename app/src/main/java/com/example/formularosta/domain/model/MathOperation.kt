package com.example.formularosta.domain.model

/** Mathematical operations drawn on the links between neighbouring hexagons. */
enum class MathOperation(val symbol: String, val token: Char) {
    SUBTRACT("−", '-'),
    ADD("+", '+'),
    MULTIPLY("×", '*'),
    DIVIDE("÷", '/'),
    POWER("^", '^'),
    ROOT("√", '√')
}
