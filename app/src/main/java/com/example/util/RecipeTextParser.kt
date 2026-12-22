package com.example.util

import com.example.model.RecipeIngredient

object RecipeTextParser {

    private val unicodeFractions = mapOf(
        '¼' to 0.25,
        '½' to 0.5,
        '¾' to 0.75,
        '⅐' to 1.0 / 7.0,
        '⅑' to 1.0 / 9.0,
        '⅒' to 0.1,
        '⅓' to 1.0 / 3.0,
        '⅔' to 2.0 / 3.0,
        '⅕' to 0.2,
        '⅖' to 0.4,
        '⅗' to 0.6,
        '⅘' to 0.8,
        '⅙' to 1.0 / 6.0,
        '⅚' to 5.0 / 6.0,
        '⅛' to 0.125,
        '⅜' to 0.375,
        '⅝' to 0.625,
        '⅞' to 0.875
    )

    private val knownUnits = listOf(
        "fluid ounces",
        "fluid ounce",
        "tablespoons",
        "tablespoon",
        "teaspoons",
        "teaspoon",
        "milliliters",
        "milliliter",
        "millilitres",
        "millilitre",
        "kilograms",
        "kilogram",
        "packages",
        "package",
        "fl. oz.",
        "fl. oz",
        "fl oz",
        "ounces",
        "ounce",
        "pounds",
        "pound",
        "quarts",
        "quart",
        "gallons",
        "gallon",
        "liters",
        "liter",
        "litres",
        "litre",
        "grams",
        "gram",
        "pints",
        "pint",
        "cloves",
        "clove",
        "slices",
        "slice",
        "pieces",
        "piece",
        "pinches",
        "pinch",
        "dashes",
        "dash",
        "bunches",
        "bunch",
        "sprigs",
        "sprig",
        "fillets",
        "fillet",
        "sticks",
        "stick",
        "stalks",
        "stalk",
        "heads",
        "head",
        "drops",
        "drop",
        "sheets",
        "sheet",
        "boxes",
        "box",
        "cans",
        "can",
        "bags",
        "bag",
        "jars",
        "jar",
        "cups",
        "cup",
        "tbsp",
        "tbs",
        "tsp",
        "lbs",
        "lb",
        "oz",
        "kg",
        "mg",
        "ml",
        "qt",
        "pt",
        "gal",
        "pkg",
        "g",
        "l"
    )

    private val bulletPrefixRegex = Regex("""^(?:[-*•–—]\s*|\[\s*[xX]?\s*\]\s*)""")
    private val stepPrefixRegex = Regex("""^(?:step\s+\d+\s*[-:.)]\s*|\d+\s*[.):]\s*|[-*•–—]\s*)""", RegexOption.IGNORE_CASE)
    private val sectionHeaderRegex = Regex("""^\[([^\]\r\n]+)\]$""")
    private val fractionCharPattern = unicodeFractions.keys.joinToString("")
    private val leadingQtyRegex = Regex(
        """^(\d+\s+\d+\s*/\s*\d+|\d+\s*[$fractionCharPattern]|\d+\s*/\s*\d+|[$fractionCharPattern]|\d+(?:\.\d+)?|\.\d+)(?:\s*(?:[-–—]|to)\s*(?:\d+\s*/\s*\d+|[$fractionCharPattern]|\d+(?:\.\d+)?))?\s*""",
        RegexOption.IGNORE_CASE
    )
    private val unitPattern = knownUnits
        .sortedByDescending { it.length }
        .joinToString("|") { unit ->
            unit.replace(".", "\\.").replace(" ", "\\s+")
        }
    private val leadingUnitRegex = Regex("""^($unitPattern)\.?(?=\s+|$)""", RegexOption.IGNORE_CASE)

    /**
     * Extracts the title from a bracketed section line such as "[Wet]", "[Dry]",
     * "[Filling]", or "[Pie Crust]". Ignores empty brackets or checkbox tokens ("[ ]", "[x]").
     */
    fun extractSectionTitle(rawLine: String): String? {
        val trimmed = rawLine.trim()
        val match = sectionHeaderRegex.matchEntire(trimmed) ?: return null
        val inner = match.groupValues[1].trim()
        if (inner.isEmpty() || inner.equals("x", ignoreCase = true)) return null
        return inner
    }

    fun isSectionHeader(ingredient: RecipeIngredient): Boolean {
        return ingredient.quantity == 0.0 &&
            ingredient.unit.isBlank() &&
            ingredient.note.isBlank() &&
            extractSectionTitle(ingredient.name) != null
    }

    fun parseIngredients(rawText: String): List<RecipeIngredient> {
        return rawText
            .lineSequence()
            .map { it.trim().replace(bulletPrefixRegex, "").trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { parseIngredientLine(it) }
            .toList()
    }

    fun formatIngredients(ingredients: List<RecipeIngredient>): String {
        return ingredients
            .filter { it.name.isNotBlank() }
            .joinToString("\n") { ing ->
                val sectionTitle = if (isSectionHeader(ing)) extractSectionTitle(ing.name) else null
                if (sectionTitle != null) {
                    "[$sectionTitle]"
                } else {
                    val qty = if (ing.quantity > 0.0) IngredientScaler.formatQuantity(ing.quantity) else ""
                    val mainPart = listOf(qty, ing.unit.trim(), ing.name.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    if (ing.note.isNotBlank()) "$mainPart, ${ing.note.trim()}" else mainPart
                }
            }
    }

    fun parseDirections(rawText: String): List<String> {
        return rawText
            .lineSequence()
            .map { it.trim().replace(stepPrefixRegex, "").trim() }
            .filter { it.isNotBlank() }
            .map { line ->
                val sectionTitle = extractSectionTitle(line)
                if (sectionTitle != null) "[$sectionTitle]" else line
            }
            .toList()
    }

    fun formatDirections(directions: List<String>): String {
        return directions
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    private fun parseIngredientLine(line: String): RecipeIngredient? {
        if (line.isBlank()) return null

        val sectionTitle = extractSectionTitle(line)
        if (sectionTitle != null) {
            return RecipeIngredient(
                quantity = 0.0,
                unit = "",
                name = "[$sectionTitle]",
                note = ""
            )
        }

        val qtyMatch = leadingQtyRegex.find(line)
        val quantity = if (qtyMatch != null) {
            parseQuantityToken(qtyMatch.groupValues[1])
        } else {
            0.0
        }

        val afterQty = if (qtyMatch != null) line.substring(qtyMatch.range.last + 1).trim() else line

        val unitMatch = if (qtyMatch != null) leadingUnitRegex.find(afterQty) else null
        val unit = unitMatch?.groupValues?.get(1)?.trim().orEmpty()
        val afterUnit = if (unitMatch != null) {
            afterQty.substring(unitMatch.range.last + 1).trim().removePrefix("of ").trim()
        } else {
            afterQty
        }

        if (afterUnit.isBlank()) {
            return RecipeIngredient(
                quantity = 0.0,
                unit = "",
                name = line,
                note = ""
            )
        }

        val commaIndex = afterUnit.indexOf(',')
        val name: String
        val note: String
        if (commaIndex > 0) {
            name = afterUnit.substring(0, commaIndex).trim()
            note = afterUnit.substring(commaIndex + 1).trim()
        } else {
            name = afterUnit
            note = ""
        }

        return RecipeIngredient(
            quantity = quantity.coerceAtLeast(0.0),
            unit = unit,
            name = name,
            note = note
        )
    }

    private fun parseQuantityToken(raw: String): Double {
        val token = raw.trim()
        if (token.isEmpty()) return 0.0

        // Mixed ASCII fraction e.g. "1 1/2"
        val mixedAscii = Regex("""^(\d+)\s+(\d+)\s*/\s*(\d+)$""").matchEntire(token)
        if (mixedAscii != null) {
            val whole = mixedAscii.groupValues[1].toDoubleOrNull() ?: 0.0
            val num = mixedAscii.groupValues[2].toDoubleOrNull() ?: 0.0
            val den = mixedAscii.groupValues[3].toDoubleOrNull() ?: 1.0
            return if (den > 0.0) whole + (num / den) else whole
        }

        // Mixed Unicode fraction e.g. "1½" or "1 ½"
        val lastChar = token.last()
        val unicodeValue = unicodeFractions[lastChar]
        if (unicodeValue != null) {
            val prefix = token.dropLast(1).trim()
            return if (prefix.isEmpty()) {
                unicodeValue
            } else {
                (prefix.toDoubleOrNull() ?: 0.0) + unicodeValue
            }
        }

        // Simple ASCII fraction e.g. "1/2"
        val simpleFraction = Regex("""^(\d+)\s*/\s*(\d+)$""").matchEntire(token)
        if (simpleFraction != null) {
            val num = simpleFraction.groupValues[1].toDoubleOrNull() ?: 0.0
            val den = simpleFraction.groupValues[2].toDoubleOrNull() ?: 1.0
            return if (den > 0.0) num / den else 0.0
        }

        return token.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }
}
