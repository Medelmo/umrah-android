package de.elmouddene.umrah.core

/** Ein Text in beiden Sprachen der App. */
data class Bi(val de: String, val ar: String) {
    fun get(arabic: Boolean) = if (arabic) ar else de
}

/** Ein Bittgebet: arabischer Wortlaut, Umschrift und Bedeutung, immer mit Fundstelle. */
data class Dua(val occasion: Bi, val arabic: String, val latin: String, val meaning: String, val source: Bi)

/** Ein Hinweis fuer eine bestimmte Gruppe. */
data class Tip(val kind: Kind, val text: Bi) {
    enum class Kind { WHEELCHAIR, CHILDREN, WOMEN, SCHOOLS, GOOD_TO_KNOW }
}

enum class GuideScene { IHRAM, MIQAT, KAABA, TAWAF, ZAMZAM, SAI, HAIR }

data class GuideStep(
    val id: String, val scene: GuideScene, val title: Bi, val short: Bi, val actions: List<Bi>,
    val duas: List<Dua> = emptyList(), val tips: List<Tip> = emptyList(), val sources: List<String>,
)

/** Zaehlt die 7 Runden des Tawaf oder die 7 Strecken des Sa'i. Bleibt immer zwischen 0 und 7. */
data class RoundCounter(val done: Int = 0) {
    init { require(done in 0..TOTAL) }
    val complete get() = done == TOTAL
    val left get() = TOTAL - done
    fun next() = if (complete) this else RoundCounter(done + 1)
    fun back() = if (done == 0) this else RoundCounter(done - 1)

    /** Sa'i beginnt an Safa: Nach einer ungeraden Zahl von Strecken steht man an Marwa. */
    val atMarwa get() = done % 2 == 1

    companion object {
        const val TOTAL = 7
        fun of(saved: Int) = RoundCounter(saved.coerceIn(0, TOTAL))
    }
}

/**
 * Der Leitfaden fuer die Umrah. Bewusst knapp, weil er unterwegs gelesen wird. Wo sich die vier Rechtsschulen
 * unterscheiden, steht das dabei, die App entscheidet nichts. Nach Aenderungen: Wortlaut an der Fundstelle pruefen.
 */
object Guide {
    private const val PLANNER = "hajjumrahplanner.com/umrah-guide"

    private val talbiyah = Dua(
        Bi("Talbiya", "التلبية"),
        "لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لَا شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لَا شَرِيكَ لَكَ",
        "Labbayka llāhumma labbayk, labbayka lā sharīka laka labbayk, inna l-ḥamda wa-n-niʿmata laka wa-l-mulk, lā sharīka lak.",
        "Hier bin ich, o Allah, hier bin ich. Hier bin ich, Du hast keinen Teilhaber, hier bin ich. Lob, Gnade und Herrschaft gehören Dir. Du hast keinen Teilhaber.",
        Bi("Sahih al-Bukhari 1549", "صحيح البخاري 1549"),
    )

    val steps: List<GuideStep> = listOf(
        GuideStep(
            "ihram", GuideScene.IHRAM, Bi("Vorbereiten und Ihram anlegen", "الاستعداد ولبس الإحرام"),
            Bi("Vor dem Miqat waschen, umziehen und bereit sein.", "الاغتسال ولبس الإحرام قبل الميقات."),
            listOf(
                Bi("Nägel schneiden, Körperpflege, dann Ghusl (Ganzkörperwaschung). Geht das nicht, genügt Wudu.", "تقليم الأظافر والنظافة ثم الاغتسال، ومن لم يستطع فالوضوء يكفي."),
                Bi("Männer: zwei ungenähte Tücher, Sandalen, keine Kopfbedeckung.", "الرجل: إزار ورداء غير مخيطين ونعلان، دون غطاء للرأس."),
                Bi("Frauen: normale, bedeckende Kleidung in jeder Farbe.", "المرأة: لباسها المعتاد الساتر بأي لون."),
                Bi("Bei direktem Flug nach Dschidda am besten schon zu Hause, am Flughafen oder beim Umsteigen umziehen. An Bord ist es eng.", "عند السفر المباشر إلى جدة الأفضل لبس الإحرام في البيت أو المطار، فالمكان في الطائرة ضيق."),
            ),
            tips = listOf(
                Tip(Tip.Kind.GOOD_TO_KNOW, Bi("Die Kleidung allein ist noch kein Ihram. Er beginnt erst mit der Absicht am Miqat.", "لبس الإحرام وحده ليس دخولا في النسك، بل يبدأ بالنية عند الميقات.")),
                Tip(Tip.Kind.WOMEN, Bi("Im Hadith heißt es: im Ihram kein Gesichtsschleier (Niqab) und keine Handschuhe. Die hanafitische Schule erlaubt Handschuhe.", "ورد في الحديث: لا تنتقب المحرمة ولا تلبس القفازين. وأجاز الحنفية القفازين.")),
                Tip(Tip.Kind.WOMEN, Bi("Auch während der Periode kann man in den Ihram eintreten. Der Tawaf wartet bis nach dem Ghusl.", "يجوز للحائض أن تحرم، وتؤخر الطواف حتى تطهر وتغتسل.")),
                Tip(Tip.Kind.CHILDREN, Bi("Eine Frau fragte den Propheten ﷺ, ob auch ihr Kind die Pilgerfahrt (Hadsch) machen könne. Er sagte: „Ja, und du bekommst Lohn dafür.“", "رفعت امرأة صبيا إلى النبي ﷺ فقالت: ألهذا حج؟ قال: «نعم ولك أجر».")),
            ),
            sources = listOf(PLANNER, "Sahih al-Bukhari 1838", "Sahih al-Bukhari 305", "Sahih Muslim 1336a"),
        ),
        GuideStep(
            "miqat", GuideScene.MIQAT, Bi("Absicht und Talbiya am Miqat", "النية والتلبية عند الميقات"),
            Bi("Vor dem Überfliegen des Miqat in den Ihram eintreten.", "الدخول في الإحرام قبل تجاوز الميقات."),
            listOf(
                Bi("Im Herzen die Absicht fassen, die Umrah zu vollziehen. Man kann sie auch aussprechen.", "انو العمرة بقلبك، ويجوز التلفظ بها."),
                Bi("Danach die Talbiya sprechen: Männer laut, Frauen leise.", "ثم لبّ: الرجل يرفع صوته والمرأة تسر."),
                Bi("Das muss geschehen, bevor das Flugzeug den Miqat überquert. In Dschidda ist es dafür zu spät.", "يجب ذلك قبل أن تعبر الطائرة الميقات، فعند الهبوط في جدة يكون قد فات."),
                Bi("Nicht auf die Durchsage verlassen und lieber etwas früher beginnen.", "لا تعتمد على إعلان الطائرة، وابدأ قبل ذلك بقليل."),
            ),
            duas = listOf(
                Dua(
                    Bi("Absicht zur Umrah", "نية العمرة"), "لَبَّيْكَ اللَّهُمَّ عُمْرَةً", "Labbayka llāhumma ʿumrah.",
                    "Hier bin ich, o Allah, zur Umrah.", Bi("Üblicher Wortlaut, $PLANNER", "صيغة متداولة، $PLANNER"),
                ),
                talbiyah,
            ),
            tips = listOf(
                Tip(Tip.Kind.GOOD_TO_KNOW, Bi("Ab jetzt gilt: kein Parfüm, auch keine parfümierte Seife. Haare und Nägel nicht schneiden. Männer: nichts Genähtes, Kopf frei.", "من الآن: لا طيب ولا صابون معطر، ولا قص للشعر والأظافر، وللرجال لا مخيط ولا غطاء للرأس.")),
                Tip(Tip.Kind.SCHOOLS, Bi("Ende der Talbiya: Hanafiten, Schafiiten und Hanbaliten mit Beginn des Tawaf. Malikiten an der Grenze des Haram.", "تنقطع التلبية عند بدء الطواف عند الحنفية والشافعية والحنابلة، وعند حدود الحرم عند المالكية لمن أحرم من الميقات.")),
            ),
            sources = listOf(PLANNER, "Sahih al-Bukhari 1549"),
        ),
        GuideStep(
            "haram", GuideScene.KAABA, Bi("Die Haram-Moschee betreten", "دخول المسجد الحرام"),
            Bi("In Ruhe ankommen, mit Wudu und dem rechten Fuß eintreten.", "الوصول بهدوء، والدخول على وضوء بالرجل اليمنى."),
            listOf(
                Bi("Nach der Reise darf man zuerst im Hotel ausruhen. Der Ihram gilt weiter.", "يجوز الاستراحة في الفندق أولا مع البقاء على الإحرام."),
                Bi("Einen Treffpunkt außerhalb der Moschee ausmachen und fotografieren.", "اتفقوا على نقطة لقاء خارج المسجد وصوروها."),
                Bi("Mit dem rechten Fuß eintreten und das Bittgebet sprechen.", "ادخل بالرجل اليمنى وقل الدعاء."),
                Bi("Beim ersten Blick auf die Kaaba an einem freien Platz stehen bleiben und Bittgebete sprechen.", "عند رؤية الكعبة قف في مكان لا يعيق أحدا وادع بما شئت."),
            ),
            duas = listOf(
                Dua(
                    Bi("Beim Betreten der Moschee", "عند دخول المسجد"), "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
                    "Allāhumma ftaḥ lī abwāba raḥmatik.", "O Allah, öffne mir die Tore Deiner Barmherzigkeit.", Bi("Sahih Muslim 713a", "صحيح مسلم 713"),
                ),
                Dua(
                    Bi("Beim Verlassen der Moschee", "عند الخروج من المسجد"), "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
                    "Allāhumma innī asʾaluka min faḍlik.", "O Allah, ich bitte Dich um Deine Huld.", Bi("Sahih Muslim 713a", "صحيح مسلم 713"),
                ),
            ),
            tips = listOf(
                Tip(Tip.Kind.WHEELCHAIR, Bi("Schon am Eingang das Personal fragen, welcher Weg und welche Ebene für Rollstühle offen sind. Das ändert sich je nach Andrang.", "اسأل الموظفين عند المدخل عن المسار والطابق المتاحين للكراسي المتحركة، فذلك يتغير حسب الزحام.")),
                Tip(Tip.Kind.CHILDREN, Bi("Jedem Kind eine Telefonnummer mitgeben, bevor ihr hineingeht.", "ضعوا رقم هاتف مع كل طفل قبل الدخول.")),
            ),
            sources = listOf(PLANNER, "Sahih Muslim 713a"),
        ),
        GuideStep(
            "tawaf", GuideScene.TAWAF, Bi("Tawaf: 7 Runden", "الطواف: 7 أشواط"),
            Bi("7 Runden gegen den Uhrzeigersinn, die Kaaba immer links.", "7 أشواط عكس عقارب الساعة والكعبة عن يسارك."),
            listOf(
                Bi("Start auf Höhe des Schwarzen Steins. Ein grünes Licht an der Wand gegenüber zeigt die Linie.", "ابدأ بمحاذاة الحجر الأسود، ويدل عليه ضوء أخضر على الجدار المقابل."),
                Bi("Zum Stein zeigen und „Bismillah, Allahu akbar“ sagen. Nicht drängeln, Berühren ist nicht nötig.", "أشر إلى الحجر وقل: بسم الله والله أكبر. لا تزاحم، فلمسه ليس شرطا."),
                Bi("Außen um den Hijr Ismail (Halbkreis) gehen. Innen hindurch zählt die Runde nicht.", "طف من خارج حجر إسماعيل، فمن دخل منه لا يحسب له الشوط."),
                Bi("Unterwegs frei beten, in jeder Sprache. Für einzelne Runden ist kein Bittgebet vorgeschrieben.", "ادع بما شئت وبأي لغة، فلا يوجد دعاء خاص بكل شوط."),
                Bi("Wieder auf Höhe des Steins ist eine Runde fertig. „Allahu akbar“ und weiter.", "عند محاذاة الحجر مرة أخرى يتم الشوط، فكبر وواصل."),
            ),
            duas = listOf(
                Dua(
                    Bi("Zwischen jemenitischer Ecke und Schwarzem Stein", "بين الركن اليماني والحجر الأسود"),
                    "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                    "Rabbanā ātinā fi d-dunyā ḥasanatan wa-fi l-ākhirati ḥasanatan wa-qinā ʿadhāba n-nār.",
                    "Unser Herr, gib uns im Diesseits Gutes und im Jenseits Gutes und bewahre uns vor der Strafe des Feuers.",
                    Bi("Koran 2:201, Sunan Abi Dawud 1892", "البقرة 201، سنن أبي داود 1892"),
                ),
            ),
            tips = listOf(
                Tip(Tip.Kind.WHEELCHAIR, Bi("Umm Salama war krank und durfte reitend hinter den Leuten den Tawaf machen. Wer nicht gehen kann, darf den Rollstuhl benutzen.", "اشتكت أم سلمة فقال لها النبي ﷺ: «طوفي من وراء الناس وأنت راكبة». ومن عجز عن المشي فله استعمال الكرسي المتحرك.")),
                Tip(Tip.Kind.WHEELCHAIR, Bi("Auf den oberen Ebenen ist jede Runde deutlich länger. Zeit und Pausen einplanen.", "الشوط في الطوابق العليا أطول بكثير، فخصصوا وقتا للراحة.")),
                Tip(Tip.Kind.GOOD_TO_KNOW, Bi("Verzählt? Nur die Runden zählen, bei denen du sicher bist. Beginnt das Gebet, Stelle merken, mitbeten, danach weiter.", "إن شككت فابن على العدد المتيقن. وإذا أقيمت الصلاة فصل ثم أكمل من حيث توقفت.")),
                Tip(Tip.Kind.SCHOOLS, Bi("Männer lassen die rechte Schulter frei und gehen die ersten 3 Runden zügig, wenn Platz ist. Malikiten lassen beide Schultern bedeckt.", "يكشف الرجل كتفه الأيمن ويرمل في الأشواط الثلاثة الأولى إن تيسر، وعند المالكية يبقى الكتفان مغطيين.")),
                Tip(Tip.Kind.SCHOOLS, Bi("Wudu ist nötig. Geht er verloren: Hanafiten und Schafiiten setzen fort, Malikiten und Hanbaliten beginnen neu.", "الطهارة لازمة. فمن أحدث: يكمل عند الحنفية والشافعية، ويستأنف عند المالكية والحنابلة.")),
            ),
            sources = listOf(PLANNER, "Sahih al-Bukhari 1613", "Sahih al-Bukhari 1619", "Sunan Abi Dawud 1892"),
        ),
        GuideStep(
            "maqam", GuideScene.KAABA, Bi("2 Rak'a nach dem Tawaf", "ركعتا الطواف"),
            Bi("Wenn möglich hinter dem Maqam Ibrahim, sonst überall in der Moschee.", "خلف مقام إبراهيم إن تيسر، وإلا ففي أي مكان من المسجد."),
            listOf(
                Bi("Schultern bedecken und aus dem Strom der Pilger heraustreten.", "غط كتفيك وابتعد عن طريق الطائفين."),
                Bi("2 Rak'a beten: nach der Fatiha in der ersten Sure 109, in der zweiten Sure 112.", "صل ركعتين: سورة الكافرون في الأولى والإخلاص في الثانية بعد الفاتحة."),
                Bi("Danach Zeit für eigene Bittgebete nehmen.", "ثم ادع بما شئت."),
            ),
            duas = listOf(
                Dua(
                    Bi("Auf dem Weg zum Maqam", "عند التوجه إلى المقام"), "وَاتَّخِذُوا مِنْ مَقَامِ إِبْرَاهِيمَ مُصَلًّى",
                    "Wa-ttakhidhū min maqāmi Ibrāhīma muṣallā.", "Und nehmt die Stätte Abrahams als Gebetsplatz.", Bi("Koran 2:125", "البقرة 125"),
                ),
            ),
            tips = listOf(
                Tip(Tip.Kind.SCHOOLS, Bi("Nach Fajr oder Asr: Hanafiten und Malikiten warten bis nach Sonnenaufgang oder Maghrib. Schafiiten und Hanbaliten beten sofort.", "بعد الفجر أو العصر: ينتظر الحنفية والمالكية حتى تطلع الشمس أو بعد المغرب، ويصلي الشافعية والحنابلة مباشرة.")),
            ),
            sources = listOf(PLANNER, "quran.com/2/125", "Sunan Abi Dawud 1905"),
        ),
        GuideStep(
            "zamzam", GuideScene.ZAMZAM, Bi("Zamzam trinken", "شرب ماء زمزم"),
            Bi("Trinken, ausruhen, Bittgebete sprechen.", "اشرب واسترح وادع."),
            listOf(
                Bi("Spender stehen in der ganzen Moschee, auch rund um den Platz an der Kaaba.", "توجد حافظات زمزم في كل أنحاء المسجد وحول المطاف."),
                Bi("„Bismillah“ sagen, in drei Zügen trinken, danach „Alhamdulillah“.", "سم الله واشرب على ثلاث مرات ثم احمد الله."),
                Bi("Jetzt ist ein guter Moment für eine Pause vor dem Sa'i.", "هذا وقت مناسب للراحة قبل السعي."),
            ),
            tips = listOf(Tip(Tip.Kind.SCHOOLS, Bi("Malikiten sollen die Pause vor dem Sa'i kurz halten, außer es gibt einen Grund.", "عند المالكية لا يطال الفصل بين الطواف والسعي إلا لعذر."))),
            sources = listOf(PLANNER),
        ),
        GuideStep(
            "sai", GuideScene.SAI, Bi("Sa'i: 7 Strecken", "السعي: 7 أشواط"),
            Bi("Start an Safa, Ende an Marwa. Hin ist 1, zurück ist 2.", "البداية من الصفا والنهاية بالمروة، الذهاب شوط والرجوع شوط."),
            listOf(
                Bi("An Safa zur Kaaba wenden, Hände heben, Allah preisen. Das Gebet unten dreimal, dazwischen eigene Bittgebete.", "على الصفا استقبل الكعبة وارفع يديك وقل الذكر أدناه ثلاثا، وادع بينها."),
                Bi("Nach Marwa gehen. Zwischen den grünen Lichtern laufen Männer etwas schneller, wenn Platz ist.", "امش إلى المروة، ويسرع الرجال بين العلمين الأخضرين إن تيسر."),
                Bi("An Marwa dasselbe wie an Safa. Das ist Strecke 1.", "افعل على المروة مثل ما فعلت على الصفا، وهذا شوط."),
                Bi("Die 7. Strecke endet an Marwa.", "ينتهي الشوط السابع عند المروة."),
            ),
            duas = listOf(
                Dua(
                    Bi("Einmal, beim Hinaufgehen zu Safa", "مرة واحدة عند الاقتراب من الصفا"), "إِنَّ الصَّفَا وَالْمَرْوَةَ مِنْ شَعَائِرِ اللَّهِ",
                    "Inna ṣ-ṣafā wa-l-marwata min shaʿāʾiri llāh.", "Safa und Marwa gehören zu den Zeichen Allahs.",
                    Bi("Koran 2:158, Sunan Abi Dawud 1905", "البقرة 158، سنن أبي داود 1905"),
                ),
                Dua(
                    Bi("Auf Safa und auf Marwa, dreimal", "على الصفا والمروة، ثلاث مرات"),
                    "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ يُحْيِي وَيُمِيتُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ، أَنْجَزَ وَعْدَهُ، وَنَصَرَ عَبْدَهُ، وَهَزَمَ الْأَحْزَابَ وَحْدَهُ",
                    "Lā ilāha illa llāhu waḥdahu lā sharīka lah, lahu l-mulku wa-lahu l-ḥamd, yuḥyī wa-yumīt, wa-huwa ʿalā kulli shayʾin qadīr. Lā ilāha illa llāhu waḥdah, anjaza waʿdah, wa-naṣara ʿabdah, wa-hazama l-aḥzāba waḥdah.",
                    "Es gibt keinen Gott außer Allah allein, ohne Teilhaber. Ihm gehören Herrschaft und Lob. Er gibt Leben und Tod und hat Macht über alles. Es gibt keinen Gott außer Allah allein. Er hat Sein Versprechen erfüllt, Seinem Diener geholfen und die Verbündeten allein besiegt.",
                    Bi("Sunan Abi Dawud 1905", "سنن أبي داود 1905"),
                ),
            ),
            tips = listOf(
                Tip(Tip.Kind.WHEELCHAIR, Bi("Insgesamt sind es etwa 2,8 km. Wer nicht gehen kann, darf fahren: das Personal nach Rollstühlen und Elektrowagen fragen.", "المسافة نحو 2.8 كم. ومن عجز عن المشي فله الركوب، واسألوا الموظفين عن الكراسي والعربات الكهربائية.")),
                Tip(Tip.Kind.GOOD_TO_KNOW, Bi("Verzählt? An Marwa ist die Zahl immer ungerade, an Safa immer gerade.", "إن نسيت العدد: عند المروة يكون العدد فرديا وعند الصفا زوجيا.")),
                Tip(Tip.Kind.WOMEN, Bi("Beginnt die Periode erst nach dem Tawaf, darf man den Sa'i trotzdem machen.", "من حاضت بعد إتمام الطواف فلها أن تسعى.")),
            ),
            sources = listOf(PLANNER, "quran.com/2/158", "Sunan Abi Dawud 1905"),
        ),
        GuideStep(
            "hair", GuideScene.HAIR, Bi("Haare kürzen, fertig", "الحلق أو التقصير"),
            Bi("Damit endet der Ihram, die Umrah ist vollzogen.", "به ينتهي الإحرام وتتم العمرة."),
            listOf(
                Bi("Männer: rasieren oder rundherum mindestens eine Fingerkuppe kürzen. Rasieren ist besser.", "الرجل: يحلق أو يقصر من جميع رأسه قدر أنملة، والحلق أفضل."),
                Bi("Frauen: an einem privaten Ort die Haarspitzen etwas mehr als eine Fingerkuppe kürzen.", "المرأة: تقصر من أطراف شعرها أكثر من أنملة بقليل في مكان خاص."),
                Bi("Danach ist alles wieder erlaubt. Möge Allah eure Umrah annehmen.", "بعد ذلك يحل كل ما حرم بالإحرام. تقبل الله عمرتكم."),
            ),
            tips = listOf(
                Tip(Tip.Kind.GOOD_TO_KNOW, Bi("Friseure gibt es in den Einkaufszentren und Hotels rund um die Moschee. Vorher einen Treffpunkt ausmachen.", "يوجد حلاقون في المراكز التجارية والفنادق حول المسجد، واتفقوا على مكان اللقاء.")),
                Tip(Tip.Kind.SCHOOLS, Bi("Das Mindestmaß ist verschieden. Rundherum eine Fingerkuppe erfüllt es in allen vier Schulen.", "يختلف القدر المجزئ بين المذاهب، والتقصير من جميع الرأس قدر أنملة يكفي عند الجميع.")),
            ),
            sources = listOf(PLANNER, "Sahih al-Bukhari 1727"),
        ),
    )
}
