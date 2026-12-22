package com.example.domain

import com.example.data.model.CommandDoc
import com.example.data.model.HelperPage
import com.example.data.model.TvChannel

object HelperCatalog {

    val TV_CHANNELS = listOf(
        TvChannel("IRIB 1", "https://telewebion.com/live/tv1"),
        TvChannel("IRIB 2", "https://telewebion.com/live/tv2"),
        TvChannel("IRIB 3", "https://telewebion.com/live/tv3"),
        TvChannel("IRIB 4", "https://telewebion.com/live/tv4/"),
        TvChannel("IRIB 5", "https://telewebion.com/live/tv5/"),
        TvChannel("Radio Javan", "https://mrtv.me/playonline/?id=58"),
        TvChannel("IRIB Nasim", "https://telewebion.com/live/nasim/"),
        TvChannel("IRIB Varzesh", "https://telewebion.com/live/varzesh/"),
        TvChannel("IRIB Pooya", "https://telewebion.com/live/pooya/"),
        TvChannel("IRIB Salamat", "https://telewebion.com/live/salamat/")
    )

    val HELPER_PAGES: List<HelperPage> = listOf(
        HelperPage(
            pageNumber = 1,
            romanNumeral = "I",
            title = "Profile, Status & Quick Info",
            commands = listOf(
                CommandDoc("timename on|off", "timename on", "زمان در اسم روشن|خاموش", "Toggle live clock in Last Name", "timename on"),
                CommandDoc("timepic on|off", "timepic on", "زمان در پروفایل روشن|خاموش", "Toggle live clock on Profile Picture", "timepic on"),
                CommandDoc("bio on|off", "bio on", "بیو روشن|خاموش", "Toggle dynamic Bio updater", "bio on"),
                CommandDoc("default | bold | mono | mini | rnd on", "bold on", "تغییر فونت ساعت و تاریخ", "Switch clock digit Unicode font style", "bold on"),
                CommandDoc("heart on|off", "heart on", "حالت قلب روشن|خاموش", "Toggle randomized heart emoji variable", "heart on"),
                CommandDoc("rname on|off", "rname on", "اسم تصادفی روشن|خاموش", "Rotate First Name from saved list", "rname on"),
                CommandDoc("see rname | bio | lname", "see bio", "مشاهده تنظیمات فعلی پروفایل", "Inspect saved random names, bio, or last name", "see bio"),
                CommandDoc("/addbio", "/addbio (time,DATE,heart) [text]", "تنظیم قالب بیوگرافی با متغیرهای پویا", "Set Bio template with time, DATE, heart tokens", "/addbio ⌚ time | 📅 DATE heart"),
                CommandDoc("/addlname", "/addlname (time,heart) [text]", "تنظیم متن و متغیرهای تایم نیم", "Set Last Name template with time & heart", "/addlname | time heart"),
                CommandDoc("/addrname", "/addrname [n1,n2,n3]", "تنظیم لیست نام‌های تصادفی (حداقل ۳ نام)", "Set comma-separated random first names", "/addrname Ali,Reza,Mehdi"),
                CommandDoc("/delrname", "/delrname", "حذف لیست نام‌های تصادفی", "Clear random first name list", "/delrname"),
                CommandDoc("/check", "/check", "بررسی آنلاین بودن ربات و آپتایم", "Show bot status and current uptime", "/check"),
                CommandDoc("/ping", "/ping", "دریافت زمان پاسخ‌دهی ربات", "Measure command response latency", "/ping"),
                CommandDoc("/mem", "/mem", "مشاهده مصرف حافظه فعلی", "Inspect current app/device memory usage", "/mem"),
                CommandDoc("/tarikh", "/tarikh", "دریافت تاریخ شمسی فعلی", "Get today's Jalali (Shamsi) date", "/tarikh"),
                CommandDoc("/gmsg", "/gmsg [message]", "نمایش تدریجی پیام حرف به حرف", "Animate message reveal letter-by-letter", "/gmsg TRself Online"),
                CommandDoc("/weather", "/weather [city]", "دریافت وضعیت آب و هوای شهر", "Fetch live weather conditions via wttr.in", "/weather Tehran")
            )
        ),
        HelperPage(
            pageNumber = 2,
            romanNumeral = "II",
            title = "Moderation, GitHub & TimePic",
            commands = listOf(
                CommandDoc("/calc", "/calc [expression]", "انجام محاسبات ریاضی ساده و ترکیبی", "Evaluate arithmetic expression safely", "/calc (125*4)+50"),
                CommandDoc("/silent | /unsilent", "/silent [user]", "سکوت کاربر در چت خصوصی (بلاک بعد از ۱۰ پیام)", "Mute/unmute private user with auto-block threshold", "/silent @spammer"),
                CommandDoc("/GSilent | /GUnSilent", "/GSilent [user]", "سکوت و رفع سکوت کاربر در گروه", "Silence/unsilence a user in groups", "/GSilent 987654321"),
                CommandDoc("/promote | /demote", "/promote [user]", "ارتقا یا عزل کاربر به عنوان ادمین سلف", "Add or remove helper group admins", "/promote @helper"),
                CommandDoc("/Ggit", "/Ggit [repo link]", "دریافت اطلاعات و لینک دانلود ریپازیتوری گیتهاب", "Inspect GitHub repo stars, language & zip URL", "/Ggit https://github.com/MhdiTaheri/TelegramSelf"),
                CommandDoc("tpic set | prv", "tpic prv", "تنظیم و پیش‌نمایش تایم پیک", "Configure or preview TimePic canvas overlay", "tpic prv"),
                CommandDoc("/chkdomain", "/chkdomain [domain]", "بررسی در دسترس بودن دامنه", "Check domain availability across TLDs", "/chkdomain example.com"),
                CommandDoc("/logout", "/logout", "خروج از حساب و پاکسازی نشست", "Clear configured Telegram bot credentials", "/logout")
            )
        ),
        HelperPage(
            pageNumber = 3,
            romanNumeral = "III",
            title = "Auto-Replies, Crypto & Media",
            commands = listOf(
                CommandDoc("/Freplay", "/Freplay add [key],[reply]", "تنظیم و حذف پاسخ سریع خودکار", "Add or remove keyword auto-reply", "/Freplay add سلام,علیک سلام 🌹"),
                CommandDoc("/Lreplay", "/Lreplay", "مشاهده لیست پاسخ‌های سریع", "List all saved fast replies", "/Lreplay"),
                CommandDoc("/whois", "/whois [domain]", "دریافت اطلاعات ثبت دامنه", "Lookup domain registrar & nameservers via RDAP", "/whois google.com"),
                CommandDoc("/Scrypto", "/Scrypto", "دریافت قیمت لحظه‌ای ارزهای دیجیتال", "Fetch BTC, USDT, TRX, LTC, DOGE USD prices", "/Scrypto"),
                CommandDoc("/sreplace", "/sreplace [k1],[k2] | [text]", "جایگزینی کلمه در متن", "Replace occurrences of k1 with k2", "/sreplace hello,hi | hello world"),
                CommandDoc("/Convertdate", "/Convertdate [yyyy/mm/dd]", "تبدیل تاریخ میلادی به شمسی", "Convert Gregorian date to Jalali", "/Convertdate 2026/12/12"),
                CommandDoc("/randnum", "/randnum [min]-[max]", "تولید عدد تصادفی بین دو عدد", "Generate random integer in range", "/randnum 1-100"),
                CommandDoc("/pass", "/pass", "تولید رمز عبور تصادفی ۱۲ کاراکتری", "Generate 12-char alphanumeric password", "/pass"),
                CommandDoc("/sfootball", "/sfootball", "نمایش جدول بوندس‌لیگا آلمان", "Fetch Bundesliga standings table", "/sfootball"),
                CommandDoc("/setcolor", "/setcolor [color]", "اعمال فیلتر رنگی روی تصویر (در بخش ابزارها)", "Apply 50% color tint filter to image", "/setcolor blue"),
                CommandDoc("/orcen", "/orcen [EN text]", "تبدیل متن انگلیسی به گفتار صوتی", "Speak English text aloud using TTS", "/orcen Hello from TRself"),
                CommandDoc("/Sproxy", "/Sproxy", "دریافت پروکسی تلگرام MTProto رایگان", "Fetch 5 random MTProto proxy links", "/Sproxy"),
                CommandDoc("/Sv2ray", "/Sv2ray", "دریافت کانفیگ رایگان VLESS V2Ray", "Fetch 5 random VLESS reality configs", "/Sv2ray")
            )
        ),
        HelperPage(
            pageNumber = 4,
            romanNumeral = "IV",
            title = "Timers, Network, QR & Tools",
            commands = listOf(
                CommandDoc("/time", "/time [city]", "نمایش ساعت محلی شهر یا پایتخت کشور", "Fetch current local time for any city", "/time London"),
                CommandDoc("newtimer", "newtimer [name]", "ایجاد تایمر جدید با نام دلخواه", "Start a persistent named stopwatch timer", "newtimer workout"),
                CommandDoc("deltimer", "deltimer [name]", "حذف تایمر مشخص شده", "Delete a named timer", "deltimer workout"),
                CommandDoc("timers", "timers", "نمایش تمامی تایمرهای فعال", "List all timers with elapsed time", "timers"),
                CommandDoc("clean timers", "clean timers", "پاکسازی تمامی تایمرها", "Remove all saved timers", "clean timers"),
                CommandDoc("getip", "getip [ip]", "دریافت اطلاعات آدرس IP", "Lookup city, region, country & ISP via ipinfo.io", "getip 8.8.8.8"),
                CommandDoc("Stv", "Stv", "لینک پخش آنلاین شبکه‌های تلویزیون", "Show live Iranian TV channel links", "Stv"),
                CommandDoc("sqr / به qr", "sqr [text]", "تبدیل متن به کد QR", "Generate a QR code image from text", "sqr https://t.me/TRself"),
                CommandDoc("/wiki", "/wiki [query]", "جستجو در ویکی‌پدیای فارسی", "Search Persian Wikipedia summary", "/wiki تهران"),
                CommandDoc("typing / sticker / gaming", "typing on|off", "تغییر وضعیت اکشن چت (تایپینگ/استیکر/بازی)", "Toggle active chat presence mode", "typing on")
            )
        )
    )
}
