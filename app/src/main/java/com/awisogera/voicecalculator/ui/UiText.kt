package com.awasigogera.voicecalculator.ui

import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.VoiceInputState
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Language.pick(urdu: String, hindi: String) = if (this == Language.URDU) urdu else hindi

fun Settings.number(value: BigDecimal, trim: Boolean = false): String {
    val text = (if (trim) value.stripTrailingZeros() else value).toPlainString()
    if (digits == Digits.LATIN) return text
    val zero = if (language == Language.URDU) '۰' else '०'
    return text.map { if (it in '0'..'9') zero + (it - '0') else it }.joinToString("")
}

fun Settings.amount(value: BigDecimal, currency: Currency) = "${number(value)} ${currency.name}"

fun billDate(timestamp: Long) = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(Date(timestamp))

fun Language.sample() = pick(
    "آلو دو کلو، فی کلو ایک سو بیس روپے",
    "आलू दो किलो, प्रति किलो एक सौ बीस रुपये"
)

fun Language.billProblem(problem: BillProblem) = when (problem) {
    BillProblem.DISCOUNT_FORMAT -> pick("درست رعایت درج کریں، زیادہ سے زیادہ دو اعشاری ہندسے۔", "सही छूट लिखें, अधिकतम दो दशमलव अंक।")
    BillProblem.PAYMENT_FORMAT -> pick("درست وصول شدہ رقم درج کریں، زیادہ سے زیادہ دو اعشاری ہندسے۔", "सही प्राप्त राशि लिखें, अधिकतम दो दशमलव अंक।")
    BillProblem.DISCOUNT_TOO_LARGE -> pick("رعایت ذیلی کل سے زیادہ ہے۔", "छूट उप-योग से अधिक है।")
}

fun Language.balance(direction: BalanceDirection) = when (direction) {
    BalanceDirection.DUE -> pick("بقیہ واجب الادا", "बकाया")
    BalanceDirection.CHANGE -> pick("واپس کرنے کی رقم", "वापसी की राशि")
    BalanceDirection.EXACT -> pick("پورا ادا ہوا", "पूरा भुगतान")
}

fun Language.notice(notice: Notice) = when (notice) {
    Notice.SAVED -> pick("بل محفوظ ہو گیا۔", "बिल सहेजा गया।")
    Notice.DELETED -> pick("بل حذف ہو گیا۔", "बिल हटाया गया।")
    Notice.EXPORTED -> pick("فائل محفوظ ہو گئی۔", "फ़ाइल सहेजी गई।")
    Notice.IO_ERROR -> pick("کارروائی مکمل نہیں ہو سکی۔ دوبارہ کوشش کریں۔", "कार्रवाई पूरी नहीं हुई। फिर कोशिश करें।")
    Notice.CONFLICT -> pick("یہ بل تبدیل یا حذف ہو چکا ہے۔ تازہ بل ہسٹری سے کھولیں۔",
        "यह बिल बदल गया है या हट चुका है। इतिहास से नया संस्करण खोलें।")
}

fun Language.modelStatus(status: SpeechModelStatus) = when (status) {
    SpeechModelStatus.UNAVAILABLE -> pick("آف لائن ماڈل دستیاب نہیں۔", "ऑफ़लाइन मॉडल उपलब्ध नहीं है।")
    SpeechModelStatus.EVALUATION -> text(Label.EVALUATION)
    SpeechModelStatus.BUNDLED -> pick("Shruti ماڈل موجود ہے۔ پہلی ریکارڈنگ پر کھلے گا۔", "Shruti मॉडल मौजूद है। पहली रिकॉर्डिंग पर खुलेगा।")
    SpeechModelStatus.INITIALIZED -> pick("آف لائن ماڈل کامیابی سے کھل چکا ہے۔ ہر رقم چیک کریں۔", "ऑफ़लाइन मॉडल खुल चुका है। हर राशि जाँचें।")
    SpeechModelStatus.ENGINE_ERROR -> pick("آف لائن ماڈل کھل نہیں سکا۔ دوبارہ کوشش کریں۔", "ऑफ़लाइन मॉडल खुल नहीं सका। फिर कोशिश करें।")
}

fun Language.voiceState(state: VoiceInputState) = when (state) {
    VoiceInputState.Idle -> pick("مائیک تیار ہے۔", "माइक तैयार है।")
    VoiceInputState.RequestingPermission -> pick("مائیک کی اجازت درکار ہے۔", "माइक की अनुमति चाहिए।")
    VoiceInputState.PermissionDenied -> pick("مائیک کی اجازت نہیں ملی۔ فون کی سیٹنگز سے اجازت دے سکتے ہیں۔",
        "माइक की अनुमति नहीं मिली। फ़ोन की सेटिंग से अनुमति दे सकते हैं।")
    VoiceInputState.Preparing -> pick("آف لائن ماڈل کھولا جا رہا ہے…", "ऑफ़लाइन मॉडल खोला जा रहा है…")
    is VoiceInputState.Listening -> pick("سن رہا ہے…", "सुन रहा है…")
    VoiceInputState.Processing -> pick("متن تیار ہو رہا ہے…", "टेक्स्ट तैयार हो रहा है…")
    VoiceInputState.ModelUnavailable -> pick("تصدیق شدہ آف لائن ماڈل نصب نہیں۔", "सत्यापित ऑफ़लाइन मॉडल स्थापित नहीं है।")
    VoiceInputState.Error -> pick("آواز سے متن حاصل نہیں ہو سکا۔", "आवाज़ से टेक्स्ट नहीं मिल सका।")
    is VoiceInputState.Recognized -> pick("متن تیار ہے۔ آئٹم کا جائزہ لیں۔", "टेक्स्ट तैयार है। सामान की समीक्षा करें।")
    is VoiceInputState.NeedsCorrection -> pick("آئٹم کی کچھ تفصیل درست کرنا ضروری ہے۔", "सामान की कुछ जानकारी ठीक करनी है।")
}

internal fun Language.text(label: Label) = pick(label.urdu, label.hindi)

internal enum class Label(val urdu: String, val hindi: String) {
    APP_SUBTITLE("بول کر حساب", "बोलकर हिसाब"),
    NEW_BILL("نیا بل", "नया बिल"),
    ITEM_DETAILS("آئٹم کی تفصیل", "सामान की जानकारी"),
    BILL_SUMMARY("بل کا خلاصہ", "बिल का सारांश"),
    BILL_HISTORY("بل ہسٹری", "बिल का इतिहास"),
    SAVED_BILL("محفوظ بل", "सहेजा गया बिल"),
    SETTINGS("سیٹنگز", "सेटिंग"),
    VOICE("آواز اور متن", "आवाज़ और टेक्स्ट"),
    ADD_ITEM("+ آئٹم شامل کریں", "+ सामान जोड़ें"),
    EDIT_BILL("بل میں ترمیم", "बिल बदलें"),
    TOTAL_AMOUNT("کل رقم", "कुल राशि"),
    SUBTOTAL("سب ٹوٹل", "उप-योग"),
    DISCOUNT("ڈسکاؤنٹ", "छूट"),
    FINAL_AMOUNT("حتمی رقم", "अंतिम राशि"),
    START_SEPARATE_BILL("الگ نیا بل شروع کریں", "अलग नया बिल शुरू करें"),
    CONFIRM_NEW_BILL("موجودہ مسودہ چھوڑ کر نیا بل بنائیں؟", "मौजूदा मसौदा छोड़कर नया बिल बनाएँ?"),
    CONFIRM_REMOVE_ITEM("آئٹم حذف کریں؟", "सामान हटाएँ?"),
    DRAFT("مسودہ", "मसौदा"),
    RECEIVED("وصول شدہ رقم", "प्राप्त राशि"),
    OPTIONAL_CUSTOMER("گاہک کا نام (اختیاری)", "ग्राहक का नाम (वैकल्पिक)"),
    OPTIONAL_NOTES("نوٹس (اختیاری)", "नोट्स (वैकल्पिक)"),
    SAVE("محفوظ کریں", "सहेजें"),
    SHARE("شیئر کریں", "साझा करें"),
    RECEIPT("آپ کا بل", "आपका बिल"),
    BILL_NUMBER("بل نمبر", "बिल नंबर"),
    DATE("تاریخ", "दिनांक"),
    HISTORY_SEARCH("آئٹم، گاہک، بل نمبر یا تاریخ", "सामान, ग्राहक, बिल नंबर या दिनांक"),
    SEARCH_DATE_FORMAT("تاریخ کی شکل YYYY-MM-DD", "दिनांक का प्रारूप YYYY-MM-DD"),
    NO_BILLS("کوئی بل نہیں ملا۔", "कोई बिल नहीं मिला।"),
    LAST_UPDATED("آخری تبدیلی", "अंतिम बदलाव"),
    DUPLICATE_BILL("بل کی نقل", "बिल की प्रतिलिपि"),
    DELETE_BILL("بل حذف کریں", "बिल हटाएँ"),
    CONFIRM_DELETE_BILL("یہ بل مستقل حذف کر دیں؟", "यह बिल हमेशा के लिए हटाएँ?"),
    CONFIRM_DISCARD_DRAFT("موجودہ بل کا غیر محفوظ مسودہ چھوڑ دیں؟", "मौजूदा बिल का न सहेजा गया मसौदा छोड़ें?"),
    LANGUAGE("زبان", "भाषा"),
    DEFAULT_CURRENCY("نئے بل کی کرنسی", "नए बिल की मुद्रा"),
    DIGIT_STYLE("ہندسوں کی شکل", "अंकों का रूप"),
    NATIVE_DIGITS("۰۱۲۳", "०१२३"),
    SPEECH_MODEL("آواز کا آف لائن ماڈل", "आवाज़ का ऑफ़लाइन मॉडल"),
    VOICE_TEST("آواز اور متن کی جانچ", "आवाज़ और टेक्स्ट की जाँच"),
    PRIVACY("ڈیٹا اور رازداری", "डेटा और गोपनीयता"),
    PRIVACY_STORAGE("محفوظ بل فون میں رہتے ہیں۔ بل کی فائل بنانے کے لیے جگہ منتخب کریں یا شیئر کرنے کے لیے ایپ منتخب کریں۔",
        "सहेजे गए बिल फ़ोन में रहते हैं। बिल की फ़ाइल के लिए जगह चुनें या साझा करने के लिए ऐप चुनें।"),
    EVALUATION("آزمائشی ماڈل۔ ہر رقم اور اکائی خود چیک کریں۔", "परीक्षण मॉडल। हर राशि और इकाई खुद जाँचें।"),
    PRIVACY_VOICE("آواز کی شناخت کے لیے مقامی ماڈل درکار ہے۔",
        "आवाज़ पहचानने के लिए स्थानीय मॉडल चाहिए।"),
    VERSION("ورژن", "संस्करण"),
    UNIT_SUMMARY("اکائی کے لحاظ سے مقدار", "इकाई के अनुसार मात्रा"),
    GRAND_TOTAL("کل قابل ادائیگی", "कुल देय"),
    EXPORT_TITLE("فائل محفوظ یا شیئر کریں", "फ़ाइल सहेजें या साझा करें"),
    PRINT("پرنٹ", "प्रिंट"),
    SHARE_OTHER("دیگر فارمیٹس شیئر کریں", "दूसरे फ़ॉर्मैट साझा करें"),
    CONFIRM("تصدیق کریں", "पुष्टि करें"),
    CANCEL("منسوخ", "रद्द करें"),
    MENU("مینو", "मेनू"),
    BACK("واپس", "वापस"),
    SAVE_BILL("بل محفوظ کریں", "बिल सहेजें"),
    SHARE_PDF("PDF شیئر کریں", "PDF साझा करें"),
    CHOOSE_LANGUAGE("زبان منتخب کریں", "भाषा चुनें"),
    LANGUAGE_NAME("اردو", "हिन्दी"),
    HOME("ہوم", "होम"),
    BILLS("بلز", "बिल"),
    MIC_ACTION("مائیک اور متن سے آئٹم", "माइक और टेक्स्ट से सामान"),
    SPEAK_TO_ADD("بول کر آئٹم شامل کریں", "बोलकर सामान जोड़ें"),
    EMPTY_ITEMS("بل میں ابھی کوئی آئٹم نہیں۔", "बिल में अभी कोई सामान नहीं है।"),
    ITEM("آئٹم", "सामान"),
    QUANTITY("مقدار", "मात्रा"),
    RATE("ریٹ", "दर"),
    LINE_TOTAL("کل", "कुल"),
    ITEM_LIST("بل کے آئٹمز", "बिल का सामान"),
    WHOLE_QUANTITY("پوری مقدار", "पूरी मात्रा"),
    EDIT("ترمیم", "बदलें"),
    DUPLICATE("نقل بنائیں", "प्रतिलिपि बनाएँ"),
    DELETE("حذف کریں", "हटाएँ"),
    ORIGINAL_TEXT("اصل متن", "मूल टेक्स्ट"),
    ITEM_NAME("آئٹم کا نام", "सामान का नाम"),
    QUANTITY_ERROR("مقدار صفر سے زیادہ ہو، زیادہ سے زیادہ چھ اعشاری ہندسے۔",
        "मात्रा शून्य से अधिक हो, अधिकतम छह दशमलव अंक।"),
    CHOOSE_UNIT("اکائی منتخب کریں", "इकाई चुनें"),
    CUSTOM_UNIT("اپنی اکائی کا نام", "अपनी इकाई का नाम"),
    PRICE_MODE("قیمت کی قسم", "कीमत का प्रकार"),
    AMBIGUOUS_PRICE("واضح کریں کہ رقم فی اکائی ہے یا پوری مقدار کی۔",
        "बताएँ कि कीमत प्रति इकाई है या पूरी मात्रा की।"),
    CONFLICTING_TRANSCRIPT("اصل متن میں متضاد اکائی، کرنسی، قیمت یا غلط عدد ہے۔ تمام خانے دیکھیں۔",
        "मूल टेक्स्ट में इकाई, मुद्रा, कीमत के संकेत या गलत संख्या की समस्या है। सभी खाने जाँचें।"),
    UNIT_PRICE("فی اکائی قیمت", "प्रति इकाई कीमत"),
    LINE_PRICE("پوری مقدار کی قیمت", "पूरी मात्रा की कीमत"),
    CURRENCY_MISMATCH("اصل متن کی کرنسی اس بل سے مختلف ہے۔ بل کی کرنسی میں قیمت خود درج کریں۔",
        "मूल टेक्स्ट की मुद्रा इस बिल से अलग है। बिल की मुद्रा में कीमत खुद लिखें।"),
    PRICE("قیمت", "कीमत"),
    PRICE_ERROR("صفر یا مثبت قیمت درج کریں، زیادہ سے زیادہ دو اعشاری ہندسے۔",
        "शून्य या धनात्मक कीमत लिखें, अधिकतम दो दशमलव अंक।"),
    ITEM_TOTAL("آئٹم کی کل قیمت", "सामान की कुल कीमत"),
    APPLY_ITEM("بل میں شامل کریں", "बिल में जोड़ें"),
    SAVE_EDIT("تبدیلی محفوظ کریں", "बदलाव सहेजें"),
    SPEAK("مائیک سے بولیں", "माइक में बोलें"),
    STOP_MIC("مائیک بند کریں", "माइक बंद करें"),
    PERMISSION_REASON("مائیک کی اجازت صرف آپ کی آواز کو فون پر متن میں بدلنے کے لیے مانگی جاتی ہے۔",
        "माइक की अनुमति केवल आपकी आवाज़ को फ़ोन पर टेक्स्ट में बदलने के लिए माँगी जाती है।"),
    TRANSCRIPT_INPUT("آواز کا متن دیکھیں یا خود لکھیں۔ ہر سطر میں ایک آئٹم۔",
        "आवाज़ का टेक्स्ट देखें या खुद लिखें। हर पंक्ति में एक सामान।"),
    LOAD_EXAMPLE("مثال استعمال کریں", "उदाहरण इस्तेमाल करें"),
    REVIEW_ITEM("آئٹم کا جائزہ لیں", "सामान की समीक्षा करें"),
    REVIEW_WARNING("تفصیل اور قیمت کی قسم کی تصدیق کریں۔", "जानकारी और कीमत के प्रकार की पुष्टि करें।"),
    OPEN_CANDIDATE("آئٹم کھولیں اور درست کریں", "सामान खोलें और ठीक करें"),
}
