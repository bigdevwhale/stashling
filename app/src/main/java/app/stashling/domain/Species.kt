package app.stashling.domain

/**
 * A creature that keeps one sort of finds. The first eleven live on the glade from the start, each with its kind
 * (the dragon keeps treasures); the rest are guests who settle when the owner does something worth it,
 * and keep the owner's own collections. Ids match tools/species.py; art is pet_<id>_<0..5>, home is home_<n>.
 */
class Species(
    val id: String,
    val nameRu: String, val nameEn: String,
    val nickRu: String, val nickEn: String,
    /** The kind it keeps by default, or null for the dragon and the guests. */
    val kind: Kind?,
    /** Its home on the glade: a cell of the homes sheet. */
    val home: Int,
    /** What it says when it takes a find. */
    val takesRu: String, val takesEn: String,
) {
    val name get() = tr(nameRu, nameEn)
    val nick get() = tr(nickRu, nickEn)
    val takes get() = tr(takesRu, takesEn)
    /** The Russian nick takes feminine verbs: «Клара принесла». */
    val fem get() = id in FEM
    /** «принёс» / «принесла»: picks the Russian form by the nick's gender. */
    fun v(m: String, f: String) = if (fem) f else m
}

private val FEM = setOf("magpie", "moth", "spider", "hedgehog", "cricket", "squirrel", "frog", "snail", "bat", "salamander", "turtle")

object Zoo {
    val all = listOf(
        Species("worm", "Книжный червь", "Bookworm", "Тит", "Tibbs", Kind.ARTICLE, 0, "свернул в свиток", "rolled it into a scroll"),
        Species("owl", "Филин-видец", "Seer owl", "Ухтыш", "Hootle", Kind.VIDEO, 2, "запер в кристалл", "sealed it in a crystal"),
        Species("hedgehog", "Ёж-кашевар", "Hedgehog cook", "Фырка", "Bramble", Kind.RECIPE, 7, "закатала в банку", "put it up in a jar"),
        Species("fox", "Лис-странник", "Wandering fox", "Рыжик", "Rusty", Kind.PLACE, 1, "отметил на карте", "marked it on a map"),
        Species("magpie", "Сорока", "Magpie", "Клара", "Clara", Kind.PRODUCT, 4, "унесла в гнездо", "took it to her nest"),
        Species("cricket", "Сверчок-музыкант", "Cricket fiddler", "Трель", "Trill", Kind.MUSIC, 5, "повесила колокольчиком", "hung it up as a bell"),
        Species("mouse", "Мышь-библиотекарь", "Mouse librarian", "Пыш", "Pip", Kind.BOOK, 6, "поставил на полку", "shelved it"),
        Species("mole", "Крот-мастер", "Mole tinker", "Бур", "Tink", Kind.TOOL, 9, "убрал в ящик", "put it in the toolbox"),
        Species("moth", "Мотылёк", "Moth", "Вея", "Wisp", Kind.IMAGE, 3, "вставила в витраж", "set it in the glass"),
        Species("spider", "Паучок-ткач", "Spider weaver", "Нитка", "Tilly", Kind.NOTE, 8, "вплела в паутину", "wove it into her web"),
        Species("dragon", "Дракончик", "Little dragon", "Злат", "Goldie", null, 10, "положил на золото", "laid it on his gold"),

        Species("squirrel", "Белка", "Squirrel", "Шишка", "Hazel", null, 11, "спрятала в дупло", "hid it in her hollow"),
        Species("raven", "Ворон", "Raven", "Карл", "Corvin", null, 2, "запомнил", "kept it in mind"),
        Species("frog", "Лягушка", "Frog", "Кваша", "Puddle", null, 10, "утащила к пруду", "took it to the pond"),
        Species("badger", "Барсук", "Badger", "Борода", "Brock", null, 11, "разложил по коробкам", "boxed it up"),
        Species("otter", "Выдра", "Otter", "Плюх", "Splash", null, 10, "уложил в ракушку", "tucked it in a shell"),
        Species("snail", "Улитка", "Snail", "Тихоня", "Slowpoke", null, 7, "не спеша прибрала", "put it away, slowly"),
        Species("bat", "Летучая мышь", "Bat", "Полночь", "Midnight", null, 3, "унесла в темноту", "flew it into the dark"),
        Species("hare", "Заяц", "Hare", "Прыг", "Skip", null, 8, "мигом спрятал", "hid it in a flash"),
        Species("raccoon", "Енот", "Raccoon", "Полоскун", "Bandit", null, 11, "прополоскал и спрятал", "rinsed it and hid it"),
        Species("beaver", "Бобр", "Beaver", "Плотник", "Chip", null, 3, "пристроил в плотину", "built it into the dam"),
        Species("salamander", "Саламандра", "Salamander", "Искра", "Ember", null, 4, "согрела у углей", "warmed it by the embers"),
        Species("turtle", "Черепаха", "Tortoise", "Мудрена", "Old Shell", null, 9, "сберегла на века", "kept it for ages"),
    )
    private val byId = all.associateBy { it.id }
    fun of(id: String) = byId[id] ?: all[0]
    fun forKind(k: Kind) = all.first { it.kind == k }

    /** The guests who come with no conditions: the owner's first own collections. */
    val starters = setOf("squirrel", "raven", "frog", "badger")
}
