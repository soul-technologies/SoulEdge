package com.soultechnologies.souledge.core

/**
 * The walkthrough. It is a list of things to DO, not a list of pages to read: each
 * step has a milestone, and a step is only behind him once the app has seen the
 * thing itself happen. Nothing here knows about screens or buttons, so the whole of
 * it can be tested without a phone.
 */
enum class GuideMilestone {
    PROJECT,
    ROOM_BY_HAND,
    ROOM_BY_WORDS,
    CEILING,
    SPOT_LINE,
    PRICES,
    THREE_D,
    EXPORT
}

data class GuideStep(
    val milestone: GuideMilestone,
    /** What to do, in one line. */
    val ar: String,
    val en: String,
    /** Why this step matters to the price or the drawing. */
    val whyAr: String = "",
    val whyEn: String = "",
    /** What he should see when it worked, so he can tell it worked. */
    val seeAr: String = "",
    val seeEn: String = ""
)

/** One beat of the "show me" animation: what to say and where to look. */
data class GuideBeat(
    val ar: String,
    val en: String,
    /** 0 = the top bar, 1 = the middle of the screen, 2 = the bottom bar. */
    val zone: Int
)

object Guide {

    /** A sample job from an empty screen to a drawing he can send. */
    val steps: List<GuideStep> = listOf(
        GuideStep(
            GuideMilestone.PROJECT,
            "دوس «مشروع جديد» وسمّيه باسم الشغل",
            "Tap New job and name it",
            "كل شغل في مشروع لوحده: لما ترجع له بعد أسبوع تلاقي مقاساته وأسعاره زي ما سيبتها.",
            "Every job is its own project: come back in a week and its sizes and prices are still there.",
            "هتلاقي المشروع فتح على شاشة الشكل، وفيه شكل واحد فاضي اسمه «شكل 1» مستني مقاسه.",
            "The project opens on a shape screen with one empty shape called «شكل 1» waiting for its size."
        ),
        GuideStep(
            GuideMilestone.ROOM_BY_HAND,
            "ارسم الأوضة بإيدك: من «الشكل» دوس «ارسم بإيدك»",
            "Draw the room by hand",
            "الرسمة اللي بإيدك بتاخد شكل الأوضة الحقيقي، مش مستطيل تقريبي، والمساحة بتتحسب من النقط اللي حطيتها.",
            "Your own drawing takes the real shape of the room, not an approximate rectangle, and the area is read from the points you put down.",
            "هتلاقي الشكل بقى على مقاس رسمتك، والمساحة والمحيط اتغيروا تحت، والزوايا اللي رسمتها بانت.",
            "The shape takes your drawing's outline, the area and perimeter change underneath, and the corners you drew show."
        ),
        GuideStep(
            GuideMilestone.ROOM_BY_WORDS,
            "أو قول المقاس: «سقف ٤ في ٣»",
            "Or say the size",
            "لو المقاس معاك بالكلام، قوله وهيتحول لشكل. التطبيق بيوريك اللي فهمه قبل ما يرسم، عشان مفيش رقم يتحسب غلط.",
            "If the size is in your head, say it and it becomes a shape. The app shows what it understood before it draws, so no number is used wrong.",
            "هتشوف بطاقة فيها اللي فهمه: النوع والمقاس بالمتر، وزرار «ارسم». مفيش شكل بيتولد غير لما تدوس عليه.",
            "A card shows what it understood - the type and the size in metres - with a «Draw» button. No shape is born until you tap it."
        ),
        GuideStep(
            GuideMilestone.CEILING,
            "ضيف سقف فلات للشغل",
            "Add a flat ceiling",
            "السقف هو أكبر بند في الفاتورة: مساحته هي اللي بتحدد الجبس والأوميجا والتعليق.",
            "The ceiling is the biggest line on the invoice: its area sets the board, the omega and the suspension.",
            "هتلاقي شكل جديد على الرسمة بلون مختلف، ومساحته بانت في الكارت، وكلفة المواد زادت تحت.",
            "A new shape appears in a different colour, its area shows in the card, and the material cost underneath goes up."
        ),
        GuideStep(
            GuideMilestone.SPOT_LINE,
            "ضيف بيت نور للخط",
            "Add a spot line",
            "بيت النور بيتحسب بالطول مش بالمساحة، ولو نسيته هتشتري بروفايل أقل من اللي هتحتاجه.",
            "A spot line is counted by length, not by area. Miss it and you buy less profile than the job needs.",
            "هتلاقي الشكل اتحسب بالمتر الطولي في الكميات، ومكتوب جنبه طوله.",
            "The shape is counted in running metres in the quantities, with its length written beside it."
        ),
        GuideStep(
            GuideMilestone.PRICES,
            "ظبّط سعر المتر في «أسعارك»",
            "Set the metre price",
            "السعر اللي هنا هو اللي بيطلع منه العرض. غيّر سعر خامة واحدة وشوف الفرق في العرض على طول.",
            "The price here is what the quote is built from. Change one material's price and watch the quote move.",
            "هتلاقي السعر اتغير في شاشة العرض، ومجموع الخامات والربح اتحسبوا من جديد لوحدهم.",
            "The quote changes, and the materials total and the profit are worked out again by themselves."
        ),
        GuideStep(
            GuideMilestone.THREE_D,
            "شوف الشغل كله 3D",
            "See the whole job in 3D",
            "قبل ما تسعّر، شوف الشغل واقف: بيت النور نازل كام، والقاطع واصل لفين. الغلط هنا بيتلحق قبل ما تبنيه.",
            "Before you price it, look at the job standing up: how far the cove drops, where the partition lands. A mistake here is caught before you build it.",
            "هتشوف الشغل مجسّم في نص الشاشة، والقراية فوق بتقول مقاس الشكل اللي مختاره، ولو مسكت الشكل بإيدك بيتحرك بالرقم.",
            "The job stands up in the middle of the screen, the readout says the size of the shape you picked, and dragging it moves it by the number."
        ),
        GuideStep(
            GuideMilestone.EXPORT,
            "نزّل الرسمة PDF",
            "Export the drawing",
            "الورقة دي اللي بتسلّمها للصنايعي: الخطة والمقاسات وأسماء الأشكال، من غير أسعارك.",
            "This is the sheet you hand the fitter: the plan, its sizes and the shape names, without your prices.",
            "هتلاقي ملف PDF جاهز للطباعة أو للمشاركة، وفيه الرسمة بالمقاسات بس.",
            "A PDF is ready to print or share, with the plan and its sizes only."
        )
    )

    fun done(raw: Set<String>): Set<GuideMilestone> {
        val out = mutableSetOf<GuideMilestone>()
        for (name in raw) {
            for (m in GuideMilestone.values()) if (m.name == name) out.add(m)
        }
        return out
    }

    /** The one step in front of him, or null when the walkthrough is finished. */
    fun current(raw: Set<String>): GuideStep? {
        val d = done(raw)
        return steps.firstOrNull { it.milestone !in d }
    }

    /** 1-based number of the current step; the total once it is finished. */
    fun number(raw: Set<String>): Int {
        val cur = current(raw) ?: return steps.size
        val i = steps.indexOfFirst { it.milestone == cur.milestone }
        return if (i < 0) steps.size else i + 1
    }

    /** Adds a milestone, and gives the same set back when it was already there. */
    fun mark(raw: Set<String>, m: GuideMilestone): Set<String> =
        if (raw.contains(m.name)) raw else raw + m.name

    fun finished(raw: Set<String>): Boolean = current(raw) == null

    fun progress(raw: Set<String>): Float {
        val total = steps.size
        if (total == 0) return 0f
        return (done(raw).size.toFloat() / total).coerceIn(0f, 1f)
    }

    /**
     * What a screen is for, in two beats. Short on purpose: he does not read, he
     * watches. The zone is where the ring points, so the animation lands on the part
     * of the screen that does the work.
     */
    fun learn(key: String): List<GuideBeat> = when (key) {
        "home" -> listOf(
            GuideBeat(
                "من هنا بتبدأ شغل جديد. الزرار الأخضر بيفتح مشروع فاضي، واللي تحته بيوريك آخر شغل وشغلك المحفوظ.",
                "Start a new job here. The green button opens an empty project; below it are your last job and your saved ones.",
                1
            ),
            GuideBeat(
                "«أسعارك» بتتظبط مرة واحدة، وكل عرض بعده بيتبني عليها. لو غيّرت سعر خامة هنا، كل الشغل الجديد بياخده في الحساب.",
                "Your prices are set once here, and every quote is built on them. Change a material's price and every new job uses it.",
                2
            )
        )
        "room" -> listOf(
            GuideBeat(
                "اكتب اسم الشكل، وبعده اختار نوعه: سقف فلات، بيت نور، حيطة تبطين أو قاطع. النوع هو اللي بيحدد إزاي الكمية بتتحسب.",
                "Name the shape, then pick its type: flat ceiling, cove, lining wall or partition. The type decides how the quantity is counted.",
                1
            ),
            GuideBeat(
                "المقاسات هنا بالرقم: الطول والعرض بالمتر. المساحة والمحيط بيتحسبوا من الرقم اللي بتكتبه، مش من تقدير.",
                "The sizes here are numbers: length and width in centimetres. The area and perimeter come from what you type, not from an estimate.",
                1
            ),
            GuideBeat(
                "لو الأوضة مش مستطيل، ارسمها بإيدك أو قول مقاسها بصوتك. الشكل بيفضل قابل للتعديل بعد كده زي أي شكل تاني.",
                "If the room is not a rectangle, draw it by hand or say its size. The shape stays editable afterwards like any other shape.",
                2
            )
        )
        "editor" -> listOf(
            GuideBeat(
                "دي الرسمة: كل شكل هنا ليه مقاسه ومكتوب جواه اسمه ومساحته. المساحة الكلية فوق في العنوان.",
                "This is the plan: every shape carries its size, name and area. The total area is in the header.",
                1
            ),
            GuideBeat(
                "دوس على أي شكل يختار، وهتلاقي مقابضه ظهرت. اسحبه يتحرك، وبالصبعين تكبّر وتصغّر الرسمة نفسها.",
                "Tap a shape to select it and its grips appear. Drag it to move it; two fingers zoom the drawing itself.",
                1
            ),
            GuideBeat(
                "اضغط عليه مطوّل يفتحلك كل أوامره في مكان واحد: حرّكه، كبّره، لفّه، سمّيه، اقفله، امسحه. وكل ده بأمرك انت.",
                "Press and hold it to open every order for that shape in one place: move it, resize it, turn it, name it, lock it, delete it. All of it on your command.",
                2
            )
        )
        "project" -> listOf(
            GuideBeat(
                "التكلفة دي خامات بس. البيع زايد نسبة الربح اللي انت ظبطتها، والفرق بينهم هو اللي بتقبضه.",
                "This is the cost of materials only. The sale adds the profit percentage you set, and the difference is what you take.",
                1
            ),
            GuideBeat(
                "«الرسم والمساحات 2D» بيفتح الرسمة، و«3D» بيفتح الشغل مجسّم. الاتنين نفس الشغل، بس كل واحد بيوريك حاجة تانية.",
                "«2D» opens the plan and «3D» opens the job standing up. Same job, two different views.",
                1
            ),
            GuideBeat(
                "PDF الرسمة بيدي الصنايعي الخطة والمقاسات من غير أسعارك. والعرض للعميل بيطلع بالأسعار.",
                "The drawing PDF gives the fitter the plan and its sizes without your prices. The customer's quote comes out with them.",
                2
            )
        )
        "prices" -> listOf(
            GuideBeat(
                "دي أسعارك انت. كل خامة ليها سعرها والوحدة اللي بتتباع بيها، والحساب بيستخدم الأرقام دي في كل مشروع.",
                "These are your prices. Every material has its price and its selling unit, and every project is counted with these numbers.",
                1
            ),
            GuideBeat(
                "نسبة الربح بتتضاف على التكلفة عشان تطلع سعر البيع. غيّرها وشوف العرض بيتحرك، قبل ما تسعّر لعميل.",
                "The profit percentage is added on top of the cost to make the sale price. Change it and watch the quote move before you price for a customer.",
                1
            ),
            GuideBeat(
                "لو خامة بتشتريها ومش موجودة في القايمة، ضيفها انت بسعرها ووحدتها، وهتتحسب زي أي خامة تانية.",
                "If you buy a material that is not in the list, add it with its price and unit, and it is counted like any other.",
                2
            )
        )
        "threed" -> listOf(
            GuideBeat(
                "ده الشغل واقف. اسحب بإصبعك تلف حوله، وبالصبعين تقرّب وت بعّد. الشغل كله باين، مش الشكل المختار بس.",
                "This is the job standing up. Drag to walk around it, two fingers to get closer. The whole job shows, not just the selected shape.",
                1
            ),
            GuideBeat(
                "القراية فوق بتقول مقاس الشكل اللي مختاره. اسحب الشكل نفسه بإيدك، وقبل ما تسيب هتعرف اتحرك كام سم وبأي زاوية.",
                "The readout says the size of the shape you picked. Drag the shape itself: before you let go you know how many centimetres it moved and at what angle.",
                1
            ),
            GuideBeat(
                "الزرار اللي فوق بيفتح الشاشة الكاملة: الشغل ياخد الموبايل كله، وزرار «رجّع الأدوات» بيرجعك. اضغط مطوّل على أي شكل تلاقي كل أوامره.",
                "The button up top opens full screen: the job takes the whole phone and «رجّع الأدوات» brings you back. Press and hold any shape for all its orders.",
                0
            )
        )
        "draw" -> listOf(
            GuideBeat(
                "ارسم حدود الأوضة بإصبعك على الأرضية. كل نقطة بتحطها بتحدد الشكل، والتطبيق بيقرّب الخطوط المستقيمة لوحده.",
                "Draw the room's edge with your finger on the floor. Every point you put shapes it, and the app straightens the lines for you.",
                1
            ),
            GuideBeat(
                "المساحة والمحيط بيتحسبوا من رسمتك انت، مش من مستطيل مفترض. لو كتبت ضلع بالرقم، الرسمة بتتظبط عليه.",
                "The area and perimeter come from your own drawing, not an assumed rectangle. Type one side and the drawing follows it.",
                1
            ),
            GuideBeat(
                "«استخدم الرسمة» بينقلها للشغل. لغاية ما تدوس عليها مفيش حاجة اتغيرت.",
                "«Use the drawing» puts it into the job. Until you tap it, nothing has changed.",
                2
            )
        )
        "quote" -> listOf(
            GuideBeat(
                "ده العرض اللي بيشوفه العميل: بنود الشغل والكميات والسعر النهائي، من غير أسعار الخامات ولا الربح.",
                "This is what the customer sees: the work lines, the quantities and the final price, without your material prices or your profit.",
                1
            ),
            GuideBeat(
                "تقدر تبعته كلام أو صورة. الأرقام هنا هي نفس أرقام المشروع، مش نسخة تانية بتتكتب بالإيد.",
                "You can send it as text or as a picture. The numbers here are the project's own, not a second copy typed by hand.",
                2
            )
        )
        "projects" -> listOf(
            GuideBeat(
                "كل شغل حفظته موجود هنا بمساحته وتكلفته. افتح أي واحد وكمّل من حيث ما وقفت.",
                "Every job you saved is here with its area and cost. Open any one and carry on where you stopped.",
                1
            ),
            GuideBeat(
                "فيه بحث بالاسم واسم العميل، والنسخ الاحتياطي التلقائي بيحفظ نسخة كل ساعة تقدر ترجع لها.",
                "There is a search by job name and customer name, and an automatic backup every hour you can go back to.",
                2
            )
        )
        "templates" -> listOf(
            GuideBeat(
                "القالب شقة كاملة جاهزة: غرفة وصالة وحمام ومطبخ بمقاساتهم. بتفتحه وتعدّل مقاساته بدل ما ترسم من الأول.",
                "A template is a ready flat: rooms, hall, bathroom and kitchen with their sizes. Open it and change the sizes instead of drawing from scratch.",
                1
            ),
            GuideBeat(
                "أي شكل تعمله تقدر تحفظه قالب وتستخدمه في شغل تاني، فمش بتعيد نفس الشغل مرتين.",
                "Any shape you make can be saved as a template and used in another job, so you never do the same work twice.",
                2
            )
        )
        "about" -> listOf(
            GuideBeat(
                "هنا إصدار التطبيق، والملاحظات اللي بتفرق في الشغل: مسافة الأوميجا، ونظام التعليق، وإن الحساب مش تسعير سوق.",
                "This screen holds the app's version and the notes that matter on site: the omega spacing, the suspension system, and that the app is not a market price list.",
                1
            ),
            GuideBeat(
                "وفيه كمان الدليل التفاعلي: من هنا تبدأه من الأول، توقفه، أو تقفل صوته. مش هيفتح لوحده تاني غير لو انت طلبته.",
                "The interactive guide lives here too: start it from the beginning, stop it, or mute its voice. It will not open by itself again unless you ask.",
                2
            )
        )
        else -> listOf(
            GuideBeat(
                "دي شاشة من شغل المشروع. كل رقم فيها محسوب من الرسمة، وكل تعديل بترجع عنه من «السجل».",
                "This is a screen of the job. Every number on it is counted from the drawing, and every change can be undone from the log.",
                1
            ),
            GuideBeat(
                "مفيش حاجة بتتغير هنا لوحدها: كل أمر بيطلع من دوسة منك، والتطبيق بيوريك النتيجة قبل ما تحفظ.",
                "Nothing on this screen changes by itself: every order comes from your tap, and the app shows you the result before it is kept.",
                2
            )
        )
    }
}
