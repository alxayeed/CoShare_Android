package com.raindropstudio.coshare.domain.model

data class CurrencyOption(
  val code: String,
  val symbol: String,
  val name: String,
  val country: String,
  val isPopular: Boolean = false,
  val useSouthAsianGrouping: Boolean = false,
  val decimalDigits: Int = 2,
)

object CurrencyCatalog {
  const val DEFAULT_CODE: String = "BDT"

  fun decimalDigitsFor(code: String): Int = findByCode(code)?.decimalDigits ?: 2

  val all: List<CurrencyOption> = listOf(
    CurrencyOption("USD", "$", "US Dollar", "United States · Global", isPopular = true),
    CurrencyOption("EUR", "€", "Euro", "Eurozone · Europe", isPopular = true),
    CurrencyOption("GBP", "£", "British Pound", "United Kingdom", isPopular = true),
    CurrencyOption("BDT", "৳", "Bangladeshi Taka", "Bangladesh", isPopular = true, useSouthAsianGrouping = true),
    CurrencyOption("INR", "₹", "Indian Rupee", "India", isPopular = true, useSouthAsianGrouping = true),
    CurrencyOption("AED", "د.إ", "UAE Dirham", "United Arab Emirates", isPopular = true),
    CurrencyOption("SAR", "﷼", "Saudi Riyal", "Saudi Arabia"),
    CurrencyOption("CAD", "CA$", "Canadian Dollar", "Canada"),
    CurrencyOption("AUD", "A$", "Australian Dollar", "Australia"),
    CurrencyOption("SGD", "S$", "Singapore Dollar", "Singapore"),
    CurrencyOption("MYR", "RM", "Malaysian Ringgit", "Malaysia"),
    CurrencyOption("PKR", "₨", "Pakistani Rupee", "Pakistan", useSouthAsianGrouping = true),
    CurrencyOption("IDR", "Rp", "Indonesian Rupiah", "Indonesia", decimalDigits = 0),
    CurrencyOption("PHP", "₱", "Philippine Peso", "Philippines"),
    CurrencyOption("JPY", "¥", "Japanese Yen", "Japan", decimalDigits = 0),
    CurrencyOption("CNY", "¥", "Chinese Yuan", "China"),
    CurrencyOption("KRW", "₩", "South Korean Won", "South Korea", decimalDigits = 0),
    CurrencyOption("HKD", "HK$", "Hong Kong Dollar", "Hong Kong"),
    CurrencyOption("THB", "฿", "Thai Baht", "Thailand"),
    CurrencyOption("VND", "₫", "Vietnamese Dong", "Vietnam", decimalDigits = 0),
    CurrencyOption("LKR", "Rs", "Sri Lankan Rupee", "Sri Lanka", useSouthAsianGrouping = true),
    CurrencyOption("NPR", "रू", "Nepalese Rupee", "Nepal", useSouthAsianGrouping = true),
    CurrencyOption("NZD", "NZ$", "New Zealand Dollar", "New Zealand"),
    CurrencyOption("CHF", "CHF", "Swiss Franc", "Switzerland"),
    CurrencyOption("SEK", "kr", "Swedish Krona", "Sweden"),
    CurrencyOption("NOK", "kr", "Norwegian Krone", "Norway"),
    CurrencyOption("DKK", "kr", "Danish Krone", "Denmark"),
    CurrencyOption("PLN", "zł", "Polish Złoty", "Poland"),
    CurrencyOption("TRY", "₺", "Turkish Lira", "Türkiye"),
    CurrencyOption("QAR", "QR", "Qatari Riyal", "Qatar"),
    CurrencyOption("KWD", "KD", "Kuwaiti Dinar", "Kuwait", decimalDigits = 3),
    CurrencyOption("BHD", "BD", "Bahraini Dinar", "Bahrain", decimalDigits = 3),
    CurrencyOption("OMR", "OMR", "Omani Rial", "Oman", decimalDigits = 3),
    CurrencyOption("EGP", "E£", "Egyptian Pound", "Egypt"),
    CurrencyOption("NGN", "₦", "Nigerian Naira", "Nigeria"),
    CurrencyOption("KES", "KSh", "Kenyan Shilling", "Kenya"),
    CurrencyOption("ZAR", "R", "South African Rand", "South Africa"),
    CurrencyOption("GHS", "GH₵", "Ghanaian Cedi", "Ghana"),
    CurrencyOption("BRL", "R$", "Brazilian Real", "Brazil"),
    CurrencyOption("MXN", "MX$", "Mexican Peso", "Mexico"),
    CurrencyOption("COP", "COL$", "Colombian Peso", "Colombia"),
    CurrencyOption("ARS", "AR$", "Argentine Peso", "Argentina"),
  )

  private val byCode: Map<String, CurrencyOption> = all.associateBy { it.code }

  val popular: List<CurrencyOption> = all.filter { it.isPopular }

  fun findByCode(code: String?): CurrencyOption? =
    code?.trim()?.uppercase()?.let(byCode::get)

  fun getOrDefault(code: String?, defaultCode: String = DEFAULT_CODE): CurrencyOption =
    findByCode(code) ?: findByCode(defaultCode) ?: byCode.getValue(DEFAULT_CODE)

  fun search(query: String): List<CurrencyOption> {
    val clean = query.trim().lowercase()
    if (clean.isEmpty()) return all
    return all.filter { option ->
      option.code.lowercase().contains(clean) ||
        option.name.lowercase().contains(clean) ||
        option.country.lowercase().contains(clean) ||
        option.symbol.lowercase().contains(clean)
    }
  }
}
