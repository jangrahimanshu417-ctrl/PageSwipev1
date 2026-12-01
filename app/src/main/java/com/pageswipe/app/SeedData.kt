package com.pageswipe.app

object Top100Catalog {
    private val groups = listOf(
        """
        Piranesi|Susanna Clarke|R|272|9781635575637|0|An explorer records a vast house, its statues and tides, while questions disturb its familiar rhythms.
        Harry Potter and the Philosopher's Stone|J. K. Rowling|B|309|9780590353427|1|A young boy discovers a hidden magical world and a school full of possibilities.
        The Hobbit|J. R. R. Tolkien|S|310|9780547928227|1|An unlikely traveller joins a company of dwarves on a journey beyond his comfortable home.
        The Fellowship of the Ring|J. R. R. Tolkien|R|0||0|A fellowship carries a dangerous burden across an expansive imagined world.
        A Wizard of Earthsea|Ursula K. Le Guin|S|0||0|A gifted young magician learns that power and responsibility cannot be separated.
        The Name of the Wind|Patrick Rothfuss|R|0||0|An innkeeper recounts the making of a legendary life.
        The Night Circus|Erin Morgenstern|R|0||0|A mysterious travelling circus becomes the setting for an unusual magical rivalry.
        Stardust|Neil Gaiman|S|0||0|A journey beyond a village boundary leads into a realm of unexpected wonder.
        American Gods|Neil Gaiman|S|0||0|A traveller encounters ancient beliefs beneath the surface of modern America.
        Good Omens|Terry Pratchett and Neil Gaiman|B|0||0|An angel and a demon find common ground as the end of the world approaches.
        The Lies of Locke Lamora|Scott Lynch|B|0||0|A talented thief navigates elaborate schemes in a richly imagined city.
        Mistborn: The Final Empire|Brandon Sanderson|B|0||0|A young outsider discovers unusual abilities within an oppressive empire.
        The Way of Kings|Brandon Sanderson|R|0||0|Soldiers and scholars confront a world shaped by storms and ancient conflicts.
        The Fifth Season|N. K. Jemisin|S|0||0|A fractured society struggles to survive a world of catastrophic geological change.
        Jonathan Strange & Mr Norrell|Susanna Clarke|R|0||0|Two very different magicians attempt to bring magic back to England.
        The Ocean at the End of the Lane|Neil Gaiman|S|0||0|Childhood memories lead a man back toward a mysterious neighbouring farm.
        Howl's Moving Castle|Diana Wynne Jones|B|0||0|A young woman caught in a spell finds shelter in a wandering castle.
        The Last Unicorn|Peter S. Beagle|R|0||0|A unicorn searches for others of her kind across a changed world.
        The Princess Bride|William Goldman|B|0||0|Adventure, affection and storytelling collide in a playful fairy-tale landscape.
        The Starless Sea|Erin Morgenstern|R|0||0|A curious reader follows literary clues toward a hidden world of stories.
        """,
        """
        And Then There Were None|Agatha Christie|B|272|9780062073488|1|Strangers arrive on an isolated island under troubling circumstances.
        The Murder of Roger Ackroyd|Agatha Christie|S|0||1|A village murder places familiar faces under a detective's scrutiny.
        Murder on the Orient Express|Agatha Christie|B|0||1|A murder on a snowbound train requires careful attention to its passengers.
        Gone Girl|Gillian Flynn|B|0||1|A disappearance exposes conflicting accounts of a troubled marriage.
        The Girl on the Train|Paula Hawkins|B|0||1|A commuter becomes entangled in the lives she observes from a train.
        The Silent Patient|Alex Michaelides|B|0||1|A therapist investigates the silence surrounding a violent crime.
        The Woman in the Window|A. J. Finn|B|0||1|An isolated observer questions a disturbing event across the street.
        The Thursday Murder Club|Richard Osman|S|0||1|Retired friends turn their curiosity toward a real investigation.
        The Guest List|Lucy Foley|B|0||1|A remote wedding brings old tensions into a charged gathering.
        The Hunting Party|Lucy Foley|B|0||1|A reunion in an isolated setting puts friendship under pressure.
        The Da Vinci Code|Dan Brown|B|0||1|A scholar follows a trail of symbols through an urgent investigation.
        The Hound of the Baskervilles|Arthur Conan Doyle|S|0||0|A detective investigates a family legend on a remote English moor.
        Rebecca|Daphne du Maurier|R|0||0|A new bride enters a household still shaped by her predecessor.
        The Talented Mr Ripley|Patricia Highsmith|R|0||0|An ambitious young man becomes absorbed by another person's life.
        The Secret History|Donna Tartt|R|0||0|A close-knit group of students forms around unusual intellectual ambitions.
        The Devotion of Suspect X|Keigo Higashino|S|0||0|A seemingly straightforward investigation encounters an intricate puzzle.
        The Girl with the Dragon Tattoo|Stieg Larsson|S|0||0|An investigator and a hacker examine a long-unsolved disappearance.
        Shutter Island|Dennis Lehane|B|0||0|Marshals arrive at an island institution to investigate a missing patient.
        Before I Go to Sleep|S. J. Watson|B|0||1|A woman builds a record of her life despite recurring memory loss.
        The Dry|Jane Harper|S|0||0|An investigator returns to a drought-stricken town and unresolved tensions.
        """,
        """
        Pride and Prejudice|Jane Austen|S|0||1|Social expectations and first impressions shape relationships in a provincial community.
        Jane Eyre|Charlotte Bronte|S|0||0|A young woman seeks independence, belonging and a life true to her convictions.
        Little Women|Louisa May Alcott|S|0||1|Four sisters grow through affection, ambition and changing circumstances.
        The Book Thief|Markus Zusak|S|0||1|A young reader finds companionship and meaning during wartime.
        All the Light We Cannot See|Anthony Doerr|R|0||1|Two young lives develop on different sides of occupied Europe.
        The Nightingale|Kristin Hannah|S|0||0|Two sisters face different choices in wartime France.
        The Kite Runner|Khaled Hosseini|S|0||0|A friendship and its aftermath shape a life across changing homelands.
        A Thousand Splendid Suns|Khaled Hosseini|S|0||0|Two women's lives become connected amid social and political upheaval.
        Pachinko|Min Jin Lee|R|0||0|Generations of a Korean family seek stability and belonging in Japan.
        Homegoing|Yaa Gyasi|S|0||1|Two family lines unfold across generations and continents.
        The Color Purple|Alice Walker|S|0||1|Letters trace a woman's search for voice, connection and freedom.
        Beloved|Toni Morrison|R|0||0|A family confronts the enduring presence of a painful past.
        The Remains of the Day|Kazuo Ishiguro|R|0||0|A butler revisits a life of service and the choices behind it.
        A Gentleman in Moscow|Amor Towles|R|0||0|A man builds a new life within the boundaries of a grand hotel.
        The Great Gatsby|F. Scott Fitzgerald|S|180|9780743273565|0|A newcomer observes wealth, longing and aspiration on Long Island.
        The Grapes of Wrath|John Steinbeck|R|0||0|A displaced family travels in search of work and dignity.
        To Kill a Mockingbird|Harper Lee|S|0||0|A child's perspective illuminates a community's conflicts and injustices.
        The Help|Kathryn Stockett|S|0||0|Women collaborate on a project that questions a divided social order.
        The Guernsey Literary and Potato Peel Pie Society|Mary Ann Shaffer and Annie Barrows|S|0||1|Letters connect a writer with an island community after wartime.
        The Pillars of the Earth|Ken Follett|S|0||0|The building of a cathedral draws together lives across medieval society.
        """,
        """
        Atomic Habits|James Clear|S|320|9780735211292|1|A practical framework explores how small repeated actions shape lasting change.
        Thinking, Fast and Slow|Daniel Kahneman|R|0||1|Two modes of thought offer a lens on judgement and decision-making.
        Deep Work|Cal Newport|S|0||0|An argument for concentrated work in an environment full of distractions.
        The Psychology of Money|Morgan Housel|S|0||1|Short essays examine the behaviour and expectations behind financial decisions.
        Man's Search for Meaning|Viktor E. Frankl|R|0||0|Personal experience and psychological reflection explore meaning under adversity.
        Meditations|Marcus Aurelius|R|0||1|Private reflections consider judgement, duty and the conduct of a life.
        The 7 Habits of Highly Effective People|Stephen R. Covey|S|0||0|A principles-based approach considers personal and interpersonal effectiveness.
        Influence|Robert B. Cialdini|S|0||0|Research and examples explore mechanisms of persuasion.
        The Power of Habit|Charles Duhigg|S|0||0|Stories and research examine the patterns behind habitual behaviour.
        Mindset|Carol S. Dweck|S|0||0|A psychological framework considers how beliefs about ability affect learning.
        Essentialism|Greg McKeown|S|0||1|A disciplined approach to prioritisation asks what truly deserves attention.
        Dare to Lead|Brene Brown|S|0||0|Leadership practices connect courage, vulnerability and difficult conversations.
        Leaders Eat Last|Simon Sinek|S|0||0|An account of how trust and shared responsibility shape organisations.
        Start with Why|Simon Sinek|S|0||0|A framework connects purpose with communication and organisational direction.
        Good to Great|Jim Collins|R|0||0|Organisational research considers the transition from competent to enduring performance.
        The Art of War|Sun Tzu|S|0||1|Concise strategic principles consider preparation, conflict and adaptability.
        The Prince|Niccolo Machiavelli|R|0||1|A historical political treatise examines power and governing choices.
        The Design of Everyday Things|Don Norman|S|0||0|A human-centred view explains the usability of everyday objects.
        Grit|Angela Duckworth|S|0||0|Research explores sustained interest and perseverance over time.
        Four Thousand Weeks|Oliver Burkeman|R|0||1|A reflection on finite time questions familiar approaches to productivity.
        """,
        """
        The Martian|Andy Weir|B|384|9780553418026|1|An astronaut applies ingenuity to survival far from Earth.
        Project Hail Mary|Andy Weir|B|0||0|A scientist confronts a mission whose purpose he must gradually understand.
        Dune|Frank Herbert|R|0||0|A desert world sits at the intersection of ecology, politics and power.
        Foundation|Isaac Asimov|S|0||0|A plan for the distant future begins during an empire's decline.
        The Hitchhiker's Guide to the Galaxy|Douglas Adams|B|0||1|An ordinary human finds himself travelling through an absurd universe.
        Ender's Game|Orson Scott Card|B|0||0|A gifted child enters a demanding programme of strategic training.
        1984|George Orwell|S|328|9780451524935|0|A man seeks private thought within a society of pervasive surveillance.
        Brave New World|Aldous Huxley|S|0||0|A regulated future society challenges familiar ideas of freedom and happiness.
        Fahrenheit 451|Ray Bradbury|B|0||0|A worker in a book-burning society begins to question his role.
        The Left Hand of Darkness|Ursula K. Le Guin|R|0||0|An envoy encounters a society that unsettles his assumptions about identity.
        The Dispossessed|Ursula K. Le Guin|R|0||0|A physicist moves between worlds organised around different social ideals.
        Do Androids Dream of Electric Sheep?|Philip K. Dick|S|0||0|A hunter of artificial humans confronts questions about empathy and personhood.
        Neuromancer|William Gibson|B|0||0|A damaged hacker becomes involved in a dangerous networked undertaking.
        Snow Crash|Neal Stephenson|B|0||0|A courier and hacker investigate a threat spanning physical and virtual worlds.
        The Three-Body Problem|Liu Cixin|R|0||0|Scientific puzzles and historical events open onto a larger cosmic question.
        Children of Time|Adrian Tchaikovsky|S|0||0|A distant planet develops along an unexpected evolutionary path.
        Dark Matter|Blake Crouch|B|0||1|A physicist finds himself questioning the boundaries of his familiar life.
        Recursion|Blake Crouch|B|0||1|Investigations into memory lead toward unsettling questions about reality.
        Station Eleven|Emily St. John Mandel|R|0||0|Travellers preserve art and human connection after societal disruption.
        Never Let Me Go|Kazuo Ishiguro|R|0||0|A narrator revisits friendships formed within an unusual childhood institution.
        """
    )

    val books: List<BookVolume> = groups.flatMapIndexed { group, text ->
        val style = BookThemeStyle.entries[group]
        text.trimIndent().lines().filter { it.isNotBlank() }.mapIndexed { index, line ->
            val fields = line.split('|')
            require(fields.size == 7) { "Invalid seed record: $line" }
            val pace = when (fields[2]) {
                "B" -> Pace.BREAKNECK
                "S" -> Pace.STEADY
                "R" -> Pace.RELAXED
                else -> error("Unknown seed pacing")
            }
            val base = when (style) {
                BookThemeStyle.FICTION_MAGIC -> listOf(90.0, 68.0, 91.0, 64.0)
                BookThemeStyle.THRILLERS_TWISTS -> listOf(67.0, 90.0, 79.0, 68.0)
                BookThemeStyle.EMOTIONAL_HISTORICAL -> listOf(63.0, 66.0, 85.0, 94.0)
                BookThemeStyle.LEADERSHIP_MIND -> listOf(72.0, 94.0, 42.0, 76.0)
                BookThemeStyle.SCIFI_BIG_IDEAS -> listOf(95.0, 88.0, 83.0, 57.0)
                BookThemeStyle.FICTION, BookThemeStyle.SELF_HELP, BookThemeStyle.PSYCHOLOGY, BookThemeStyle.MENTALISM ->
                    ReadingDnaEngine.genreTraits(style).values().take(4)
            }
            BookVolume(
                id = "top100-$group-$index", title = fields[0], author = fields[1], style = style,
                pacing = pace, pages = fields[3].toInt().takeIf { it > 0 }, isbn = fields[4],
                shortChapterFriendly = fields[5] == "1", synopsis = fields[6],
                traits = ReadingDna.from(base + when (pace) {
                    Pace.BREAKNECK -> 92.0
                    Pace.STEADY -> 65.0
                    Pace.RELAXED -> 35.0
                }),
                whyMatch = "A curated ${style.label.lowercase()} choice with ${pace.label.lowercase()} pacing."
            )
        }
    }.also { books ->
        require(books.size == 100)
        require(books.groupingBy { it.style }.eachCount().values.all { it == 20 })
    }
}
