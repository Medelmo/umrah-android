package de.elmouddene.umrah.core

/** Mitgelieferte Checklisten. Nur allgemeine Punkte, nie etwas aus einer echten Reise. Die ids duerfen sich nie aendern. */
object Templates {
    private class T(val key: String, val title: Bi, vararg val items: Bi)
    private infix fun String.ar(o: String) = Bi(this, o)

    private val lists = listOf(
        T(
            "docs", "Dokumente" ar "المستندات",
            "Reisepässe" ar "جوازات السفر", "Visa" ar "التأشيرات", "Flugtickets und Bordkarten" ar "تذاكر الطيران وبطاقات الصعود",
            "Hotelbestätigungen" ar "تأكيدات الفنادق", "Zugtickets" ar "تذاكر القطار", "Versicherungsnachweise" ar "وثائق التأمين",
            "Impfnachweise" ar "شهادات التطعيم", "Genehmigungen in Nusuk" ar "التصاريح في نسك", "Alles einmal auf Papier" ar "نسخة ورقية من كل شيء",
        ),
        T(
            "meds", "Medikamente" ar "الأدوية",
            "Dauermedikamente" ar "الأدوية الدائمة", "Rezepte oder Arztbericht dazu" ar "الوصفات أو التقرير الطبي", "Alles in der Originalverpackung" ar "كل دواء في عبوته الأصلية",
            "Fieber und Schmerzen, Erwachsene" ar "خافض حرارة ومسكن للكبار", "Fieber und Schmerzen, Kinder" ar "خافض حرارة ومسكن للأطفال",
            "Durchfall und Elektrolyte" ar "علاج الإسهال ومحلول الأملاح", "Pflaster und Desinfektion" ar "لاصقات ومعقم", "Sonnenschutz" ar "واقي الشمس", "Mückenschutz" ar "طارد البعوض",
        ),
        T(
            "food", "Lebensmittel mitnehmen" ar "أطعمة نأخذها معنا",
            "Nur verpackt und beschriftet" ar "مغلفة وعليها ملصق فقط", "Riegel und Kekse" ar "ألواح وبسكويت", "Trockenobst und Nüsse" ar "فواكه مجففة ومكسرات", "Vertraute Snacks für die Kinder" ar "وجبات خفيفة يحبها الأطفال",
        ),
        T(
            "shop", "Vor Ort kaufen" ar "نشتريه هناك",
            "Wasser in Flaschen" ar "ماء معبأ", "Obst" ar "فواكه", "Milch" ar "حليب", "Brot" ar "خبز", "Windeln" ar "حفاضات", "Feuchttücher" ar "مناديل مبللة",
        ),
        T(
            "clothes", "Kleidung" ar "الملابس",
            "Ihram" ar "ملابس الإحرام", "Sandalen und bequeme Schuhe" ar "صنادل وأحذية مريحة", "Wechselkleidung für die Kinder" ar "ملابس إضافية للأطفال", "Leichte Jacke für klimatisierte Räume" ar "سترة خفيفة للأماكن المكيفة",
        ),
        T(
            "tech", "Technik" ar "الأجهزة",
            "Ladegeräte und Kabel" ar "الشواحن والكابلات", "Adapter Typ G" ar "محول كهرباء من النوع G", "Powerbank ins Handgepäck" ar "البطارية المتنقلة في حقيبة اليد", "Kopfhörer" ar "سماعات", "eSIM oder SIM-Karte" ar "شريحة eSIM أو شريحة عادية", "Offline-Karten laden" ar "تنزيل الخرائط للاستخدام دون إنترنت",
        ),
        T(
            "kids", "Mobilität und Kinder" ar "التنقل والأطفال",
            "Rollstuhl geprüft, Werkzeug dabei" ar "فحص الكرسي المتحرك وأخذ العدة", "Kinderwagen" ar "عربة الأطفال", "Armband mit Telefonnummer" ar "سوار عليه رقم الهاتف", "Aktuelles Foto jedes Kindes" ar "صورة حديثة لكل طفل",
        ),
        T(
            "week", "7 Tage vorher" ar "قبل 7 أيام",
            "Reisehinweise des Auswärtigen Amts prüfen" ar "مراجعة تحذيرات السفر الرسمية", "Hilfe für Zug und Flug bestätigen" ar "تأكيد المساعدة في القطار والطائرة", "Alle Dokumente im Flugmodus öffnen" ar "فتح كل المستندات في وضع الطيران",
            "Reservepaket aufs zweite Handy" ar "نقل الحزمة الاحتياطية إلى الهاتف الثاني", "Ausdrucke ins Handgepäck" ar "وضع النسخ الورقية في حقيبة اليد",
        ),
        T(
            "leave", "Abreisetag" ar "يوم السفر",
            "Reisepässe griffbereit" ar "جوازات السفر في متناول اليد", "Handys geladen" ar "شحن الهواتف", "Medikamente im Handgepäck" ar "الأدوية في حقيبة اليد", "Fenster zu, Strom und Wasser aus" ar "إغلاق النوافذ والكهرباء والماء", "Schlüssel" ar "المفاتيح",
        ),
        T(
            "return", "Rückreise" ar "رحلة العودة",
            "Reisepässe" ar "جوازات السفر", "Zamzam-Regel der Airline prüfen" ar "مراجعة قواعد شركة الطيران لماء زمزم", "Hotelrechnung" ar "فاتورة الفندق", "Ladegeräte aus allen Steckdosen" ar "أخذ الشواحن من كل المقابس", "Medikamente" ar "الأدوية", "Safe geleert" ar "تفريغ الخزنة",
        ),
    )

    val entries: List<TripEntry> = lists.flatMapIndexed { i, l ->
        listOf(TripEntry("tpl-${l.key}", EntryKind.LIST, rank = i)) +
            l.items.indices.map { TripEntry("tpl-${l.key}-${it + 1}", EntryKind.ITEM, parent = "tpl-${l.key}", rank = it) }
    }

    private val texts: Map<String, Bi> = lists.flatMap { l -> listOf("tpl-${l.key}" to l.title) + l.items.mapIndexed { i, b -> "tpl-${l.key}-${i + 1}" to b } }.toMap()
    fun text(id: String): Bi? = texts[id]
}
