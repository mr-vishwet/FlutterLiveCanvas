package com.fluttercanvas.generation

object SampleValueGenerator {

    fun forType(type: String, paramName: String = ""): String? {
        val cleanType = type.trim().removeSuffix("?").removePrefix("final ").removePrefix("const ")

        val nameLower = paramName.lowercase()

        return when {
            cleanType == "String" || cleanType == "String?" -> {
                when {
                    nameLower.contains("email") -> "\"user@example.com\""
                    nameLower.contains("phone") || nameLower.contains("number") -> "\"+1-555-0123\""
                    nameLower.contains("url") || nameLower.contains("link") -> "\"https://example.com\""
                    nameLower.contains("password") -> "\"••••••••\""
                    nameLower.contains("name") || nameLower.contains("title") -> "\"Sample\""
                    nameLower.contains("description") || nameLower.contains("bio") -> "\"Sample description\""
                    nameLower.contains("date") || nameLower.contains("time") -> "\"2026-06-29\""
                    nameLower.contains("status") -> "\"active\""
                    nameLower.contains("address") -> "\"123 Main St\""
                    nameLower.contains("image") || nameLower.contains("avatar") -> "\"https://via.placeholder.com/150\""
                    nameLower.contains("color") || nameLower.contains("hex") -> "\"#6200EE\""
                    nameLower.contains("id") || nameLower.contains("key") -> "\"sample-id-001\""
                    nameLower.contains("placeholder") -> "\"Enter text\""
                    nameLower.contains("label") || nameLower.contains("hint") -> "\"Label\""
                    else -> "\"Sample\""
                }
            }
            cleanType == "int" || cleanType == "int?" -> {
                when {
                    nameLower.contains("count") || nameLower.contains("total") || nameLower.contains("length") -> "0"
                    nameLower.contains("age") -> "25"
                    nameLower.contains("year") -> "2026"
                    nameLower.contains("index") || nameLower.contains("position") -> "0"
                    nameLower.contains("limit") -> "10"
                    nameLower.contains("page") -> "1"
                    nameLower.contains("rating") -> "4"
                    nameLower.contains("step") -> "1"
                    nameLower.contains("minutes") || nameLower.contains("hours") || nameLower.contains("seconds") -> "0"
                    else -> "0"
                }
            }
            cleanType == "double" || cleanType == "double?" -> {
                when {
                    nameLower.contains("price") || nameLower.contains("cost") || nameLower.contains("fee") -> "12.99"
                    nameLower.contains("rating") -> "4.5"
                    nameLower.contains("scale") || nameLower.contains("factor") -> "1.0"
                    nameLower.contains("opacity") || nameLower.contains("alpha") -> "1.0"
                    nameLower.contains("width") || nameLower.contains("height") -> "100.0"
                    nameLower.contains("size") || nameLower.contains("fontsize") || nameLower.contains("font_size") -> "14.0"
                    nameLower.contains("margin") || nameLower.contains("padding") || nameLower.contains("radius") -> "8.0"
                    nameLower.contains("weight") -> "0.5"
                    else -> "0.0"
                }
            }
            cleanType == "bool" || cleanType == "bool?" -> {
                when {
                    nameLower.contains("isenabled") || nameLower.contains("is_active") || nameLower.contains("isenable") -> "true"
                    nameLower.contains("isvisible") || nameLower.contains("is_visible") || nameLower.contains("isvisible") -> "true"
                    nameLower.contains("isloading") || nameLower.contains("is_loading") || nameLower.contains("isloading") -> "false"
                    nameLower.contains("readonly") || nameLower.contains("read_only") -> "false"
                    nameLower.contains("required") || nameLower.contains("isrequired") -> "true"
                    nameLower.contains("selected") || nameLower.contains("isselected") -> "false"
                    nameLower.contains("show") || nameLower.contains("hideshow") -> "true"
                    else -> "false"
                }
            }
            cleanType == "Color" || cleanType == "Color?" -> "Colors.blue"
            cleanType == "IconData" || cleanType == "IconData?" -> "Icons.star"
            cleanType == "Alignment" || cleanType == "Alignment?" -> "Alignment.center"
            cleanType == "EdgeInsets" || cleanType == "EdgeInsets?" -> "EdgeInsets.all(8.0)"
            cleanType == "BorderRadius" || cleanType == "BorderRadius?" -> "BorderRadius.circular(8.0)"
            cleanType == "TextStyle" || cleanType == "TextStyle?" -> "const TextStyle()"
            cleanType == "BoxDecoration" || cleanType == "BoxDecoration?" -> "BoxDecoration()"
            cleanType == "TextEditingController" || cleanType == "TextEditingController?" -> "TextEditingController(text: \"Sample text\")"
            cleanType == "ScrollController" || cleanType == "ScrollController?" -> "ScrollController()"
            cleanType == "FocusNode" || cleanType == "FocusNode?" -> "FocusNode()"
            cleanType == "PageController" || cleanType == "PageController?" -> "PageController()"
            cleanType == "Duration" || cleanType == "Duration?" -> "const Duration(milliseconds: 300)"
            cleanType == "Size" || cleanType == "Size?" -> "const Size(100, 100)"
            cleanType == "DateTime" || cleanType == "DateTime?" -> "DateTime.now()"
            cleanType == "Function" || cleanType.startsWith("void Function") -> "() {}"
            cleanType.startsWith("VoidCallback") -> "() {}"
            cleanType.startsWith("ValueChanged<") -> "(value) {}"
            cleanType.startsWith("GestureTapCallback") -> "() {}"
            cleanType == "Key" || cleanType == "Key?" -> "null"
            cleanType == "Widget" || cleanType == "Widget?" -> "const SizedBox.shrink()"
            cleanType.startsWith("List<") -> "const []"
            cleanType.startsWith("Map<") -> "const {}"
            cleanType.startsWith("Set<") -> "const {}"
            cleanType == "dynamic" || cleanType == "Object?" || cleanType == "Object" -> null
            type.endsWith("?") -> "null"
            else -> null
        }
    }

    fun sampleInstanceForType(type: String): String {
        return forType(type) ?: "/* ${type}: provide value */"
    }
}
