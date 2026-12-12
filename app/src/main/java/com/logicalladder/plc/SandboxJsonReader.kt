package com.logicalladder.plc

internal class SandboxJsonReader(
    private val input: String,
    private val maxDepth: Int = MAX_JSON_DEPTH
) {
    private var pos = 0
    private var depth = 0

    fun parseObject(): Map<String, Any?> {
        enter()
        try {
            return parseObjectBody()
        } finally {
            depth--
        }
    }

    private fun parseObjectBody(): Map<String, Any?> {
        skipWhitespace()
        expect('{')
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (peek() == '}') {
            pos++
            return map
        }
        while (true) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> error("Expected ',' or '}' at position $pos")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        enter()
        try {
            return parseArrayBody()
        } finally {
            depth--
        }
    }

    private fun parseArrayBody(): List<Any?> {
        expect('[')
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (peek() == ']') {
            pos++
            return list
        }
        while (true) {
            list += parseValue()
            skipWhitespace()
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> error("Expected ',' or ']' at position $pos")
            }
        }
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        return when (val ch = peek()) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> {
                expectLiteral("true")
                true
            }
            'f' -> {
                expectLiteral("false")
                false
            }
            'n' -> {
                expectLiteral("null")
                null
            }
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected character '$ch' at position $pos")
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (pos < input.length) {
            val ch = input[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) error("Unterminated escape")
                    when (val esc = input[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> {
                            if (pos + 4 > input.length) error("Invalid unicode escape")
                            val code = input.substring(pos, pos + 4).toInt(16)
                            pos += 4
                            sb.append(code.toChar())
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("Unterminated string")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (peek() == '-') pos++
        while (pos < input.length && input[pos] in '0'..'9') pos++
        var isDouble = false
        if (pos < input.length && input[pos] == '.') {
            isDouble = true
            pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
            isDouble = true
            pos++
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        val token = input.substring(start, pos)
        return if (isDouble) token.toDouble() else token.toLong()
    }

    private fun expectLiteral(literal: String) {
        if (!input.startsWith(literal, pos)) {
            error("Expected '$literal' at position $pos")
        }
        pos += literal.length
    }

    private fun expect(expected: Char) {
        if (pos >= input.length || input[pos] != expected) {
            error("Expected '$expected' at position $pos")
        }
        pos++
    }

    private fun peek(): Char {
        if (pos >= input.length) error("Unexpected end of JSON")
        return input[pos]
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos].isWhitespace()) {
            pos++
        }
    }

    private fun enter() {
        depth++
        if (depth > maxDepth) error("JSON exceeds maximum nesting depth")
    }

    companion object {
        const val MAX_JSON_DEPTH = 32
    }
}
