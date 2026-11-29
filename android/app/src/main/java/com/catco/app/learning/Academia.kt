package com.catco.app.learning

data class LessonWord(
    val word: String,
    val ipa: String,
    val translation: String,
    val example: String,
    val exampleTranslation: String,
)

data class UnitLesson(val id: String, val title: String, val english: String, val words: List<LessonWord>)

object Academia {
    val lessons = listOf(
        UnitLesson("classroom", "В классе", "In the classroom", listOf(
            LessonWord("blackboard", "/ˈblæk.bɔːd/", "классная доска", "Write it on the blackboard.", "Напиши это на доске."),
            LessonWord("ruler", "/ˈruː.lə/", "линейка", "I need a ruler.", "Мне нужна линейка."),
            LessonWord("pencil", "/ˈpen.səl/", "карандаш", "This pencil is blue.", "Этот карандаш синий."),
            LessonWord("notebook", "/ˈnəʊt.bʊk/", "тетрадь", "Open your notebook.", "Открой тетрадь."),
        )),
        UnitLesson("home", "Дома", "At home", listOf(
            LessonWord("window", "/ˈwɪn.dəʊ/", "окно", "Please open the window.", "Пожалуйста, открой окно."),
            LessonWord("cupboard", "/ˈkʌb.əd/", "шкаф", "The cups are in the cupboard.", "Чашки в шкафу."),
            LessonWord("shelf", "/ʃelf/", "полка", "The book is on the shelf.", "Книга на полке."),
            LessonWord("kettle", "/ˈket.əl/", "чайник", "Put the kettle on.", "Поставь чайник."),
        )),
        UnitLesson("travel", "В дороге", "On the move", listOf(
            LessonWord("ticket", "/ˈtɪk.ɪt/", "билет", "I have a train ticket.", "У меня есть билет на поезд."),
            LessonWord("station", "/ˈsteɪ.ʃən/", "станция", "Where is the station?", "Где станция?"),
            LessonWord("bridge", "/brɪdʒ/", "мост", "We walked across the bridge.", "Мы прошли по мосту."),
            LessonWord("journey", "/ˈdʒɜː.ni/", "поездка", "Have a good journey.", "Удачной поездки."),
        )),
    )

    val grammar = listOf(
        task("plural-mouse", Skill.PLURAL, "one mouse → two …", "mice", listOf("mouses", "mouse")),
        task("plural-child", Skill.PLURAL, "one child → two …", "children", listOf("childs", "childrens")),
        task("plural-shelf", Skill.PLURAL, "one shelf → three …", "shelves", listOf("shelfs", "shelf")),
        task("past-go", Skill.IRREGULAR, "Today I go. Yesterday I …", "went", listOf("goed", "gone")),
        task("past-write", Skill.IRREGULAR, "Today I write. Yesterday I …", "wrote", listOf("written", "writed")),
        task("past-take", Skill.IRREGULAR, "Today I take it. Yesterday I … it.", "took", listOf("taken", "taked")),
        task("phrasal-look", Skill.PHRASAL, "I look … my little brother. (присматриваю)", "after", listOf("up", "at")),
        task("phrasal-put", Skill.PHRASAL, "Please put … your coat. (надень)", "on", listOf("out", "off")),
        task("phrasal-turn", Skill.PHRASAL, "Turn … the light. (выключи)", "off", listOf("up", "into")),
    )
    val relations = listOf(
        task("antonym-cold", Skill.RELATIONS, "Антоним к cold", "warm", listOf("cool", "snowy"), "Opposite of cold"),
        task("synonym-quick", Skill.RELATIONS, "Синоним к quick", "fast", listOf("late", "quiet"), "Synonym of quick"),
        task("antonym-empty", Skill.RELATIONS, "Антоним к empty", "full", listOf("clear", "soft"), "Opposite of empty"),
        task("synonym-small", Skill.RELATIONS, "Синоним к small", "little", listOf("long", "heavy"), "Synonym of small"),
    )
    val sentences = listOf(
        sentence("cat-chair", "Кот спит на стуле.", listOf("The cat", "is sleeping", "on the chair")),
        sentence("bookshelf", "Книга на полке.", listOf("The book", "is", "on the shelf")),
        sentence("blue-pencil", "Этот карандаш синий.", listOf("This pencil", "is", "blue")),
        sentence("three-cups", "В шкафу три чашки.", listOf("There are", "three cups", "in the cupboard")),
    )

    val content: List<Question> = lessons.flatMap { lesson ->
        lesson.words.flatMapIndexed { index, entry ->
            val word = Word("academy:${lesson.id}-${entry.word}:word", entry.word, entry.ipa, listOf(entry.translation))
            val alternatives = lesson.words.filter { it != entry }.map { it.translation }
            listOf(
                Question(word, Skill.LESSON_RECALL, overridePrompt = entry.translation, expected = entry.word,
                    topic = lesson.id, audio = "${lesson.id}_${index}_word"),
                Question(word, Skill.LISTENING, alternatives + entry.translation, overridePrompt = "",
                    expected = entry.translation, topic = lesson.id, audio = "${lesson.id}_${index}_word"),
                Question(word, Skill.DICTATION, overridePrompt = "", expected = entry.example,
                    topic = lesson.id, audio = "${lesson.id}_${index}_sentence"),
            )
        }
    } + grammar + relations + sentences

    fun forLesson(lesson: UnitLesson, skill: Skill) = content.filter { it.topic == lesson.id && it.skill == skill }

    fun fresh(question: Question) = question.copy(
        id = java.util.UUID.randomUUID().toString(),
        choices = question.choices.shuffled(),
    )

    private fun task(id: String, skill: Skill, prompt: String, answer: String, distractors: List<String>,
        englishPrompt: String = prompt) = Question(
        Word("academy:$id:item", answer, "", listOf(answer)), skill, distractors + answer,
        overridePrompt = prompt, expected = answer, englishPrompt = englishPrompt, topic = "language",
    )

    private fun sentence(id: String, translation: String, tiles: List<String>) = Question(
        Word("academy:$id:item", tiles.joinToString(" "), "", listOf(translation)), Skill.SENTENCE,
        overridePrompt = translation, expected = tiles.joinToString(" "), tiles = tiles, topic = "language",
    )
}
