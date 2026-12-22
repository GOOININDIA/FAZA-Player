package com.example.music.data

import com.example.music.model.MusicCountry

object MusicCountries {
    const val DEFAULT_COUNTRY_CODE = "IN"

    val all: List<MusicCountry> = listOf(
        MusicCountry("IN", "India", "\uD83C\uDDEE\uD83C\uDDF3"),
        MusicCountry("US", "United States", "\uD83C\uDDFA\uD83C\uDDF8"),
        MusicCountry("GB", "United Kingdom", "\uD83C\uDDEC\uD83C\uDDE7"),
        MusicCountry("BD", "Bangladesh", "\uD83C\uDDE7\uD83C\uDDE9"),
        MusicCountry("PK", "Pakistan", "\uD83C\uDDF5\uD83C\uDDF0"),
        MusicCountry("NP", "Nepal", "\uD83C\uDDF3\uD83C\uDDF5"),
        MusicCountry("LK", "Sri Lanka", "\uD83C\uDDF1\uD83C\uDDF0"),
        MusicCountry("AE", "United Arab Emirates", "\uD83C\uDDE6\uD83C\uDDEA"),
        MusicCountry("SA", "Saudi Arabia", "\uD83C\uDDF8\uD83C\uDDE6"),
        MusicCountry("CA", "Canada", "\uD83C\uDDE8\uD83C\uDDE6"),
        MusicCountry("AU", "Australia", "\uD83C\uDDE6\uD83C\uDDFA"),
        MusicCountry("NZ", "New Zealand", "\uD83C\uDDF3\uD83C\uDDFF"),
        MusicCountry("SG", "Singapore", "\uD83C\uDDF8\uD83C\uDDEC"),
        MusicCountry("MY", "Malaysia", "\uD83C\uDDF2\uD83C\uDDFE"),
        MusicCountry("ID", "Indonesia", "\uD83C\uDDEE\uD83C\uDDE9"),
        MusicCountry("PH", "Philippines", "\uD83C\uDDF5\uD83C\uDDED"),
        MusicCountry("TH", "Thailand", "\uD83C\uDDF9\uD83C\uDDED"),
        MusicCountry("VN", "Vietnam", "\uD83C\uDDFB\uD83C\uDDF3"),
        MusicCountry("JP", "Japan", "\uD83C\uDDEF\uD83C\uDDF5"),
        MusicCountry("KR", "South Korea", "\uD83C\uDDF0\uD83C\uDDF7"),
        MusicCountry("HK", "Hong Kong", "\uD83C\uDDED\uD83C\uDDF0"),
        MusicCountry("TW", "Taiwan", "\uD83C\uDDF9\uD83C\uDDFC"),
        MusicCountry("DE", "Germany", "\uD83C\uDDE9\uD83C\uDDEA"),
        MusicCountry("FR", "France", "\uD83C\uDDEB\uD83C\uDDF7"),
        MusicCountry("ES", "Spain", "\uD83C\uDDEA\uD83C\uDDF8"),
        MusicCountry("IT", "Italy", "\uD83C\uDDEE\uD83C\uDDF9"),
        MusicCountry("NL", "Netherlands", "\uD83C\uDDF3\uD83C\uDDF1"),
        MusicCountry("SE", "Sweden", "\uD83C\uDDF8\uD83C\uDDEA"),
        MusicCountry("NO", "Norway", "\uD83C\uDDF3\uD83C\uDDF4"),
        MusicCountry("PL", "Poland", "\uD83C\uDDF5\uD83C\uDDF1"),
        MusicCountry("PT", "Portugal", "\uD83C\uDDF5\uD83C\uDDF9"),
        MusicCountry("CH", "Switzerland", "\uD83C\uDDE8\uD83C\uDDED"),
        MusicCountry("TR", "Turkey", "\uD83C\uDDF9\uD83C\uDDF7"),
        MusicCountry("EG", "Egypt", "\uD83C\uDDEA\uD83C\uDDEC"),
        MusicCountry("NG", "Nigeria", "\uD83C\uDDF3\uD83C\uDDEC"),
        MusicCountry("ZA", "South Africa", "\uD83C\uDDFF\uD83C\uDDE6"),
        MusicCountry("KE", "Kenya", "\uD83C\uDDF0\uD83C\uDDEA"),
        MusicCountry("BR", "Brazil", "\uD83C\uDDE7\uD83C\uDDF7"),
        MusicCountry("MX", "Mexico", "\uD83C\uDDF2\uD83C\uDDFD"),
        MusicCountry("AR", "Argentina", "\uD83C\uDDE6\uD83C\uDDF7"),
        MusicCountry("CO", "Colombia", "\uD83C\uDDE8\uD83C\uDDF4"),
        MusicCountry("CL", "Chile", "\uD83C\uDDE8\uD83C\uDDF1")
    )

    fun byCode(code: String?): MusicCountry {
        if (code.isNullOrBlank()) return all.first()
        return all.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: all.first()
    }

    fun search(query: String): List<MusicCountry> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return all
        return all.filter { country ->
            country.name.contains(trimmed, ignoreCase = true) ||
                country.code.contains(trimmed, ignoreCase = true)
        }
    }
}
