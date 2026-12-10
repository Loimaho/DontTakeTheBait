package com.tsitson.dontbait.domain

import com.tsitson.dontbait.data.content.Span
import com.tsitson.dontbait.data.content.Tactic

/**
 * Проверка настоящего сообщения, присланного через «Поделиться».
 * Это простые правила, а не ИИ: ищем те же приёмы, что и в сменах, и сверяем ссылки со справкой.
 */
object Checker {

    data class Report(val spans: List<Span>, val tactics: List<Tactic>, val level: Int) {
        val title get() = when (level) {
            0 -> "Явных признаков нет"
            1 -> "Есть подозрительные места"
            else -> "Очень похоже на мошенников"
        }
    }

    private val L = "[\\p{L}\\p{N}]*"

    private val words: List<Pair<Tactic, List<String>>> = listOf(
        Tactic.CODE to listOf("код", "cvv", "cvc", "парол", "пин-код"),
        Tactic.URGENCY to listOf("срочн", "немедленн", "в течение", "сегодня до", "последн", "осталось"),
        Tactic.FEAR to listOf("заблокир", "арест", "задолжен", "уголовн", "штраф", "взлом", "списан"),
        Tactic.GREED to listOf("выигр", "приз", "выплат", "бесплатн", "доход", "заработ", "бонус", "компенсац"),
        Tactic.PREPAY to listOf("оплатит", "предоплат", "депозит", "комисси", "страховк", "переведит", "скинь"),
        Tactic.SECRECY to listOf("никому не", "не говори", "не сообщайте родн"),
        Tactic.REMOTE to listOf("anydesk", "rustdesk", "teamviewer", "установит", "демонстрац"),
        Tactic.AUTHORITY to listOf("служба безопасности", "службы безопасности", "полици", "следовател", "нацбанк", "кнб", "прокурат"),
        Tactic.PITY to listOf("попал в", "авари", "больниц", "новый номер", "помоги"),
    )

    /**
     * Настоящие адреса для проверки сообщений из жизни. В игре другая справка, бэйпортская,
     * а здесь нужны сайты, которые реально встречаются в Казахстане.
     */
    private val official = listOf(
        "egov.kz", "gov.kz", "post.kz", "kaspi.kz", "halykbank.kz", "homebank.kz", "jusan.kz", "bcc.kz",
        "forte.kz", "freedombank.kz", "bereke.kz", "otbasybank.kz", "nationalbank.kz", "olx.kz", "kolesa.kz", "krisha.kz",
    )

    private val domainRe = Regex("""(?i)\b(?:https?://)?((?:[a-z0-9-]+\.)+[a-z]{2,})(?:/[^\s]*)?""")

    fun analyze(text: String): Report {
        data class Hit(val range: IntRange, val tactic: Tactic, val why: String)
        val hits = mutableListOf<Hit>()

        for (m in domainRe.findAll(text)) {
            val host = m.groupValues[1].lowercase()
            if (official.any { host == it || host.endsWith(".$it") }) continue
            val lookalike = official.firstOrNull { site -> site.substringBefore('.').let { it.length > 3 && host.contains(it) } }
            hits += if (lookalike != null) Hit(m.range, Tactic.MISMATCH, "Похоже на $lookalike, но это другой адрес: $host")
            else Hit(m.range, Tactic.LINK, "Ссылка ведёт на $host. Открывайте сайты сами, а не по ссылке из сообщения")
        }
        for ((tactic, stems) in words) for (stem in stems) {
            Regex("(?i)$L${Regex.escape(stem)}$L").findAll(text).forEach { hits += Hit(it.range, tactic, tactic.hint) }
        }

        // убираем пересечения: побеждает то, что нашлось раньше в списке (ссылки важнее слов)
        val chosen = mutableListOf<Hit>()
        for (h in hits) if (chosen.none { it.range.first <= h.range.last && h.range.first <= it.range.last }) chosen += h
        chosen.sortBy { it.range.first }

        val spans = mutableListOf<Span>()
        var pos = 0
        for (h in chosen) {
            if (h.range.first > pos) spans += Span(text.substring(pos, h.range.first))
            spans += Span(text.substring(h.range), h.tactic, h.why)
            pos = h.range.last + 1
        }
        if (pos < text.length) spans += Span(text.substring(pos))

        val tactics = chosen.map { it.tactic }.distinct()
        val strong = tactics.any { it == Tactic.CODE || it == Tactic.MISMATCH || it == Tactic.REMOTE }
        val level = when {
            tactics.isEmpty() -> 0
            tactics.size >= 3 || (strong && tactics.size >= 2) -> 2
            else -> 1
        }
        return Report(spans, tactics, level)
    }
}
