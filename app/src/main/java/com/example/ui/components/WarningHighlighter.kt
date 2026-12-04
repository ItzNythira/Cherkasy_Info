package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

object WarningHighlighter {

    private val CRITICAL_REGEX = Regex(
        "(?<![а-яіїєґa-z])(" +
            "черкас[а-яіїєґ]*|" +
            "уман[а-яіїєґ]*|" +
            "сміл[а-яіїєґ]*|" +
            "канів[а-яіїєґ]*|" +
            "золотонош[а-яіїєґ]*|" +
            "ракет[а-яіїєґ]*|" +
            "балістик[а-яіїєґ]*|" +
            "вибух[а-яіїєґ]*" +
            ")(?![а-яіїєґa-z])",
        RegexOption.IGNORE_CASE
    )

    private val AIR_THREAT_REGEX = Regex(
        "(?<![а-яіїєґa-z])(" +
            "бпла|" +
            "шахед[а-яіїєґ]*|" +
            "дрон[а-яіїєґ]*|" +
            "загроз[а-яіїєґ]*|" +
            "ппо|" +
            "курс[а-яіїєґ]*" +
            ")(?![а-яіїєґa-z])",
        RegexOption.IGNORE_CASE
    )

    private val ALL_CLEAR_REGEX = Regex(
        "(?<![а-яіїєґa-z])(" +
            "відб(ій|ою)|" +
            "чисто|" +
            "green|" +
            "дорозвідк[а-яіїєґ]*" +
            ")(?![а-яіїєґa-z])",
        RegexOption.IGNORE_CASE
    )

    // SITREP highlighting patterns for Alerts.in.ua active.md
    private val SITREP_CHERKASY_LOCATIONS_REGEX = Regex(
        "(?<![а-яіїєґa-z])(" +
            "черкаськ[а-яіїєґ]*|" +
            "черкаси|" +
            "уман[а-яіїєґ]*|" +
            "сміл[а-яіїєґ]*|" +
            "канів[а-яіїєґ]*|" +
            "золотонош[а-яіїєґ]*|" +
            "тальн[а-яіїєґ]*|" +
            "звенигород[а-яіїєґ]*|" +
            "шпол[а-яіїєґ]*|" +
            "cherkas[a-z]*|" +
            "uman[a-z]*|" +
            "smila|" +
            "kaniv|" +
            "zolotonosh[a-z]*|" +
            "talne|" +
            "zvenyhorod[a-z]*|" +
            "shpola" +
            ")(?![а-яіїєґa-z])",
        RegexOption.IGNORE_CASE
    )

    private val SITREP_SEVERE_THREAT_REGEX = Regex(
        "(?<![а-яіїєґa-z])(" +
            "ракет[а-яіїєґ]*|" +
            "балістик[а-яіїєґ]*|" +
            "пуск[а-яіїєґ]*|" +
            "каб(и|ів|ами)?|" +
            "вибух[а-яіїєґ]*|" +
            "red" +
            ")(?![а-яіїєґa-z])",
        RegexOption.IGNORE_CASE
    )

    private val SITREP_AMBER_THREAT_REGEX = Regex(
        "(?<![а-яіїєґa-z])(" +
            "бпла|" +
            "шахед[а-яіїєґ]*|" +
            "дрон[а-яіїєґ]*|" +
            "yellow" +
            ")(?![а-яіїєґa-z])",
        RegexOption.IGNORE_CASE
    )

    fun buildHighlightedText(
        text: String,
        criticalColor: Color,
        airThreatColor: Color,
        clearColor: Color
    ): AnnotatedString {
        return buildAnnotatedString {
            append(text)
            CRITICAL_REGEX.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(color = criticalColor, fontWeight = FontWeight.Bold),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
            AIR_THREAT_REGEX.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(color = airThreatColor, fontWeight = FontWeight.Bold),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
            ALL_CLEAR_REGEX.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(color = clearColor, fontWeight = FontWeight.Bold),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
        }
    }

    fun buildSitrepHighlightedText(
        text: String,
        locationColor: Color,
        severeThreatColor: Color,
        amberThreatColor: Color,
        clearColor: Color
    ): AnnotatedString {
        return buildAnnotatedString {
            append(text)
            SITREP_CHERKASY_LOCATIONS_REGEX.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(color = locationColor, fontWeight = FontWeight.Bold),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
            SITREP_SEVERE_THREAT_REGEX.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(color = severeThreatColor, fontWeight = FontWeight.Bold),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
            SITREP_AMBER_THREAT_REGEX.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(color = amberThreatColor, fontWeight = FontWeight.Bold),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
            ALL_CLEAR_REGEX.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(color = clearColor, fontWeight = FontWeight.Bold),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
        }
    }
}
