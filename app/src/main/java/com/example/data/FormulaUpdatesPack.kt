package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class FormulaUpdateItem(
    val courseKeywordFa: String,
    val courseKeywordEn: String,
    val titleFa: String,
    val titleEn: String,
    val bodyFa: String,
    val bodyEn: String,
    val noteType: NoteType,
    val pinned: Boolean = false,
)

object FormulaUpdatesPack {
    const val CURRENT_PACK_VERSION = 2

    val builtInV2Updates: List<FormulaUpdateItem> = listOf(
        FormulaUpdateItem(
            courseKeywordFa = "حسابداری",
            courseKeywordEn = "Accounting",
            titleFa = "بهای تمام‌شده کالای فروش‌رفته (COGS)",
            titleEn = "Cost of Goods Sold Formula",
            bodyFa = "COGS = موجودی اول دوره + خرید خالص - موجودی پایان دوره\n• خرید خالص = خرید ناخالص + هزینه حمل‌ونقل - برگشت از خرید - تخفیفات نقدی خرید\nنکته: در امتحان حواست باشد تخفیف نقدی فروش از فروش کسر می‌شود، نه از خرید!",
            bodyEn = "COGS = Beginning Inventory + Net Purchases - Ending Inventory\n• Net Purchases = Purchases + Freight-In - Purchase Returns - Purchase Discounts\nKey tip: Sales discounts reduce Sales Revenue, never Purchases!",
            noteType = NoteType.FORMULA,
            pinned = true,
        ),
        FormulaUpdateItem(
            courseKeywordFa = "حسابداری",
            courseKeywordEn = "Accounting",
            titleFa = "سود ناخالص و سود خالص",
            titleEn = "Gross Profit & Net Income",
            bodyFa = "سود ناخالص = فروش خالص - بهای تمام‌شده کالای فروش‌رفته\nسود خالص = سود ناخالص - هزینه‌های عملیاتی ± سایر درآمدها و هزینه‌ها\nنکته: در مؤسسات خدماتی، ردیف «سود ناخالص» وجود ندارد و مستقیماً سود خالص محاسبه می‌شود.",
            bodyEn = "Gross Profit = Net Sales - Cost of Goods Sold\nNet Income = Gross Profit - Operating Expenses ± Other Income/Expenses\nKey tip: Service businesses skip Gross Profit and compute Net Income directly.",
            noteType = NoteType.FORMULA,
            pinned = true,
        ),
        FormulaUpdateItem(
            courseKeywordFa = "حسابداری",
            courseKeywordEn = "Accounting",
            titleFa = "استهلاک سالانه به روش خط مستقیم",
            titleEn = "Straight-Line Depreciation Formula",
            bodyFa = "هزینه استهلاک سالانه = (بهای تمام‌شده - ارزش اسقاط) ÷ عمر مفید\n• ثبت اصلاحی پایان سال: هزینه استهلاک (بدهکار) / استهلاک انباشته (بستانکار)\nاشتباه رایج: استهلاک انباشته یک حساب کاهنده دارایی با مانده بستانکار است.",
            bodyEn = "Annual Depreciation = (Cost - Salvage Value) ÷ Useful Life\n• Adjusting Entry: Dr Depreciation Expense / Cr Accumulated Depreciation\nCommon exam trap: Accumulated Depreciation is a contra-asset account with a credit balance.",
            noteType = NoteType.FORMULA,
            pinned = false,
        ),
        FormulaUpdateItem(
            courseKeywordFa = "حسابداری",
            courseKeywordEn = "Accounting",
            titleFa = "تفاوت ثبت اصلاحی پیش‌پرداخت و معوق",
            titleEn = "Prepaid vs. Accrued Adjusting Traps",
            bodyFa = "۱. پیش‌پرداخت هزینه (دارایی): بخش مصرف‌شده به هزینه تبدیل می‌شود.\n۲. پیش‌دریافت درآمد (بدهی): بخش انجام‌شده به درآمد تبدیل می‌شود.\n۳. هزینه معوق: هزینه انجام‌شده ولی هنوز پرداخت نشده (بدهی جدید).\n۴. درآمد معوق: خدمت ارائه شده ولی پولش هنوز دریافت نشده (درآمد + حساب دریافتنی).\nنکته: هیچ ثبت اصلاحی درگیر حساب «صندوق یا بانک» نمی‌شود!",
            bodyEn = "1. Prepaid Expense (Asset): expired portion moves to Expense.\n2. Unearned Revenue (Liability): earned portion moves to Revenue.\n3. Accrued Expense: incurred but unpaid (creates Liability).\n4. Accrued Revenue: earned but uncollected (creates Receivable).\nKey tip: Adjusting entries NEVER involve the Cash account!",
            noteType = NoteType.TIP,
            pinned = true,
        ),
        FormulaUpdateItem(
            courseKeywordFa = "حسابداری",
            courseKeywordEn = "Accounting",
            titleFa = "نسبت‌های نقدینگی (جاری و آنی)",
            titleEn = "Current & Quick Liquidity Ratios",
            bodyFa = "نسبت جاری = دارایی‌های جاری ÷ بدهی‌های جاری\nنسبت آنی = (دارایی‌های جاری - موجودی کالا - پیش‌پرداخت‌ها) ÷ بدهی‌های جاری\nنکته: نسبت جاری نزدیک به ۲ معمولاً برای شرکت‌های بازرگانی سالم ارزیابی می‌شود.",
            bodyEn = "Current Ratio = Current Assets ÷ Current Liabilities\nQuick Ratio = (Current Assets - Inventory - Prepaids) ÷ Current Liabilities\nTip: A Current Ratio around 2.0 generally signals healthy short-term liquidity.",
            noteType = NoteType.FORMULA,
            pinned = false,
        ),
        FormulaUpdateItem(
            courseKeywordFa = "ریاضی",
            courseKeywordEn = "Math",
            titleFa = "نقطه سربه‌سر ریالی و بهره ساده",
            titleEn = "Break-Even Revenue & Simple Interest",
            bodyFa = "فروش سربه‌سر (ریالی) = FC ÷ نسبت حاشیه سود\nI = P × r × t\n• نسبت حاشیه سود = (P - VC) ÷ P\n• در بهره ساده (I)، اگر مدت به روز باشد بر ۳۶۰ یا ۳۶۵ تقسیم کن.",
            bodyEn = "Break-Even Sales ($) = FC ÷ Contribution Margin Ratio\nI = P × r × t\n• CM Ratio = (P - VC) ÷ P\n• For simple interest with days, divide t by 360 or 365.",
            noteType = NoteType.FORMULA,
            pinned = false,
        ),
        FormulaUpdateItem(
            courseKeywordFa = "اکسل",
            courseKeywordEn = "Excel",
            titleFa = "فرمول‌های هوشمند گزارش‌گیری در اکسل",
            titleEn = "Smart Accounting Excel Formulas",
            bodyFa = "SUMIF(محدوده، شرط، محدوده جمع) = جمع شرطی بر اساس کد حساب\nCOUNTIF(محدوده، شرط) = شمارش تعداد فاکتورهای یک مشتری\nIFERROR(فرمول، 0) = جلوگیری از نمایش خطای #DIV/0!\nنکته: در تراز آزمایشی با مقایسه جمع بدهکار و بستانکار و تابع IF می‌توانی تراز بودن را خودکار کنترل کنی.",
            bodyEn = "SUMIF(range, criteria, sum_range) = sum by account code\nCOUNTIF(range, criteria) = count invoices per client\nIFERROR(formula, 0) = hide #DIV/0! errors cleanly\nFine tip: Compare Debit vs Credit totals with IF() to verify balance automatically.",
            noteType = NoteType.TIP,
            pinned = false,
        ),
        FormulaUpdateItem(
            courseKeywordFa = "زبان",
            courseKeywordEn = "English",
            titleFa = "واژگان تخصصی حسابداری - بخش ۲",
            titleEn = "Accounting Vocabulary Part 2",
            bodyFa = "Depreciation = استهلاک\nAccounts Receivable = حساب‌های دریافتنی\nAccounts Payable = حساب‌های پرداختنی\nInventory = موجودی کالا\nGross Profit = سود ناخالص\nNet Income = سود خالص\nAdjusting Entry = ثبت اصلاحی\nAccrued = معوق",
            bodyEn = "Depreciation (استهلاک)\nAccounts Receivable (حساب‌های دریافتنی)\nAccounts Payable (حساب‌های پرداختنی)\nInventory (موجودی کالا)\nGross Profit (سود ناخالص)\nNet Income (سود خالص)\nAdjusting Entry (ثبت اصلاحی)\nAccrued (معوق)",
            noteType = NoteType.LECTURE,
            pinned = false,
        ),
    )

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Securely fetches an optional remote HTTPS JSON formula pack (e.g. raw GitHub JSON).
     * Enforces HTTPS only, timeouts, response size limit (256KB), and field length caps.
     */
    suspend fun fetchRemotePack(rawUrl: String): Result<List<FormulaUpdateItem>> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = rawUrl.trim()
            val url = URL(cleanUrl)
            require(url.protocol.equals("https", ignoreCase = true)) {
                "Only HTTPS links are supported for security."
            }
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("HTTP $code"))
                }
                val bytes = conn.inputStream.use { stream ->
                    val buffer = ByteArray(256 * 1024 + 1)
                    var total = 0
                    while (total < buffer.size) {
                        val read = stream.read(buffer, total, buffer.size - total)
                        if (read == -1) break
                        total += read
                    }
                    require(total <= 256 * 1024) { "Formula pack exceeds 256KB limit." }
                    buffer.copyOf(total)
                }
                val parsed = parseFormulaJson(String(bytes, Charsets.UTF_8))
                if (parsed.isEmpty()) {
                    Result.failure(IllegalStateException("No valid formulas found in JSON."))
                } else {
                    Result.success(parsed)
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseFormulaJson(text: String): List<FormulaUpdateItem> {
        val trimmed = text.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("formulas") ?: JSONArray()
        }
        val items = mutableListOf<FormulaUpdateItem>()
        for (i in 0 until minOf(array.length(), 100)) {
            val o = array.optJSONObject(i) ?: continue
            val titleFa = o.optString("titleFa", o.optString("title")).trim().take(150)
            val bodyFa = o.optString("bodyFa", o.optString("body")).trim().take(4000)
            if (titleFa.isEmpty() || bodyFa.isEmpty()) continue
            val typeStr = o.optString("noteType", "FORMULA").uppercase()
            items.add(
                FormulaUpdateItem(
                    courseKeywordFa = o.optString("courseKeywordFa", "حسابداری").take(40),
                    courseKeywordEn = o.optString("courseKeywordEn", "Accounting").take(40),
                    titleFa = titleFa,
                    titleEn = o.optString("titleEn", titleFa).trim().take(150),
                    bodyFa = bodyFa,
                    bodyEn = o.optString("bodyEn", bodyFa).trim().take(4000),
                    noteType = NoteType.fromCode(typeStr),
                    pinned = o.optBoolean("pinned", false),
                )
            )
        }
        return items
    }
}
