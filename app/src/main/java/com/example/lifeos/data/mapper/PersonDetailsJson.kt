package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.PersonSpecialDay
import com.example.lifeos.domain.model.PersonSpecialDayKind
import com.example.lifeos.domain.model.PrivateGiftIdea
import java.time.MonthDay
import org.json.JSONArray
import org.json.JSONObject

internal object PersonDetailsJson {
    fun encodeDays(days: List<PersonSpecialDay>): JSONArray = JSONArray().apply {
        days.forEach { day ->
            put(JSONObject()
                .put("kind", day.kind.name)
                .put("monthDay", day.monthDay.toString())
                .put("year", day.year)
                .put("label", day.label))
        }
    }

    fun decodeDays(array: JSONArray?): List<PersonSpecialDay> = decode(array) {
        PersonSpecialDay(
            kind = PersonSpecialDayKind.valueOf(it.getString("kind")),
            monthDay = MonthDay.parse(it.getString("monthDay")),
            year = if (it.isNull("year")) null else it.getInt("year"),
            label = it.opt("label") as? String,
        )
    }

    fun encodeGifts(gifts: List<PrivateGiftIdea>): JSONArray = JSONArray().apply {
        gifts.forEach { gift ->
            put(JSONObject()
                .put("title", gift.title)
                .put("budget", gift.budget?.toPlainString())
                .put("purchased", gift.purchased))
        }
    }

    fun decodeGifts(array: JSONArray?): List<PrivateGiftIdea> = decode(array) {
        PrivateGiftIdea(
            title = it.getString("title"),
            budget = if (it.isNull("budget")) null else it.getString("budget").toBigDecimal(),
            purchased = it.optBoolean("purchased"),
        )
    }

    private fun <T> decode(array: JSONArray?, read: (JSONObject) -> T): List<T> =
        (0 until (array?.length() ?: 0)).mapNotNull { index ->
            array?.optJSONObject(index)?.let { runCatching { read(it) }.getOrNull() }
        }
}
