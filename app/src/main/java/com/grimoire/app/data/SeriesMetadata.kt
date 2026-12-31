package com.grimoire.app.data

import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Subject
import java.math.BigDecimal
import java.util.Locale

data class SeriesMetadata(val name: String, val index: String?)

data class UniverseClassification(val universe: String, val score: Int, val evidence: List<String>)

/** Offline multi-field matching. Strong title/series signals win, while author and publisher need to agree. */
object UniverseMetadataResolver {
    private data class Rule(
        val universe: String,
        val aliases: List<String>,
        val authors: List<String>,
        val publishers: List<String>,
        val publisherGatedSeriesAliases: List<String> = emptyList()
    )

    private val rules = listOf(
        Rule("Forgotten Realms", listOf("Forgotten Realms", "The Legend of Drizzt", "Drizzt", "Icewind Dale", "The Cleric Quintet", "The Harpers", "Shadow of the Avatar", "Avatar Series", "Moonshae Trilogy", "Brimstone Angels", "Waterdeep", "Erevis Cale", "Sembia", "The Sundering", "Elminster", "Finder's Stone", "Finders Stone", "The Haunted Land", "The Haunted Lands", "Knights of Myth Drannor", "Lady Penitent", "Twilight Giants", "Twilight War", "The Watercourse", "The Wilds", "Year of Rogue Dragons", "The Empyrean Odyssey", "Empyrean Odyssey", "Legacy of the Drow", "The Neverwinter", "Neverwinter", "Dark Elf Trilogy", "The Sellswords", "Shadowbane", "Stone of Tymora", "Shandril's Saga", "War of the Spider Queen", "Blackstaff", "Realms of the Underdark", "Pools of Darkness", "Pool of Radiance", "Myth Drannor", "Undermountain", "Cormanthyr", "Maztica"), listOf("R. A. Salvatore", "Ed Greenwood", "Elaine Cunningham", "Paul S. Kemp", "Richard Lee Byers", "Lisa Smedman", "James Lowder", "Erin M. Evans", "Jaleigh Johnson", "Philip Athans", "Troy Denning", "Kate Novak", "Jeff Grubb", "Mel Odom", "Bruce R. Cordell", "Steven Schend", "Richard Baker", "Thomas M. Reid", "Voronica Whitney-Robinson", "Douglas Niles", "Doug Niles", "Mark Anthony", "David Cook", "Kameron M. Franklin", "Erik Scott de Bie", "Rosemary Jones", "Victor Milán", "Jess Lebow", "Keith Francis Strohm"), listOf("TSR", "Wizards of the Coast", "WOTC"), listOf("Realms", "Spider Queen", "Swords", "Shadows", "Shandril's", "Sea")),
        Rule("Dragonlance", listOf("Dragonlance", "Krynn", "Chronicles of Dragonlance", "Dragonlance Chronicles", "Dragonlance Legends", "War of Souls", "Lost Chronicles", "Kingpriest Trilogy", "Elven Nations Trilogy", "Chaos War", "Tales of the Lance", "Raistlin Chronicles", "The Chaos Wars", "Chaos Wars", "Icewall Trilogy", "The Icewall Trilogy", "Linsha Trilogy", "The Linsha Trilogy", "Rise of Solamnia", "The Rise of Solamnia", "Taladas Trilogy", "Lost Histories", "Meetings Sextet", "The Meetings Sextet", "The Clandestine Circle", "The Last Thane", "The Puppet King", "The Irda", "Anvil of Time", "The Anvil of Time", "Pax Tharkas", "Solamnia", "Tarsis", "The Dhamon Saga", "Dhamon Saga", "The Dark Disciple", "Dark Disciple", "The Minotaur Wars", "Minotaur Wars", "Dwarven Nations", "The Dawning of a New Age", "The New Generation", "Second Generation", "Dragons of a New Age", "The Defenders of Magic", "Defenders of Magic"), listOf("Margaret Weis", "Tracy Hickman", "Douglas Niles", "Doug Niles", "Jean Rabe", "Mary Kirchoff", "Mary H. Herbert", "Dan Parkinson", "Don Perrin", "Paul B. Thompson", "Tonya R. Carter", "Richard A. Knaak", "Richard Knaak", "Chris Pierson", "Roland Green", "Edo Van Belkom", "Barbara Siegel", "Scott Siegel", "Michael Williams", "John Maddox Roberts", "Kevin Stein"), listOf("TSR", "Wizards of the Coast", "WOTC"), listOf("The Warriors", "Preludes", "Crossroads")),
        Rule("Warcraft", listOf("Warcraft", "World of Warcraft", "War of the Ancients", "Warcraft Legends", "World of Warcraft Traveler", "World of Warcraft: Traveler", "The Last Guardian", "Day of the Dragon", "Lord of the Clans", "Of Blood and Honor", "The Well of Eternity", "The Demon Soul", "Warcraft Archive", "World of Warcraft Archive", "Stormrage", "Rise of the Horde", "Beyond the Dark Portal", "Tides of Darkness", "Wolfheart", "Jaina Proudmoore", "Illidan", "Before the Storm", "Shadows Rising", "Sylvanas"), listOf("Christie Golden", "Richard A. Knaak", "Richard Knaak", "Aaron Rosenberg", "Jeff Grubb", "Micky Neilson", "Dan Jolley", "Keith R. A. DeCandido"), listOf("Blizzard Entertainment", "Pocket Star", "Del Rey", "Simon & Schuster")),
        Rule("Star Wars", listOf("Star Wars", "Thrawn", "X Wing", "Rogue Squadron", "The New Jedi Order", "Legacy of the Force", "Fate of the Jedi", "The High Republic", "Jedi Apprentice", "Jedi Quest", "Darth Bane", "Alphabet Squadron", "Aftermath Trilogy", "The Mandalorian", "Darth Maul", "Darth Vader", "Han Solo", "Lando Calrissian", "Jedi Academy Trilogy", "Young Jedi Knights", "Republic Commando", "The Clone Wars", "Clone Wars", "Tales of the Jedi", "The Old Republic", "The Essential Guides", "Bounty Hunter Wars", "Black Fleet Crisis", "Corellian Trilogy", "Dark Nest", "New Jedi Order", "Legacy of the Force", "Fate of the Jedi", "The Han Solo Trilogy", "The Bounty Hunter Wars", "Phasma", "Galaxy's Edge"), listOf("Timothy Zahn", "James Luceno", "Michael A. Stackpole", "Aaron Allston", "Kevin J. Anderson", "Claudia Gray", "Charles Soule", "Alan Dean Foster", "Matthew Stover", "Greg Keyes", "Karen Traviss", "Daniel José Older", "E. K. Johnston", "James S. A. Corey", "Troy Denning", "Martha Wells", "Michael Reaves", "Steve Perry", "K. W. Jeter", "Jude Watson", "John Jackson Miller", "Michael P. Kube-McDowell", "Barbara Hambly", "Ryder Windham", "Paul S. Kemp", "Sean Williams", "Shane Dix", "Drew Karpyshyn", "James G. Luceno"), listOf("Del Rey", "Bantam Spectra", "Bantam Books", "LucasBooks", "Lucasfilm", "Random House Worlds", "Scholastic"), listOf("Episode I", "Episode II", "Episode III", "Episode IV", "Episode V", "Episode VI")),
        Rule("Star Trek", listOf("Star Trek", "Star Trek The Next Generation", "Star Trek Deep Space Nine", "Star Trek Voyager", "Star Trek Enterprise", "Starfleet Academy"), listOf("Peter David", "Diane Carey", "Michael Jan Friedman", "Keith R. A. DeCandido", "David Mack", "Una McCormack"), listOf("Pocket Books", "Gallery Books", "Simon & Schuster")),
        Rule("Warhammer 40,000", listOf("Warhammer 40,000", "Warhammer 40000", "Warhammer 40k", "Horus Heresy", "Gaunt's Ghosts", "Ciaphas Cain", "Eisenhorn", "Dark Imperium", "Space Wolves", "Ultramarines"), listOf("Dan Abnett", "Graham McNeill", "Aaron Dembski Bowden", "Sandy Mitchell", "William King", "Guy Haley", "Darius Hinks"), listOf("Black Library", "Games Workshop")),
        Rule("Warhammer Fantasy", listOf("Warhammer Fantasy", "Gotrek and Felix", "Gotrek & Felix", "Age of Sigmar", "Warhammer Chronicles"), listOf("William King", "Nathan Long", "Josh Reynolds", "David Guymer"), listOf("Black Library", "Games Workshop")),
        Rule("Middle-earth", listOf("Middle-earth", "Middle Earth", "The Lord of the Rings", "The Hobbit", "The Silmarillion", "History of Middle-earth", "The Rings of Power"), listOf("J. R. R. Tolkien", "Christopher Tolkien"), listOf("Houghton Mifflin", "HarperCollins", "Del Rey")),
        Rule("Discworld", listOf("Discworld", "The Witches", "The City Watch", "The Death Series", "Tiffany Aching", "Rincewind"), listOf("Terry Pratchett"), listOf("Gollancz", "Corgi", "Doubleday")),
        Rule("The Witcher", listOf("The Witcher", "Wiedźmin", "Wiedzmin"), listOf("Andrzej Sapkowski"), listOf("Orbit Books", "Gollancz")),
        Rule("Dune", listOf("Dune", "Dune Chronicles"), listOf("Frank Herbert", "Brian Herbert", "Kevin J. Anderson"), listOf("Ace Books", "Tor Books")),
        Rule("The Expanse", listOf("The Expanse"), listOf("James S. A. Corey"), listOf("Orbit Books")),
        Rule("Wizarding World", listOf("Harry Potter", "Wizarding World", "Fantastic Beasts", "Hogwarts"), listOf("J. K. Rowling", "JK Rowling"), listOf("Scholastic", "Bloomsbury", "Arthur A. Levine Books")),
        Rule("The Hunger Games", listOf("The Hunger Games"), listOf("Suzanne Collins"), listOf("Scholastic")),
        Rule("Pirates of the Caribbean", listOf("Pirates of the Caribbean"), listOf("Rob Kidd", "Elizabeth Rudnick", "Irene Trimble"), listOf("Disney Book Group", "Disney Press")),
        Rule("Assassin's Creed", listOf("Assassin's Creed", "Assassins Creed"), listOf("Oliver Bowden", "Matthew J. Kirby", "Elsa Sjunneson"), listOf("Aconyte", "Ace Books")),
        Rule("The Saga of Darren Shan", listOf("The Saga of Darren Shan", "Cirque du Freak"), listOf("Darren Shan"), listOf("Little Brown Books for Young Readers")),
        Rule("The Iron Druid Chronicles", listOf("The Iron Druid Chronicles", "Iron Druid"), emptyList(), emptyList()),
        Rule("Ravenloft", listOf("Ravenloft", "Demiplane of Dread"), emptyList(), listOf("Wizards of the Coast", "TSR")),
        Rule("The Elder Scrolls", listOf("The Elder Scrolls", "Skyrim Library", "Skyrim"), listOf("Bethesda Softworks"), listOf("Titan Books")),
        Rule("Resident Evil", listOf("Resident Evil"), listOf("S. D. Perry"), listOf("Pocket Books")),
        Rule("God of War", listOf("God of War"), listOf("Robert E. Vardeman"), listOf("Random House")),
        Rule("Silent Hill", listOf("Silent Hill"), listOf("Sadamu Yamashita"), emptyList()),
        Rule("Marvel", listOf("Marvel", "Marvel Universe", "X-Men", "Spider-Man", "Avengers", "Guardians of the Galaxy"), emptyList(), listOf("Marvel")),
        Rule("DC Universe", listOf("DC Universe", "Batman", "Superman", "Wonder Woman", "Justice League"), emptyList(), listOf("DC Comics"))
    )

    fun classify(title: String?, series: String?, authors: String?, publisher: String?): UniverseClassification? {
        val titleText = SeriesMetadataResolver.normalizeIdentity(title.orEmpty())
        val seriesText = SeriesMetadataResolver.normalizeIdentity(series.orEmpty())
        val authorText = SeriesMetadataResolver.normalizeIdentity(authors.orEmpty())
        val publisherText = SeriesMetadataResolver.normalizeIdentity(publisher.orEmpty())
        val scored = rules.mapNotNull { rule ->
            val evidence = mutableListOf<String>()
            var score = 0
            val publisherMatch = rule.publishers.any { containsPhrase(publisherText, SeriesMetadataResolver.normalizeIdentity(it)) }
            val matchedAlias = rule.aliases.firstOrNull { alias ->
                val phrase = SeriesMetadataResolver.normalizeIdentity(alias)
                phrase.length >= 5 && (containsPhrase(titleText, phrase) || containsPhrase(seriesText, phrase))
            } ?: rule.publisherGatedSeriesAliases.firstOrNull { alias ->
                val phrase = SeriesMetadataResolver.normalizeIdentity(alias)
                publisherMatch && phrase.length >= 5 && containsPhrase(seriesText, phrase)
            }
            if (matchedAlias != null) {
                val universeLabel = SeriesMetadataResolver.normalizeIdentity(rule.universe)
                score += if (SeriesMetadataResolver.normalizeIdentity(matchedAlias) == universeLabel) 100 else 105
                evidence += if (containsPhrase(titleText, SeriesMetadataResolver.normalizeIdentity(matchedAlias))) "title" else "series"
                if (rule.publisherGatedSeriesAliases.any { SeriesMetadataResolver.normalizeIdentity(it) == SeriesMetadataResolver.normalizeIdentity(matchedAlias) }) evidence += "publisher"
            }
            val authorMatch = rule.authors.any { containsPhrase(authorText, SeriesMetadataResolver.normalizeIdentity(it)) }
            if (authorMatch) { score += 35; evidence += "author" }
            if (publisherMatch) { score += 30; evidence += "publisher" }
            if (authorMatch && publisherMatch) score += 15
            UniverseClassification(rule.universe, score, evidence).takeIf { score > 0 }
        }.sortedByDescending(UniverseClassification::score)
        val winner = scored.firstOrNull() ?: return null
        val runnerUp = scored.getOrNull(1)?.score ?: 0
        if (winner.score < 70 || winner.score - runnerUp < 20) return null
        return winner
    }

    fun infer(vararg values: String?): String? = classify(values.getOrNull(0), values.getOrNull(1), null, null)?.universe

    private fun containsPhrase(text: String, phrase: String): Boolean = phrase.isNotBlank() && " $text ".contains(" $phrase ")
}

/** Character sheets use a universe scope when a book has one, so the cast follows every series in it. */
object CharacterScopeResolver {
    fun key(series: String?, authors: String?, universe: String?): String? {
        val normalizedUniverse = universe?.trim()?.takeIf(String::isNotBlank)
            ?.let(SeriesMetadataResolver::normalizeIdentity)
        return normalizedUniverse?.let { "universe:$it" } ?: SeriesMetadataResolver.seriesKey(series, authors)
    }
}

/** Prefer explicit EPUB series metadata and only infer from clearly numbered titles. */
object SeriesMetadataResolver {
    private data class KnownSeries(val name: String, val aliases: List<String>, val authors: List<String> = emptyList())

    /** High confidence title and metadata aliases for series that commonly arrive with poor EPUB collections. */
    private val knownSeries = listOf(
        KnownSeries("The Way of the Shaman", listOf("The Way of the Shaman", "Way of the Shaman", "Survival Quest", "The Clan", "Clans War", "Shaman's Revenge", "The Karmadont Chess Set", "The Kartoss Gambit", "The Phantom Castle", "The Secret of the Dark Forest", "The Mystery of the Dark Forest", "The Dark Forest", "The Path of the Shaman"), listOf("Vasily Mahanenko", "Vasiliy Mahanenko", "V. Mahanenko")),
        KnownSeries("Cradle", listOf("Cradle", "Cradle Collected", "Cradle Series", "Unsouled", "Soulsmith", "Blackflame", "Skysworn", "Ghostwater", "Underlord", "Uncrowned", "Wintersteel", "Bloodline", "Reaper", "Dreadgod", "Waybound"), listOf("Will Wight")),
        KnownSeries("Dungeon Crawler Carl", listOf("Dungeon Crawler Carl", "Carl's Doomsday Scenario", "The Dungeon Anarchist's Cookbook", "The Gate of the Feral Gods", "The Butcher's Masquerade", "The Eye of the Bedlam Bride", "This Inevitable Ruin", "A Parade of Horribles"), listOf("Matt Dinniman")),
        KnownSeries("He Who Fights with Monsters", listOf("He Who Fights with Monsters", "HWFWM"), listOf("Shirtaloon", "Travis Deverell")),
        KnownSeries("Defiance of the Fall", listOf("Defiance of the Fall", "The First Defier", "Fall"), listOf("TheFirstDefier", "J. F. Brink")),
        KnownSeries("The Primal Hunter", listOf("The Primal Hunter", "Primal Hunter"), listOf("Zogarth")),
        KnownSeries("The Wandering Inn", listOf("The Wandering Inn"), listOf("Pirateaba")),
        KnownSeries("Noobtown", listOf("Noobtown", "The Mayor of Noobtown"), listOf("Ryan Rimmel")),
        KnownSeries("The Ripple System", listOf("The Ripple System", "Shadeslinger"), listOf("Kyle Kirrin")),
        KnownSeries("Azarinth Healer", listOf("Azarinth Healer"), listOf("Rhaegar")),
        KnownSeries("Book of the Dead", listOf("Book of the Dead", "The Book of the Dead"), listOf("RinoZ")),
        KnownSeries("Necrotic Apocalypse", listOf("Necrotic Apocalypse"), listOf("David Petrie")),
        KnownSeries("Sylver Seeker", listOf("Sylver Seeker"), listOf("Kennit Kenway")),
        KnownSeries("Hell Difficulty Tutorial", listOf("Hell Difficulty Tutorial"), listOf("Cerim")),
        KnownSeries("The Grand Game", listOf("The Grand Game"), listOf("Tom Elliot", "Elliot, Tom")),
        KnownSeries("The Path of Ascension", listOf("The Path of Ascension", "Path of Ascension"), listOf("C. Mantis")),
        KnownSeries("System Universe", listOf("System Universe"), listOf("SunriseCV")),
        KnownSeries("Beware of Chicken", listOf("Beware of Chicken"), listOf("Casualfarmer")),
        KnownSeries("The Completionist Chronicles", listOf("The Completionist Chronicles"), listOf("Dakota Krout")),
        KnownSeries("The Divine Dungeon", listOf("The Divine Dungeon", "Divine Dungeon"), listOf("Dakota Krout")),
        KnownSeries("The Ten Realms", listOf("The Ten Realms", "The Two Week Curse", "Retaking the Castle"), listOf("Michael Chatfield")),
        KnownSeries("The Land", listOf("Chaos Seeds", "The Land"), listOf("Aleron Kong")),
        KnownSeries("The Good Guys", listOf("The Good Guys"), listOf("Eric Ugland")),
        KnownSeries("The Bad Guys", listOf("The Bad Guys", "The Judge's List"), listOf("Eric Ugland")),
        KnownSeries("The Iron Druid Chronicles", listOf("The Iron Druid Chronicles", "Iron Druid", "Hounded", "Hexed", "Hammered", "Tricked", "Trapped", "Hunted", "Shattered", "Staked", "Scourged"), listOf("Kevin Hearne")),
        KnownSeries("Awaken Online", listOf("Awaken Online", "Catharsis", "Precipice", "Retribution", "Dominion", "Unity", "Inferno", "Flame", "Ember", "Tarot"), listOf("Travis Bagwell")),
        KnownSeries("Ascend Online", listOf("Ascend Online", "Hell to Pay", "Legacy of the Fallen"), listOf("Luke Chmilenko")),
        KnownSeries("Life Reset", listOf("Life Reset", "New Era", "Human", "Exodus"), listOf("Shemer Kuznits")),
        KnownSeries("The Gam3", listOf("The Gam3", "Opening Moves", "Trial by Fire", "Eye of the Storm"), listOf("Cosimo Yap")),
        KnownSeries("Emerilia", listOf("Emerilia", "The Tragedy of Little Axe", "The Great Games"), listOf("Michael Chatfield")),
        KnownSeries("A Thousand Li", listOf("A Thousand Li", "The First Step"), listOf("Tao Wong")),
        KnownSeries("The Infinite World", listOf("The Infinite World", "The Land of the Undying Lord"), listOf("J. T. Wright")),
        KnownSeries("The World Tree Online", listOf("The World Tree Online", "World-Tree Online"), listOf("E. A. Hooper")),
        KnownSeries("Unbound", listOf("Unbound", "The Fate of the Fallen"), listOf("Nicoli Gonnella")),
        KnownSeries("The New World", listOf("The New World"), listOf("Monsoon117")),
        KnownSeries("The Wraith's Haunt", listOf("The Wraith's Haunt", "Dungeon Lord"), listOf("Hugo Huesca")),
        KnownSeries("The Immortal Great Souls", listOf("The Immortal Great Souls", "Immortal Great Souls", "Bastion", "The Rascor Plains", "Rascor Plains"), listOf("Phil Tucker", "Tucker, Phil")),
        KnownSeries("Apocalypse Gates", listOf("Apocalypse Gates", "Rapture"), listOf("Daniel Schinhofen")),
        KnownSeries("Godclads", listOf("Godclads", "The Broken Cage"), listOf("OstensibleMammal")),
        KnownSeries("An Ideal World for a Sociopath", listOf("An Ideal World for a Sociopath"), listOf("Oleg Sapphire")),
        KnownSeries("Dead Tired", listOf("Dead Tired"), listOf("Ravensdagger")),
        KnownSeries("The Perfect Run", listOf("The Perfect Run"), listOf("Maxime J. Durand", "Void Herald")),
        KnownSeries("The Maze Runner", listOf("The Maze Runner", "Maze Runner"), listOf("James Dashner"))
    )
    private val knownSeriesByAlias = knownSeries.flatMap { known ->
        known.aliases.map { normalizeIdentity(it) to known }
    }.distinctBy { it.first to it.second.name }

    private val numberedBookSuffix = Regex("(?i)^(.+?)[\\s,]+(?:book|volume|vol\\.?)[\\s#]*(\\d+(?:\\.\\d+)?)(?:\\s*[-:–].*)?$")
    private val numberedHashSuffix = Regex("^(.+?)\\s+#(\\d+(?:\\.\\d+)?)$")
    private val commaHashSuffix = Regex("^(.+?)[, ]+#(\\d+(?:\\.\\d+)?)$")
    private val parenthesizedSeries = Regex("(?i)^.+?\\s+\\((.+?)\\s+#(\\d+(?:\\.\\d+)?)\\)$")
    private val seriesWithBookAfterSeparator = Regex("(?i)^(.+?)\\s*[-:–—]\\s*(?:book|volume|vol\\.?)[\\s#]*(\\d+(?:\\.\\d+)?)(?:\\s*[-:–—].*)?$")
    private val seriesWithBookInParentheses = Regex("(?i)^(.+?)\\s+\\((?:book|volume|vol\\.?)[\\s#]*(\\d+(?:\\.\\d+)?)\\)$")
    private val namedSeriesInParentheticalVolume = Regex("(?i)^.*?\\((.+?)\\s+(?:book|volume|vol\\.?)[\\s#]*(\\d{1,3}(?:\\.\\d+)?)[^)]*\\)\\s*(?:[-:–—].*)?$")
    private val titleInParentheticalVolume = Regex("(?i)^(.+?)\\s+\\((?:book|volume|vol\\.?)[\\s#]*(\\d{1,3}(?:\\.\\d+)?)[^)]*\\)\\s*(?:[-:–—].*)?$")
    private val bookOfSeries = Regex("(?i)^book\\s+(\\d+(?:\\.\\d+)?)\\s+of\\s+(.+?)(?:\\s*[-:–—].*)?$")
    private val numberedBeforeSubtitle = Regex("^(.+?)\\s+(\\d{1,2}(?:\\.\\d+)?)(?:\\s*[:–—-]\\s*.+)$")
    private val numberedAtEnd = Regex("^(.+?)(?:\\s+|\\s*[-–—]\\s*)(\\d{1,2}(?:\\.\\d+)?)$")
    private val leadingVolume = Regex("(?i)^\\s*#?(\\d{1,3}(?:\\.\\d+)?)\\s*[-._) ]+\\s*(.+?)\\s*$")
    private val descriptorSuffix = Regex("(?i)\\s*[-:–—]\\s*(?:a\\s+)?(?:litrpg|progression(?: fantasy)?|fantasy)(?:\\s+.+)?$")

    fun fromReadium(metadata: Metadata): SeriesMetadata? {
        val collection = metadata.belongsToSeries.firstOrNull() ?: return null
        val authors = metadata.authors.joinToString("; ") { it.name }
        val name = canonicalSeriesName(collection.name, authors) ?: return null
        val position = collection.position?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }
        return SeriesMetadata(name, position)
    }

    fun infer(title: String, sourceName: String? = null, authors: String? = null): SeriesMetadata? {
        for (candidate in listOfNotNull(title, sourceName)) {
            val cleaned = candidate.trim().replace(Regex("(?i)\\.epub$"), "")
            val leading = leadingVolume.matchEntire(cleaned)
            val titleWithoutLeadingNumber = leading?.groupValues?.get(2) ?: cleaned
            inferKnownSeries(titleWithoutLeadingNumber, authors)?.let { known ->
                val numbered = inferNumbered(cleaned)
                return SeriesMetadata(known.name, leading?.groupValues?.get(1) ?: numbered?.index)
            }
            inferNumbered(cleaned)?.let { return it }
        }
        return null
    }

    private fun inferNumbered(cleaned: String): SeriesMetadata? {
        namedSeriesInParentheticalVolume.matchEntire(cleaned)?.let { match ->
            val name = match.groupValues[1].replace(descriptorSuffix, "").trim().trim('-', ':', '–')
            if (name.isNotBlank()) return SeriesMetadata(name, normalizeIndex(match.groupValues[2]))
        }
        titleInParentheticalVolume.matchEntire(cleaned)?.let { match ->
            val name = match.groupValues[1].trim()
            if (name.isNotBlank()) return SeriesMetadata(name, normalizeIndex(match.groupValues[2]))
        }
        val bookOfMatch = bookOfSeries.matchEntire(cleaned)
        val match = numberedBookSuffix.matchEntire(cleaned)
            ?: numberedHashSuffix.matchEntire(cleaned)
            ?: commaHashSuffix.matchEntire(cleaned)
            ?: parenthesizedSeries.matchEntire(cleaned)
            ?: seriesWithBookAfterSeparator.matchEntire(cleaned)
            ?: seriesWithBookInParentheses.matchEntire(cleaned)
            ?: numberedBeforeSubtitle.matchEntire(cleaned)
            ?: numberedAtEnd.matchEntire(cleaned)
            ?: bookOfMatch
            ?: return null
        val reversed = match === bookOfMatch
        val name = match.groupValues[if (reversed) 2 else 1]
        val index = match.groupValues[if (reversed) 1 else 2]
        if (name.isNotBlank()) {
            val normalizedIndex = normalizeIndex(index)
            return SeriesMetadata(name.trim().trim('-', ':', '–'), normalizedIndex)
        }
        return null
    }

    private fun normalizeIndex(value: String): String =
        runCatching { BigDecimal(value).stripTrailingZeros().toPlainString() }.getOrDefault(value)

    fun isPlaceholderSeries(value: String?): Boolean = normalizeIdentity(value.orEmpty()) in setOf(
        "a trilogy", "book", "books", "pub", "series", "short story anthologies", "unknown", "unsorted", "various"
    )

    fun inferKnownSeries(title: String, authors: String? = null): SeriesMetadata? {
        val leading = leadingVolume.matchEntire(title)
        val normalizedTitle = normalizeIdentity(leading?.groupValues?.get(2) ?: title)
        val normalizedAuthors = normalizeIdentity(authors.orEmpty())
        val match = knownSeriesByAlias.firstOrNull { (alias, known) ->
            if (!containsPhrase(normalizedTitle, alias)) return@firstOrNull false
            val authorMatches = known.authors.isEmpty() || known.authors.any { containsPhrase(normalizedAuthors, normalizeIdentity(it)) }
            alias.length >= 6 && authorMatches || alias == normalizeIdentity(known.name) ||
                alias == normalizeIdentity("The Way of the Shaman") || alias == normalizeIdentity("Way of the Shaman")
        }?.second ?: return null
        val index = leading?.groupValues?.get(1) ?: inferNumbered(title)?.index
            ?: knownSeriesIndex(normalizedTitle, match)
        return SeriesMetadata(match.name, index)
    }

    private fun knownSeriesIndex(normalizedTitle: String, known: KnownSeries): String? {
        val aliases = known.aliases.map(::normalizeIdentity).sortedByDescending(String::length)
        for (alias in aliases) {
            val match = Regex("(?:^| )${Regex.escape(alias)}(?: | )(?:book |volume |vol )?(\\d{1,3}(?:\\.\\d+)?)(?: |$)").find(normalizedTitle)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    private fun containsPhrase(text: String, phrase: String): Boolean = phrase.isNotBlank() && " $text ".contains(" $phrase ")

    fun normalizeIdentity(value: String): String = value.lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")

    fun canonicalSeriesName(value: String?, authors: String? = null): String? {
        val name = value?.trim()?.takeIf(String::isNotBlank) ?: return null
        var cleaned = name.replace(Regex("(?i)^\\s*[\\[(][a-z]{2,3}(?:[-_][a-z0-9]+)?[\\])]\\s*"), "").trim()
        authors.orEmpty().split(';').map(String::trim).filter(String::isNotBlank).sortedByDescending(String::length).forEach { author ->
            val authorPrefix = Regex("(?i)^${Regex.escape(author)}\\s*[-:–—|]+\\s*")
            cleaned = cleaned.replace(authorPrefix, "").trim()
        }
        val numberedName = infer(cleaned)?.name
        val withoutNumber = numberedName?.takeIf { normalizeIdentity(it) != normalizeIdentity(cleaned) } ?: cleaned
        val normalized = normalizeIdentity(withoutNumber)
        val authorIdentities = canonicalAuthorIdentity(authors).split("; ").toSet()
        val known = knownSeriesByAlias.firstOrNull { (alias, knownSeries) ->
            alias == normalized && (knownSeries.authors.isEmpty() || knownSeries.authors.any { author ->
                canonicalAuthorIdentity(author) in authorIdentities ||
                    containsPhrase(normalizeIdentity(authors.orEmpty()), normalizeIdentity(author))
            } ||
                alias == normalizeIdentity("The Way of the Shaman") || alias == normalizeIdentity("Way of the Shaman"))
        }?.second
        return known?.name ?: withoutNumber.takeIf(String::isNotBlank)
    }

    fun seriesKey(value: String?, authors: String? = null): String? = canonicalSeriesName(value, authors)?.let(::normalizeIdentity)?.takeIf(String::isNotBlank)

    /** Shelf identity includes the lead author so unrelated same-name series stay separate. */
    fun shelfGroupKey(value: String?, authors: String?): String? {
        val name = seriesKey(value, authors) ?: return null
        val leadAuthor = canonicalAuthorIdentity(authors)
        return "$name|$leadAuthor"
    }

    /** EPUBs commonly disagree on "First Last" vs "Last, First" for the same contributor. */
    fun canonicalAuthorIdentity(authors: String?): String {
        return authors.orEmpty()
            .split(Regex("\\s*(?:;|&|\\band\\b)\\s*", RegexOption.IGNORE_CASE))
            .mapNotNull { name ->
                val parts = name.split(',').map(String::trim).filter(String::isNotBlank)
                val normalizedOrder = if (parts.size == 2) "${parts[1]} ${parts[0]}" else name
                normalizeIdentity(normalizedOrder).split(' ').filter(String::isNotBlank).sorted().joinToString(" ")
                    .takeIf(String::isNotBlank)
            }
            .distinct()
            .sorted()
            .joinToString("; ")
    }
}

data class SubjectOrganization(val genre: String?, val tags: List<String>)

/** Turns EPUB subject metadata into broad shelf genres and searchable subject tags. */
object SubjectMetadataResolver {
    /** Offline title and series catalog used when EPUBs have incomplete or generic subjects. */
    private val builtInLitRpgTitles = listOf(
        "All the Skills", "Apocalypse Redux", "Apocalypse Tamer", "Apocalypse Parenting", "Apocalypse: Regression",
        "Apocalypse Breaker", "Apocalypse Online", "Apocalypse Online: The Plague Wars", "Apocalypse Cultivation",
        "Ascend Online", "Awaken Online", "Azarinth Healer", "Battle Mage Farmer", "Battle Spire", "Beneath the Dragoneye Moons",
        "Beware of Chicken", "Blessed Time", "Book of the Dead", "The Book of the Dead", "The Bad Guys", "The Good Guys",
        "The Completionist Chronicles", "The Divine Dungeon", "The Dungeon Slayer", "The Dungeon Without a System",
        "Dungeon Crawler Carl", "Carl's Doomsday Scenario", "The Dungeon Anarchist's Cookbook", "The Gate of the Feral Gods",
        "The Butcher's Masquerade", "The Eye of the Bedlam Bride", "This Inevitable Ruin", "A Parade of Horribles",
        "The Grand Game", "The System Apocalypse", "System Apocalypse", "System Universe", "The Primal Hunter", "Primal Hunter",
        "Defiance of the Fall", "He Who Fights with Monsters", "HWFWM", "The Wandering Inn", "The Ripple System", "Shadeslinger",
        "The Path of Ascension", "Path of Ascension", "The Ten Realms", "The Land", "Chaos Seeds", "Life Reset", "Noobtown",
        "Viridian Gate Online", "Eden's Gate", "Emerilia", "The Gam3", "Play to Live", "Shadow Sun", "The Way of the Shaman",
        "Way of the Shaman", "Reborn Apocalypse", "The Stitched Worlds", "Hell Difficulty Tutorial", "Necrotic Apocalypse",
        "Sylver Seeker", "The Legend of Randidly Ghosthound", "Randidly Ghosthound", "The Idle System", "The Legend of the Arch Magus",
        "The Ten Realms", "The Saga of Ebonheim", "The Grand Game", "The Iron Teeth", "The Calamitous Bob", "The Daily Grind",
        "The Fortifier", "The First Defier", "The Ether Collapse", "Ether Collapse", "Red Mage", "Dawn of the Void", "Apocalypse Tamer",
        "The Return of the Runebound Professor", "Return of the Runebound Professor", "The Bad Guys", "The Good Guys", "Unbound",
        "The Wandering Inn", "The System Apocalypse", "The Path of Ascension", "The World of Chains", "The World of Chains: A LitRPG Saga",
        "The Mayor of Noobtown", "Noobtown", "The Reincarnation of Alysara", "The Whispering Crystals", "The First Mage",
        "Dungeon Core Online", "Dungeon Core", "The Dungeon Core", "Cat Core", "The Cabin Is Always Hungry", "Dungeon Life",
        "The Crafter's Dungeon", "Divine Dungeon", "The Dungeon's Soul", "The Oscillation", "The Dungeon of Knowledge",
        "The Legendary Moonlight Sculptor", "Ark", "Overgeared", "Solo Leveling", "The King's Avatar", "The Gamer",
        "Reincarnation of the Strongest Sword God", "Taming Master", "Ranker Who Lives a Second Time", "Second Life Ranker",
        "The Tutorial Is Too Hard", "The Tutorial Is Really Too Hard", "Infinite Dendrogram", "Log Horizon", "Sword Art Online",
        "The Legendary Mechanic", "The World Online", "The Amber Sword", "The King's Avatar", "The Oracle Paths", "The Grand Game",
        "The Stubborn Skill-Grinder in a Time Loop", "The Stubborn Skill-Grinder", "Apocalypse: Generic System", "The Perfect Run",
        "The First Law of Cultivation", "The Completionist Chronicles", "The Reincarnation of the Strongest Sword God",
        "The Path of Ascension", "The Hero of the Valley", "The Infinite World", "The System Apocalypse", "The Reborn Apocalypse",
        "The Wandering Inn", "The Ripple System", "The Allbright System", "The Jester of Apocalypse", "The Grand Game",
        "The Rise of the Winter Wolf", "The First Necromancer", "Death: Genesis", "The Game at Carousel", "The Mark of the Fool",
        "The Mage of Shimmer Mountain", "The Shopocalypse Saga", "The World Tree Online", "World-Tree Online",
        "Cradle", "Unsouled", "Soulsmith", "Blackflame", "Skysworn", "Ghostwater", "Underlord", "Uncrowned", "Wintersteel", "Bloodline", "Reaper", "Dreadgod", "Waybound",
        "Mother of Learning", "Arcane Ascension", "Sufficiently Advanced Magic", "On the Shoulders of Titans", "The Torch That Ignites the Stars",
        "Mage Errant", "Into the Labyrinth", "Jewel of the Endless Erg", "The Enchanter", "The Last Echo of the Lord of Bells",
        "The Beginning After the End", "Iron Prince", "Fire and Song", "Bastion", "The Immortal Great Souls", "A Thousand Li",
        "Unintended Cultivator", "Mark of the Fool", "The Weirkey Chronicles", "The Last Orellen", "Forge of Destiny", "Street Cultivation",
        "The Dao of Magic", "The Path of Ascension", "The Storm King", "The Lone Wanderer", "The Resonance Cycle", "The Immortal Great Souls",
        "The Captain", "The Grand Game", "Manifest Fantasy", "Dear Spellbook", "Jade Phoenix Saga", "Reborn: Apocalypse", "A Summoner Awakens",
        "The Legend of the Arch Magus", "The Hedge Wizard", "The Enchanter's Blood", "The Knight's Apprentice", "The Runic Artist",
        "The Dragon's Path", "The Systematic Lands", "The Infinite World", "The New World", "The Gam3", "Aster Fall",
        "The Saga of Tanya the Evil", "Dungeon Born", "Dungeon Madness", "Dungeon Calamity", "The Great Core's Paradox",
        "A Pub in the Underworld", "Death, Loot & Vampires", "Heretical Fishing", "Bog Standard Isekai", "All the Dust That Falls",
        "An Old Man's Journey", "The Gamer's Guide to Beating the Tutorial", "A Gamer's Guide to Beating the Tutorial",
        "The Tutorial Is Too Hard", "The Tutorial Is Really Too Hard", "The Tutorial Tower of the Advanced Player", "The Tutorial Is a Little Different",
        "The Legend of the Arch Magus", "The Ten Realms", "The Infinite World", "The World Tree Online", "The World-Tree Online",
        "The Dragon's Wrath", "Dragon Heart", "The Transcendent Green", "The New World", "The Gam3: Opening Moves", "Opening Moves",
        "The Land: Founding", "The Land: Forging", "The Land: Alliances", "The Land: Monsters", "The Land: Raiders", "The Land: Catacombs",
        "The Land: A Shaman's Call", "The Land: Predators", "The Land: Conquest", "The Land: A LitRPG Saga", "Dungeon Born",
        "The Mayor of Noobtown", "Bad Guys", "One More Last Time", "The Land of the Undying Lord", "The Guild Core", "The World of Chains",
        "The Dungeon Slayer", "The Trials of Jake", "The Reincarnation of Alysara", "The Path of Ascension", "The Knight's Apology",
        "The Murder of Crows", "A Novel Concept", "The Daily Grind", "The Many Lives of Cadence Lee", "The End of Aether"
    )
    private val normalizedBuiltInLitRpgTitles = builtInLitRpgTitles
        .map(SeriesMetadataResolver::normalizeIdentity)
        .filter { it.length >= 5 }
        .toSet()
    private val genreRules = listOf(
        "LitRPG" to Regex("\\b(litrpg|lit[- ]?rpg|gamelit|game[- ]lit|dungeon core|dungeon crawler|system apocalypse|game mechanics|virtual reality game)\\b", RegexOption.IGNORE_CASE),
        "Progression Fantasy" to Regex("\\b(progression(?: fantasy)?|cultivation|xianxia|xuanhuan)\\b", RegexOption.IGNORE_CASE),
        "Isekai" to Regex("\\bisekai\\b", RegexOption.IGNORE_CASE),
        "Urban Fantasy" to Regex("\\burban fantasy\\b", RegexOption.IGNORE_CASE),
        "Epic Fantasy" to Regex("\\b(epic|high) fantasy\\b", RegexOption.IGNORE_CASE),
        "Dark Fantasy" to Regex("\\bdark fantasy\\b", RegexOption.IGNORE_CASE),
        "Fantasy" to Regex("\\bfantasy\\b", RegexOption.IGNORE_CASE),
        "Space Opera" to Regex("\\bspace opera\\b", RegexOption.IGNORE_CASE),
        "Cyberpunk" to Regex("\\bcyberpunk\\b", RegexOption.IGNORE_CASE),
        "Dystopian" to Regex("\\bdystopian\\b", RegexOption.IGNORE_CASE),
        "Sci-fi" to Regex("\\b(science fiction|sci[- ]?fi)\\b", RegexOption.IGNORE_CASE),
        "Romance" to Regex("\\b(romance|romantic)\\b", RegexOption.IGNORE_CASE),
        "Mystery" to Regex("\\b(mystery|detective|whodunit)\\b", RegexOption.IGNORE_CASE),
        "Thriller" to Regex("\\b(thriller|suspense)\\b", RegexOption.IGNORE_CASE),
        "Horror" to Regex("\\b(horror|ghost stories|supernatural fiction)\\b", RegexOption.IGNORE_CASE),
        "Historical Fiction" to Regex("\\bhistorical fiction\\b", RegexOption.IGNORE_CASE),
        "Adventure" to Regex("\\badventure\\b", RegexOption.IGNORE_CASE),
        "Crime" to Regex("\\b(crime|criminal fiction)\\b", RegexOption.IGNORE_CASE),
        "Western" to Regex("\\bwestern(s)?\\b", RegexOption.IGNORE_CASE),
        "Action" to Regex("\\b(action fiction|action adventure)\\b", RegexOption.IGNORE_CASE),
        "Literary Fiction" to Regex("\\bliterary fiction\\b", RegexOption.IGNORE_CASE),
        "Contemporary Fiction" to Regex("\\bcontemporary fiction\\b", RegexOption.IGNORE_CASE)
    )

    fun fromSubjects(subjects: List<Subject>): SubjectOrganization {
        val labels = subjects.flatMap { subject ->
            subject.name.split(Regex("[,;]"))
                .flatMap { part -> part.split(Regex("\\s*/\\s*|\\s*>\\s*|\\s*::\\s*")) }
                .map(String::trim)
                .filter { it.length >= 2 && it.length <= 100 }
        }.distinctBy { SeriesMetadataResolver.normalizeIdentity(it) }
        val genre = inferGenre(labels)
        return SubjectOrganization(genre, labels.take(30))
    }

    fun inferGenre(labels: List<String>): String? {
        val normalized = labels.map(String::trim).filter(String::isNotBlank)
        return "LitRPG".takeIf { normalized.any(::matchesBuiltInLitRpgTitle) }
            ?: genreRules.firstNotNullOfOrNull { (name, pattern) -> name.takeIf { normalized.any(pattern::containsMatchIn) } }
    }

    fun isKnownLitRpgTitleOrSeries(vararg values: String?): Boolean = values.filterNotNull().any(::matchesBuiltInLitRpgTitle)

    fun withBuiltInLitRpgTag(tags: List<String>, vararg values: String?): List<String> {
        val inferred = inferGenre(tags + values.filterNotNull())
        if (!isKnownLitRpgTitleOrSeries(*values) && inferred !in setOf("LitRPG", "Progression Fantasy")) {
            return tags.distinctBy { SeriesMetadataResolver.normalizeIdentity(it) }
        }
        return (tags + "LitRPG").distinctBy { SeriesMetadataResolver.normalizeIdentity(it) }
    }

    private fun matchesBuiltInLitRpgTitle(value: String): Boolean {
        val normalized = SeriesMetadataResolver.normalizeIdentity(value)
        if (normalized.length < 5) return false
        if (normalized in normalizedBuiltInLitRpgTitles) return true
        // A known series name is useful at the start of a full book title, but a
        // phrase anywhere in the title is too loose (and can tag unrelated fantasy).
        return normalizedBuiltInLitRpgTitles.any { alias -> normalized.startsWith("$alias ") }
    }

    fun canonicalGenre(value: String?): String? {
        val genre = value?.trim()?.takeIf(String::isNotBlank) ?: return null
        return when (SeriesMetadataResolver.normalizeIdentity(genre)) {
            "science fiction", "sci fi", "scifi" -> "Sci-fi"
            "game lit", "gamelit", "lit rpg", "litrpg" -> "LitRPG"
            "progression" -> "Progression Fantasy"
            "urban fantasy" -> "Urban Fantasy"
            "epic fantasy", "high fantasy" -> "Epic Fantasy"
            "dark fantasy" -> "Dark Fantasy"
            else -> genre
        }
    }

    fun isSpecificFantasyGenre(value: String?): Boolean = canonicalGenre(value) in setOf(
        "LitRPG", "Progression Fantasy", "Urban Fantasy", "Epic Fantasy", "Dark Fantasy", "Isekai"
    )
}
