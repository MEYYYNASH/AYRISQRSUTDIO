package com.example.model

object SimpleJson {
  fun encodeFlatMap(entries: Map<String, Any?>): String {
    val sb = StringBuilder("{")
    var first = true
    for ((k, v) in entries) {
      if (!first) sb.append(',')
      first = false
      sb.append('"').append(escape(k)).append("\":")
      when (v) {
        null -> sb.append("null")
        is Boolean -> sb.append(v.toString())
        is Number -> sb.append(v.toString())
        else -> sb.append('"').append(escape(v.toString())).append('"')
      }
    }
    sb.append('}')
    return sb.toString()
  }

  fun decodeFlatMap(json: String): Map<String, String?> {
    val trimmed = json.trim()
    if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return emptyMap()
    val result = linkedMapOf<String, String?>()
    var i = 1
    val len = trimmed.length - 1

    fun skipWs() {
      while (i < len && trimmed[i].isWhitespace()) i++
    }

    fun readString(): String {
      i++ // skip opening quote
      val sb = StringBuilder()
      while (i < len) {
        val c = trimmed[i++]
        if (c == '"') break
        if (c == '\\' && i < len) {
          when (val esc = trimmed[i++]) {
            'n' -> sb.append('\n')
            'r' -> sb.append('\r')
            't' -> sb.append('\t')
            '"' -> sb.append('"')
            '\\' -> sb.append('\\')
            'u' -> {
              if (i + 4 <= len) {
                val hex = trimmed.substring(i, i + 4)
                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                i += 4
              }
            }
            else -> sb.append(esc)
          }
        } else {
          sb.append(c)
        }
      }
      return sb.toString()
    }

    while (i < len) {
      skipWs()
      if (i >= len || trimmed[i] != '"') break
      val key = readString()
      skipWs()
      if (i >= len || trimmed[i] != ':') break
      i++
      skipWs()
      if (i >= len) break
      val value: String? = if (trimmed[i] == '"') {
        readString()
      } else {
        val start = i
        while (i < len && trimmed[i] != ',' && !trimmed[i].isWhitespace()) i++
        val token = trimmed.substring(start, i)
        if (token == "null") null else token
      }
      result[key] = value
      skipWs()
      if (i < len && trimmed[i] == ',') i++
    }
    return result
  }

  private fun escape(s: String): String = buildString(s.length) {
    for (c in s) {
      when (c) {
        '\\' -> append("\\\\")
        '"' -> append("\\\"")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> append(c)
      }
    }
  }
}
