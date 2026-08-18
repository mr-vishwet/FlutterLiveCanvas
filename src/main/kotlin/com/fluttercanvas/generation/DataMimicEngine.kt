package com.fluttercanvas.generation

object DataMimicEngine {

    private val firstNames = listOf(
        "Alice", "Bob", "Charlie", "Diana", "Eve", "Frank", "Grace",
        "Hank", "Ivy", "Jack", "Kate", "Leo", "Mia", "Noah",
        "Olivia", "Paul", "Quinn", "Rosa", "Sam", "Tina",
    )

    private val lastNames = listOf(
        "Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia",
        "Miller", "Davis", "Rodriguez", "Martinez", "Hernandez",
        "Lopez", "Gonzalez", "Wilson", "Anderson", "Thomas", "Taylor",
    )

    private val companies = listOf(
        "Acme Corp", "Globex", "Initech", "Hooli", "Stark Industries",
        "Wayne Enterprises", "Umbrella Corp", "Cyberdyne",
        "Massive Dynamic", "Wonka Industries",
    )

    private val productNames = listOf(
        "Widget Pro", "Cloud Sync", "Data Flow", "Smart Hub",
        "Velocity Engine", "Pulse Monitor", "Canvas Studio",
        "Nexus Platform", "Apex Analytics", "Core Connect",
    )

    private val emailDomains = listOf(
        "example.com", "mail.com", "test.org", "demo.io", "sample.net",
    )

    private val statuses = listOf("active", "pending", "completed", "failed", "in_progress")
    private val categories = listOf("General", "Work", "Personal", "Urgent", "Finance", "Health")
    private val cities = listOf("New York", "London", "Tokyo", "Berlin", "Mumbai", "Sydney", "Toronto")

    fun generateValue(fieldName: String, index: Int = 0): String {
        val nameLower = fieldName.lowercase()

        return when {
            nameLower.contains("name") && (nameLower.contains("first") || nameLower.contains("fname")) ->
                "\"${firstNames[index % firstNames.size]}\""
            nameLower.contains("name") && (nameLower.contains("last") || nameLower.contains("lname") || nameLower.contains("surname")) ->
                "\"${lastNames[index % lastNames.size]}\""
            nameLower.contains("name") || nameLower.contains("title") || nameLower.contains("subject") ->
                "\"${firstNames[index % firstNames.size]} ${lastNames[index % lastNames.size]}\""
            nameLower.contains("email") || nameLower.contains("mail") -> {
                val name = firstNames[index % firstNames.size].lowercase()
                val domain = emailDomains[index % emailDomains.size]
                "\"$name@$domain\""
            }
            nameLower.contains("phone") || nameLower.contains("mobile") || nameLower.contains("tel") ->
                "\"+1-555-${String.format("%04d", index * 123 % 10000)}\""
            nameLower.contains("price") || nameLower.contains("cost") || nameLower.contains("amount") ->
                "${String.format("%.2f", 9.99 + index * 3.5)}"
            nameLower.contains("rating") || nameLower.contains("score") ->
                "${String.format("%.1f", 3.0 + (index % 3) * 0.5)}"
            nameLower.contains("count") || nameLower.contains("total") || nameLower.contains("quantity") ->
                "${index + 1}"
            nameLower.contains("description") || nameLower.contains("bio") || nameLower.contains("detail") ->
                "\"Item $index description with sample details\""
            nameLower.contains("status") || nameLower.contains("state") ->
                "\"${statuses[index % statuses.size]}\""
            nameLower.contains("category") || nameLower.contains("type") || nameLower.contains("kind") ->
                "\"${categories[index % categories.size]}\""
            nameLower.contains("city") || nameLower.contains("location") || nameLower.contains("place") ->
                "\"${cities[index % cities.size]}\""
            nameLower.contains("company") || nameLower.contains("organization") || nameLower.contains("org") ->
                "\"${companies[index % companies.size]}\""
            nameLower.contains("product") || nameLower.contains("item") ->
                "\"${productNames[index % productNames.size]}\""
            nameLower.contains("url") || nameLower.contains("link") || nameLower.contains("avatar") || nameLower.contains("image") ->
                "\"https://picsum.photos/seed/${index}/200/200\""
            nameLower.contains("color") -> {
                val colors = listOf("Colors.blue", "Colors.red", "Colors.green", "Colors.orange", "Colors.purple")
                colors[index % colors.size]
            }
            nameLower.contains("icon") -> "Icons.star"
            nameLower.contains("date") || nameLower.contains("created") || nameLower.contains("updated") ->
                "\"2026-06-${String.format("%02d", (index % 30) + 1)}\""
            nameLower.contains("time") -> "\"${String.format("%02d", (index + 9) % 24)}:${String.format("%02d", index * 3 % 60)}\""
            nameLower.contains("enabled") || nameLower.contains("active") || nameLower.contains("visible") -> "true"
            nameLower.contains("loading") || nameLower.contains("error") -> "false"
            nameLower.contains("id") || nameLower.contains("key") -> "\"id_${String.format("%03d", index + 1)}\""
            nameLower.contains("index") || nameLower.contains("position") || nameLower.contains("order") -> "$index"
            else -> "\"Item ${index + 1}\""
        }
    }

    fun generateValueForType(dartType: String, fieldName: String, index: Int = 0): String {
        val cleanType = dartType.trim().removeSuffix("?").trim()

        if (cleanType == "String" || cleanType == "String?") {
            return generateValue(fieldName, index)
        }

        return when {
            cleanType == "int" || cleanType == "int?" -> {
                val textValue = generateValue(fieldName, index)
                textValue.removeSurrounding("\"").toIntOrNull()?.toString() ?: "$index"
            }
            cleanType == "double" || cleanType == "double?" -> {
                val textValue = generateValue(fieldName, index)
                textValue.removeSurrounding("\"").toDoubleOrNull()?.toString() ?: "${index * 1.0}"
            }
            cleanType == "bool" || cleanType == "bool?" -> "true"
            else -> {
                val textValue = generateValue(fieldName, index)
                if (textValue.startsWith("\"") || textValue.startsWith("Colors.") || textValue.startsWith("Icons.")) {
                    textValue
                } else {
                    "\"${textValue.removeSurrounding("\"")}\""
                }
            }
        }
    }

    fun generateItemInstance(className: String, fields: List<Pair<String, String>>, index: Int): String {
        val params = fields.joinToString(",\n      ") { (name, type) ->
            val value = generateValueForType(type, name, index)
            "$name: $value"
        }

        return "$className(\n      $params,\n    )"
    }
}
