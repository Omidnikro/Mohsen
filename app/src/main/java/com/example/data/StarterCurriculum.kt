package com.example.data

data class SeedCourse(
    val key: String,
    val titleFa: String,
    val titleEn: String,
    val professor: String,
    val category: CourseCategory,
    val credits: Long,
    val colorHex: String,
    val room: String,
    val progressPercent: Long,
)

data class SeedSession(
    val courseKey: String,
    val dayOfWeek: Long,
    val startMinutes: Long,
    val endMinutes: Long,
    val room: String,
    val sessionType: SessionType,
)

data class SeedNote(
    val courseKey: String,
    val titleFa: String,
    val titleEn: String,
    val bodyFa: String,
    val bodyEn: String,
    val noteType: NoteType,
    val pinned: Boolean,
    val completed: Boolean = false,
)

object StarterCurriculum {
    val courses = listOf(
        SeedCourse(
            key = "acc1",
            titleFa = "اصول حسابداری ۱",
            titleEn = "Principles of Accounting I",
            professor = "استاد حسابداری ۱ (قابل ویرایش)",
            category = CourseCategory.MAJOR,
            credits = 3L,
            colorHex = "#0E6B6B",
            room = "ساختمان اصلی • کلاس ۳۰۴",
            progressPercent = 20L,
        ),
        SeedCourse(
            key = "math",
            titleFa = "ریاضیات و کاربرد آن در مدیریت",
            titleEn = "Mathematics for Management",
            professor = "استاد ریاضی (قابل ویرایش)",
            category = CourseCategory.BASIC,
            credits = 3L,
            colorHex = "#2B5EA7",
            room = "ساختمان علوم پایه • کلاس ۱۰۸",
            progressPercent = 15L,
        ),
        SeedCourse(
            key = "econ",
            titleFa = "اقتصاد خرد",
            titleEn = "Microeconomics",
            professor = "استاد اقتصاد (قابل ویرایش)",
            category = CourseCategory.BASIC,
            credits = 3L,
            colorHex = "#D95D24",
            room = "ساختمان مدیریت • کلاس ۲۱۲",
            progressPercent = 10L,
        ),
        SeedCourse(
            key = "mgmt",
            titleFa = "مبانی سازمان و مدیریت",
            titleEn = "Fundamentals of Management",
            professor = "استاد مدیریت (قابل ویرایش)",
            category = CourseCategory.MAJOR,
            credits = 3L,
            colorHex = "#8E3B63",
            room = "ساختمان مدیریت • کلاس ۲۰۱",
            progressPercent = 15L,
        ),
        SeedCourse(
            key = "excel",
            titleFa = "کامپیوتر و اکسل حسابداری",
            titleEn = "Computer & Accounting Excel",
            professor = "استاد کارگاه (قابل ویرایش)",
            category = CourseCategory.BASIC,
            credits = 2L,
            colorHex = "#2D8A5E",
            room = "سایت کامپیوتر ۲",
            progressPercent = 25L,
        ),
        SeedCourse(
            key = "eng",
            titleFa = "زبان انگلیسی عمومی",
            titleEn = "General English",
            professor = "استاد زبان (قابل ویرایش)",
            category = CourseCategory.GENERAL,
            credits = 3L,
            colorHex = "#B87D14",
            room = "ساختمان عمومی • کلاس ۱۱۵",
            progressPercent = 10L,
        ),
        SeedCourse(
            key = "ethics",
            titleFa = "اندیشه اسلامی ۱",
            titleEn = "Islamic Thought I",
            professor = "استاد معارف (قابل ویرایش)",
            category = CourseCategory.GENERAL,
            credits = 2L,
            colorHex = "#5B4B9E",
            room = "ساختمان معارف • کلاس ۴۰۲",
            progressPercent = 5L,
        ),
    )

    val sessions = listOf(
        SeedSession("acc1", 0L, 480L, 600L, "کلاس ۳۰۴", SessionType.THEORY),      // Sat 08:00-10:00
        SeedSession("math", 0L, 630L, 750L, "کلاس ۱۰۸", SessionType.THEORY),      // Sat 10:30-12:30
        SeedSession("econ", 1L, 540L, 660L, "کلاس ۲۱۲", SessionType.THEORY),      // Sun 09:00-11:00
        SeedSession("excel", 1L, 840L, 960L, "سایت ۲", SessionType.PRACTICAL),    // Sun 14:00-16:00
        SeedSession("acc1", 2L, 480L, 540L, "کلاس ۳۰۴", SessionType.THEORY),      // Mon 08:00-09:00
        SeedSession("mgmt", 2L, 600L, 720L, "کلاس ۲۰۱", SessionType.THEORY),      // Mon 10:00-12:00
        SeedSession("eng", 3L, 510L, 630L, "کلاس ۱۱۵", SessionType.THEORY),       // Tue 08:30-10:30
        SeedSession("ethics", 4L, 600L, 720L, "کلاس ۴۰۲", SessionType.ONLINE),    // Wed 10:00-12:00
    )

    val notes = listOf(
        // Accounting I
        SeedNote(
            courseKey = "acc1",
            titleFa = "معادله اساسی حسابداری",
            titleEn = "Fundamental Accounting Equation",
            bodyFa = "دارایی = بدهی + سرمایه\n• نکته ریز: هر رویداد مالی حداقل دو حساب را تحت تأثیر قرار می‌دهد و تراز معادله همیشه باید برقرار بماند.\n• سرمایه = سرمایه اولیه + درآمد - هزینه - برداشت",
            bodyEn = "Assets = Liabilities + Owner's Equity\n• Key tip: Every financial transaction affects at least two accounts and keeps the equation balanced.\n• Equity = Capital + Revenue - Expense - Drawings",
            noteType = NoteType.FORMULA,
            pinned = true,
        ),
        SeedNote(
            courseKey = "acc1",
            titleFa = "ماهیت حساب‌ها (بدهکار و بستانکار)",
            titleEn = "Normal Balance: Debit & Credit Rules",
            bodyFa = "گروه بدهکار (افزایش = بدهکار): دارایی‌ها، هزینه‌ها و برداشت.\nگروه بستانکار (افزایش = بستانکار): بدهی‌ها، سرمایه و درآمدها.\n• اشتباه رایج امتحان: خرید نسیه اثاثه باعث افزایش دارایی (بدهکار) و افزایش حساب‌های پرداختنی (بستانکار) می‌شود.",
            bodyEn = "Debit-normal (Increase = Dr): Assets, Expenses, Drawings.\nCredit-normal (Increase = Cr): Liabilities, Equity, Revenue.\n• Common exam trap: Buying equipment on credit debits Equipment (Asset) and credits Accounts Payable (Liability).",
            noteType = NoteType.TIP,
            pinned = true,
        ),
        SeedNote(
            courseKey = "acc1",
            titleFa = "تفاوت درآمد و دریافت وجه نقد",
            titleEn = "Revenue vs. Cash Receipt",
            bodyFa = "در حسابداری تعهدی، درآمد زمانی شناسایی می‌شود که خدمت ارائه یا کالا تحویل شود، نه صرفاً زمان دریافت پول نقد.\n• اگر پول قبل از ارائه خدمت گرفته شود، «پیش‌دریافت درآمد» (بدهی) ثبت می‌شود.",
            bodyEn = "Under accrual accounting, revenue is recognized when earned (service delivered), not just when cash arrives.\n• Cash received before service is recorded as Unearned Revenue (a Liability).",
            noteType = NoteType.TIP,
            pinned = false,
        ),
        SeedNote(
            courseKey = "acc1",
            titleFa = "مرور ثبت‌های دفتر روزنامه و دفتر کل",
            titleEn = "Practice Journal & Ledger Posting",
            bodyFa = "تمرین ۵ مسئله ثبت رویدادهای مالی مؤسسات خدماتی و تهیه تراز آزمایشی دو ستونی تا قبل از جلسه بعد.",
            bodyEn = "Solve 5 service-company journal entry exercises and prepare a 2-column trial balance before next class.",
            noteType = NoteType.TASK,
            pinned = false,
            completed = false,
        ),
        // Math
        SeedNote(
            courseKey = "math",
            titleFa = "فرمول نقطه سربه‌سر (Break-Even)",
            titleEn = "Break-Even Point Formula",
            bodyFa = "Q* = FC / (P - VC)\n• FC: هزینه ثابت کل\n• P: قیمت فروش هر واحد\n• VC: هزینه متغیر هر واحد\nمخرج کسر (P - VC) «حاشیه سود هر واحد» نام دارد.",
            bodyEn = "Q* = FC / (P - VC)\n• FC: Total Fixed Cost\n• P: Selling Price per Unit\n• VC: Variable Cost per Unit\nThe denominator (P - VC) is the Contribution Margin per unit.",
            noteType = NoteType.FORMULA,
            pinned = true,
        ),
        SeedNote(
            courseKey = "math",
            titleFa = "فرمول بهره مرکب",
            titleEn = "Compound Interest Formula",
            bodyFa = "A = P × (1 + r)^n\nنکته ریز: نرخ سود (r) و تعداد دوره (n) حتماً باید هم‌واحد باشند (مثلاً هر دو ماهانه یا هر دو سالانه).",
            bodyEn = "A = P × (1 + r)^n\nFine tip: Interest rate (r) and periods (n) must share the exact same time unit (both monthly or both annual).",
            noteType = NoteType.FORMULA,
            pinned = false,
        ),
        // Microeconomics
        SeedNote(
            courseKey = "econ",
            titleFa = "کشش قیمتی تقاضا (Ed)",
            titleEn = "Price Elasticity of Demand",
            bodyFa = "Ed = (%ΔQd) / (%ΔP)\n• اگر |Ed| > 1 تقاضا کشسان است (افزایش قیمت، درآمد کل را کاهش می‌دهد).\n• اگر |Ed| < 1 تقاضا بی‌کشش است.\n• اگر |Ed| = 1 کشش واحد.",
            bodyEn = "Ed = (%ΔQd) / (%ΔP)\n• |Ed| > 1: Elastic (price hike lowers total revenue).\n• |Ed| < 1: Inelastic.\n• |Ed| = 1: Unit elastic.",
            noteType = NoteType.FORMULA,
            pinned = false,
        ),
        SeedNote(
            courseKey = "econ",
            titleFa = "تفاوت حرکت روی منحنی و انتقال منحنی تقاضا",
            titleEn = "Movement vs. Shift in Demand Curve",
            bodyFa = "تغییر «قیمت خود کالا» فقط باعث حرکت روی منحنی تقاضا می‌شود.\nتغییر درآمد، سلیقه، جمعیت و قیمت کالاهای مکمل/جانشین کل منحنی را منتقل می‌کند.",
            bodyEn = "A change in the good's own price causes movement ALONG the curve.\nIncome, tastes, population, and related goods SHIFT the entire curve.",
            noteType = NoteType.TIP,
            pinned = false,
        ),
        // Management
        SeedNote(
            courseKey = "mgmt",
            titleFa = "۴ وظیفه اصلی مدیریت",
            titleEn = "4 Core Functions of Management",
            bodyFa = "۱. برنامه‌ریزی (Planning)\n۲. سازماندهی (Organizing)\n۳. هدایت و رهبری (Leading)\n۴. کنترل و نظارت (Controlling)\nنکته: برنامه‌ریزی پایه تمام وظایف دیگر و کنترل حلقه بازخورد است.",
            bodyEn = "1. Planning\n2. Organizing\n3. Leading\n4. Controlling\nTip: Planning anchors all other functions, and controlling closes the feedback loop.",
            noteType = NoteType.LECTURE,
            pinned = false,
        ),
        // Excel
        SeedNote(
            courseKey = "excel",
            titleFa = "توابع پرکاربرد اکسل برای حسابداران",
            titleEn = "Essential Excel Functions for Accountants",
            bodyFa = "• SUM: جمع ستون مبالغ\n• IF: شرط (مثلاً سود یا زیان)\n• VLOOKUP: جستجوی کد حساب\n• PMT: محاسبه قسط وام\nنکته ریز: برای قفل کردن سلول ثابت از علامت $ (مثلاً \$A\$1 یا کلید F4) استفاده کن.",
            bodyEn = "• SUM: Totals a column\n• IF: Conditional check (Profit/Loss)\n• VLOOKUP: Look up account codes\n• PMT: Calculate loan installments\nFine tip: Lock constant references with $ (e.g., \$A\$1 via F4).",
            noteType = NoteType.TIP,
            pinned = true,
        ),
        // English
        SeedNote(
            courseKey = "eng",
            titleFa = "لغات کلیدی حسابداری (Term 1)",
            titleEn = "Core Accounting Vocabulary",
            bodyFa = "• Asset = دارایی\n• Liability = بدهی\n• Equity / Capital = سرمایه\n• Revenue = درآمد\n• Expense = هزینه\n• Balance Sheet = ترازنامه\n• Journal = دفتر روزنامه\n• Ledger = دفتر کل\n• Trial Balance = تراز آزمایشی",
            bodyEn = "• Asset (دارایی) — resource owned\n• Liability (بدهی) — debt owed\n• Equity (سرمایه) — owner's claim\n• Revenue (درآمد) & Expense (هزینه)\n• Balance Sheet (ترازنامه)\n• Journal (روزنامه) & Ledger (کل)",
            noteType = NoteType.LECTURE,
            pinned = false,
        ),
        // Ethics
        SeedNote(
            courseKey = "ethics",
            titleFa = "خلاصه فصل اول و مرور نکات امتحانی",
            titleEn = "Chapter 1 Summary Checklist",
            bodyFa = "خلاصه‌برداری مفاهیم کلیدی فصل اول و مشخص کردن سؤالات پرتکرار امتحانی برای مرور شب امتحان.",
            bodyEn = "Summarize core concepts of Chapter 1 and highlight recurring exam topics.",
            noteType = NoteType.TASK,
            pinned = false,
            completed = false,
        ),
    )
}
