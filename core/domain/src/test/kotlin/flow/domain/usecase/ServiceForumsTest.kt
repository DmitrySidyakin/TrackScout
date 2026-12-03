package flow.domain.usecase

import flow.models.forum.isServiceForum
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceForumsTest {
    @Test
    fun `talk sections are service ones`() {
        listOf(
            "Ищу / Предлагаю (Авторское кино)",
            "Ищу (Наше кино) + Тематические ссылки",
            "Поговорим об арт-хаусе",
            "Обсуждение сериалов",
            "Для общения пользователей",
            "Кино, Видео и TV - помощь по разделу",
            "Предложения по улучшению категории \"Кино, Видео и ТВ\"",
            "-= Правила, инструкции, FAQ'и =-",
            "Архив (Вопросы по форуму и трекеру)",
            "Флудилка [18+]",
        ).forEach { assertTrue(it, isServiceForum(it)) }
    }

    @Test
    fun `release sections are not`() {
        listOf(
            "Арт-хаус и авторское кино",
            "Короткий метр (Арт-хаус и авторское кино)",
            "Архив (Авторское кино)",
            "Фильмографии (Авторское кино)",
            "Наше кино",
            "Документальные фильмы (Арт-хаус и авторское кино)",
            "Тематические коллекции (подборки)",
            "Рок, Панк, Альтернатива",
        ).forEach { assertFalse(it, isServiceForum(it)) }
    }
}
