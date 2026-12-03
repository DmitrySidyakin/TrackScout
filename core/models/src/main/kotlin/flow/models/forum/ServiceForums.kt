package flow.models.forum

/**
 * Whether a forum section is for talk rather than releases: requests, chat,
 * rules, help, announcements. Rutracker gives most release sections a few of
 * these, e.g. "Ищу / Предлагаю (Авторское кино)" or "Поговорим об арт-хаусе",
 * and a search there only turns up posts, not torrents.
 *
 * Told by the name alone, as the forum map has nothing else; checked against
 * the whole map, where it picks out 78 of about 1600 sections, none with releases.
 */
fun isServiceForum(name: String): Boolean = SERVICE_FORUM.containsMatchIn(name)

private val SERVICE_FORUM = Regex(
    listOf(
        """^поговорим""",
        """^ищу[\s/]""",
        """ищу\s*/\s*предлагаю""",
        """обсужден""",
        """общени""",
        """помощь""",
        """предложени[яй] по улучшению""",
        """правила""",
        """faq""",
        """вопрос""",
        """флудилк""",
        """^заявки""",
        """^анонсы""",
        """объявлени""",
        """^руководство и персонал""",
        """^инструкции""",
    ).joinToString("|"),
    RegexOption.IGNORE_CASE,
)
