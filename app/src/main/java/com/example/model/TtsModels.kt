package com.example.model

enum class ServiceCity(
  val displayName: String,
  val arabicName: String,
  val isSameDay: Boolean,
  val deliveryEta: String,
  val coverageNote: String,
) {
  DAMMAM(
    displayName = "Dammam",
    arabicName = "الدمام",
    isSameDay = true,
    deliveryEta = "Same-Day • 4–5 Hours",
    coverageNote = "Same-day doorstep delivery within 4–5 hours of placing your order",
  ),
  DHAHRAN(
    displayName = "Dhahran",
    arabicName = "الظهران",
    isSameDay = true,
    deliveryEta = "Same-Day • 4–5 Hours",
    coverageNote = "Same-day doorstep delivery within 4–5 hours of placing your order",
  ),
  KHOBAR(
    displayName = "Khobar",
    arabicName = "الخبر",
    isSameDay = true,
    deliveryEta = "Same-Day • 4–5 Hours",
    coverageNote = "Same-day doorstep delivery within 4–5 hours of placing your order",
  ),
  SAIHAT(
    displayName = "Saihat",
    arabicName = "سيهات",
    isSameDay = true,
    deliveryEta = "Same-Day • 4–5 Hours",
    coverageNote = "Same-day doorstep delivery within 4–5 hours of placing your order",
  ),
  OTHER_SITES(
    displayName = "Other Areas",
    arabicName = "مناطق أخرى",
    isSameDay = false,
    deliveryEta = "Scheduled Later",
    coverageNote = "Other areas — scheduled for delivery at a later date",
  );

  companion object {
    fun fromRaw(raw: String?): ServiceCity =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DAMMAM
  }
}

enum class DeliveryWindow(val label: String, val hours: String) {
  EXPRESS_4_5H("Fast 4–5 Hours", "Same-day delivery in 4–5 hrs (Dammam, Dhahran, Khobar & Saihat)"),
  MORNING("Morning", "9:00 AM – 12:00 PM"),
  AFTERNOON("Afternoon", "1:00 PM – 5:00 PM"),
  EVENING("Evening", "6:00 PM – 10:00 PM");

  companion object {
    fun fromRaw(raw: String?): DeliveryWindow =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPRESS_4_5H
  }
}

enum class MarketplaceCategory(
  val title: String,
  val arabicTitle: String,
  val subtitle: String,
  val accentHex: Long,
) {
  BIRTHDAY_GIFTS("Birthday Gifts", "هدايا أعياد الميلاد", "Teddy & chocolate combos, gift boxes & cards", 0xFFE6EEFF),
  BABY_GIFTS("Baby & Kids", "هدايا المواليد والأطفال", "New baby hampers, blankets, soft toys & clothes", 0xFFE2F5F2),
  OCCASION_GIFTS("Occasions & Fashion", "المناسبات والأزياء", "Wedding oud sets, graduation & family outfits", 0xFFE8EEF9),
  FLOORING("Flooring", "الأرضيات", "Hardwood, LVP, Laminate & Porcelain Tile", 0xFFE3ECFC),
  ESTIMATES("Free Measure", "معاينة مجانية", "In-home laser flooring survey", 0xFFD7F4E4),
  HOME_CLEANING("Home Care", "تنظيف المنزل", "Deep cleaning & floor-safe care", 0xFFEDF2FC),
  AC_REPAIR("AC & Repair", "التكييف والصيانة", "AC servicing, appliances & fixes", 0xFFEAE8FF),
  CAR_WASH("Car Wash", "غسيل السيارات", "At-home exterior & cabin wash", 0xFFE2F5F2),
  WATER_GAS("Water & Gas", "المياه والغاز", "Doorstep water & gas refills", 0xFFE5F1FF),
  GROCERIES("Groceries", "المقاضي", "Daily essentials & pantry", 0xFFF0ECFF),
}

enum class FlooringMaterial(
  val title: String,
  val subtitle: String,
  val priceMinSarPerSqm: Int,
  val priceMaxSarPerSqm: Int,
  val defaultWastePercent: Int,
  val boxCoverageSqm: Double,
  val highlights: List<String>,
) {
  HARDWOOD(
    title = "Hardwood",
    subtitle = "Natural timber warmth & bespoke plank grain",
    priceMinSarPerSqm = 195,
    priceMaxSarPerSqm = 310,
    defaultWastePercent = 10,
    boxCoverageSqm = 2.2,
    highlights = listOf("Authentic wood grain", "Precision leveling prep", "Flush trim transitions"),
  ),
  LVP(
    title = "Luxury Vinyl Plank",
    subtitle = "Water-resistant comfort built for busy homes",
    priceMinSarPerSqm = 95,
    priceMaxSarPerSqm = 165,
    defaultWastePercent = 10,
    boxCoverageSqm = 2.4,
    highlights = listOf("Spill & moisture safe", "Quiet underfoot feel", "Fast clean install"),
  ),
  LAMINATE(
    title = "Laminate",
    subtitle = "Scratch-resistant wood aesthetic with value",
    priceMinSarPerSqm = 68,
    priceMaxSarPerSqm = 120,
    defaultWastePercent = 10,
    boxCoverageSqm = 2.5,
    highlights = listOf("High-traffic durability", "UV-fade resistant", "Clean click-lock seams"),
  ),
  TILE(
    title = "Porcelain & Tile",
    subtitle = "Cool stone finish for heat & high-traffic rooms",
    priceMinSarPerSqm = 85,
    priceMaxSarPerSqm = 185,
    defaultWastePercent = 12,
    boxCoverageSqm = 1.44,
    highlights = listOf("Heat & humidity ready", "Heavy-duty surface", "Clean grout & trim"),
  ),
}

enum class PillarKind {
  GIFTS_BABY,
  FLOORING,
  MAINTENANCE,
  DELIVERY,
}

data class ServiceOffering(
  val id: String,
  val pillar: PillarKind,
  val category: MarketplaceCategory,
  val title: String,
  val summary: String,
  val badgeLabel: String,
  val rateLabel: String,
  val scopePoints: List<String>,
  val schedulingInfo: String,
  val paymentInfo: String,
  val estimatedSar: Double = 0.0,
)

object TtsCatalog {
  const val WEBSITE_URL = "https://www.ttsksa.com"

  fun estimatedPriceFor(offeringId: String): Double =
    offerings.firstOrNull { it.id == offeringId }?.estimatedSar ?: 0.0

  val offerings: List<ServiceOffering> =
    listOf(
      // Birthday Gifts
      ServiceOffering(
        id = "bday_teddy_choco",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BIRTHDAY_GIFTS,
        title = "Birthday Teddy & Chocolate Combo",
        summary = "Soft plush teddy bear paired with fine chocolates, ribbon gift wrap & handwritten card.",
        badgeLabel = "4–5 HR SAME DAY",
        rateLabel = "4 Cities Same-Day",
        scopePoints =
          listOf(
            "Gift-wrapped presentation ready to present",
            "Includes personalized handwritten birthday card",
            "Delivered within 4–5 hours in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Dammam, Dhahran, Khobar & Saihat: 4–5 hrs • Other areas later",
        paymentInfo = "Cash on Delivery or online payment via ttsksa.com",
        estimatedSar = 145.0,
      ),
      ServiceOffering(
        id = "bday_celebration_box",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BIRTHDAY_GIFTS,
        title = "Birthday Celebration Gift Box",
        summary = "Curated birthday hamper box packed with festive treats, keepsakes & greeting card.",
        badgeLabel = "SAME DAY 4–5H",
        rateLabel = "Home Delivery",
        scopePoints =
          listOf(
            "Custom ribbon & celebration box packaging",
            "Personal message card included",
            "4–5 hour doorstep delivery in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Same-day 4–5 hrs (Dammam, Dhahran, Khobar & Saihat)",
        paymentInfo = "Cash on Delivery available",
        estimatedSar = 165.0,
      ),
      ServiceOffering(
        id = "bday_kids_surprise",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BIRTHDAY_GIFTS,
        title = "Kids' Birthday Toy & Gift Set",
        summary = "Playful wrapped toy bundle and birthday surprise box tailored for boys and girls.",
        badgeLabel = "KIDS GIFT",
        rateLabel = "4–5 Hr Delivery",
        scopePoints =
          listOf(
            "Age-friendly children's toys & festive wrapping",
            "Handwritten birthday wish card included",
            "Arrives within 4–5 hours in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Same-day 4–5 hrs across 4 cities • Other sites later",
        paymentInfo = "Cash on Delivery supported",
        estimatedSar = 135.0,
      ),
      // New Baby & Kids Gifts
      ServiceOffering(
        id = "baby_newborn_hamper",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BABY_GIFTS,
        title = "New Baby Gift Hamper",
        summary = "Complete newborn celebration basket with wrapped baby items & congratulatory card.",
        badgeLabel = "4–5 HR SAME DAY",
        rateLabel = "Gift Wrapped",
        scopePoints =
          listOf(
            "Thoughtfully arranged newborn welcome hamper",
            "Handwritten congratulatory card for parents",
            "Delivered in 4–5 hrs across Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Same-day 4–5 hrs (4 cities) • Other areas delivered later",
        paymentInfo = "Cash on Delivery or checkout on ttsksa.com",
        estimatedSar = 195.0,
      ),
      ServiceOffering(
        id = "baby_blanket_toy",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BABY_GIFTS,
        title = "Plush Baby Blanket & Soft Toy Set",
        summary = "Gentle, cozy plush baby blanket bundled with a cuddly soft toy in a gift box.",
        badgeLabel = "BABY GIFT",
        rateLabel = "4–5 Hr Dispatch",
        scopePoints =
          listOf(
            "Ultra-soft newborn-safe blanket fabric",
            "Paired with a soft cuddly plush companion",
            "Delivered within 4–5 hrs in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Same-day 4–5 hrs across 4 cities • Other areas later",
        paymentInfo = "Cash on Delivery available",
        estimatedSar = 125.0,
      ),
      ServiceOffering(
        id = "baby_essentials_basket",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BABY_GIFTS,
        title = "Baby Care Essentials Basket",
        summary = "Practical daily baby care basket curated for newborn comfort and gifting.",
        badgeLabel = "ESSENTIALS",
        rateLabel = "COD Ready",
        scopePoints =
          listOf(
            "Handpicked newborn & infant care items",
            "Clean basket wrapping ready for gifting",
            "4–5 hour doorstep delivery across Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "4–5 hours from order in Dammam, Dhahran, Khobar & Saihat",
        paymentInfo = "Cash on Delivery supported",
        estimatedSar = 175.0,
      ),
      ServiceOffering(
        id = "baby_clothes_set",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BABY_GIFTS,
        title = "Baby Clothes & Blanket Gift Set",
        summary = "Soft newborn outfits and cozy blanket set sized for babies, boys & girls.",
        badgeLabel = "BABY WEAR",
        rateLabel = "Newborn–Kids",
        scopePoints =
          listOf(
            "Breathable cotton baby outfits & matching blanket",
            "Sizes available from newborn up to older kids",
            "Same-day 4–5 hour delivery in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "4–5 hrs across 4 cities • Other sites scheduled later",
        paymentInfo = "Cash on Delivery or online via ttsksa.com",
        estimatedSar = 155.0,
      ),
      ServiceOffering(
        id = "baby_keepsake_box",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.BABY_GIFTS,
        title = "Baby Keepsake Box & Card",
        summary = "Elegant baby memory keepsake box paired with a personalized welcome card.",
        badgeLabel = "KEEPSAKE",
        rateLabel = "4–5 Hr Same-Day",
        scopePoints =
          listOf(
            "Sturdy keepsake box for first baby memories",
            "Includes custom handwritten greeting card",
            "Delivered within 4–5 hours across Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "4–5 hrs across 4 cities • Other areas later",
        paymentInfo = "Cash on Delivery available",
        estimatedSar = 115.0,
      ),
      // Occasions & Fashion
      ServiceOffering(
        id = "occasion_oud_wedding",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.OCCASION_GIFTS,
        title = "Wedding & Anniversary Oud Gift Set",
        summary = "Luxury oud & bukhoor gift sets, wedding sweets, and anniversary hampers.",
        badgeLabel = "OCCASION",
        rateLabel = "Gift Wrapped",
        scopePoints =
          listOf(
            "Oud & bukhoor boxes for weddings & anniversaries",
            "Festive sweets & handwritten celebration card",
            "4–5 hr same-day delivery in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Same-day 4–5 hrs (4 cities) • Other sites later",
        paymentInfo = "Cash on Delivery supported",
        estimatedSar = 220.0,
      ),
      ServiceOffering(
        id = "occasion_grad_newhome",
        pillar = PillarKind.GIFTS_BABY,
        category = MarketplaceCategory.OCCASION_GIFTS,
        title = "Graduation & New Home Gift Box",
        summary = "Congratulatory gift hampers for graduation, job promotion, and housewarming.",
        badgeLabel = "GIFT BOX",
        rateLabel = "Door-to-Door",
        scopePoints =
          listOf(
            "Celebration boxes for graduation & promotion",
            "Warm housewarming & new home hampers",
            "Delivered within 4–5 hours in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "4–5 hrs across 4 cities • Other areas scheduled later",
        paymentInfo = "Cash on Delivery available",
        estimatedSar = 180.0,
      ),
      ServiceOffering(
        id = "fashion_family",
        pillar = PillarKind.DELIVERY,
        category = MarketplaceCategory.OCCASION_GIFTS,
        title = "Kids', Women's & Men's Clothing",
        summary = "Comfortable everyday outfits for babies, boys, girls, women & men.",
        badgeLabel = "4–5 HR SAME DAY",
        rateLabel = "4 Cities Same-Day",
        scopePoints =
          listOf(
            "Baby, boys' & girls' comfortable clothing",
            "Women's & Men's everyday apparel collections",
            "Same-day 4–5 hr delivery in Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "4–5 hrs across 4 cities • Other sites later",
        paymentInfo = "Cash on Delivery available",
        estimatedSar = 120.0,
      ),
      // Flooring
      ServiceOffering(
        id = "flooring_estimate",
        pillar = PillarKind.FLOORING,
        category = MarketplaceCategory.ESTIMATES,
        title = "Free In-Home Flooring Estimate",
        summary = "On-site laser measurement, subfloor check & material samples brought to your door.",
        badgeLabel = "FREE VISIT",
        rateLabel = "Free Survey",
        scopePoints =
          listOf(
            "Accurate room-by-room measurement in m²",
            "Material guidance: Hardwood, LVP, Laminate & Tile",
            "Subfloor prep & doorway transition planning",
            "Transparent quote with zero obligation",
          ),
        schedulingInfo = "Same-day in Dammam, Dhahran, Khobar & Saihat",
        paymentInfo = "Free consultation • Cash on delivery or card at install",
      ),
      ServiceOffering(
        id = "flooring_lvp",
        pillar = PillarKind.FLOORING,
        category = MarketplaceCategory.FLOORING,
        title = "Luxury Vinyl Plank (LVP) Install",
        summary = "Water-resistant, comfortable planks installed with clean thresholds & cleanup.",
        badgeLabel = "POPULAR",
        rateLabel = "From SAR 95/m²",
        scopePoints =
          listOf(
            "Moisture-safe acoustic plank installation",
            "Doorway & skirting transition finishing",
            "Full post-install dust & debris cleanup",
          ),
        schedulingInfo = "Scheduled multi-hour installation windows",
        paymentInfo = "Cash on Delivery or digital payment via ttsksa.com",
      ),
      ServiceOffering(
        id = "flooring_hardwood",
        pillar = PillarKind.FLOORING,
        category = MarketplaceCategory.FLOORING,
        title = "Hardwood & Laminate Flooring",
        summary = "Warm timber and scratch-resistant laminate surfaces fitted to Saudi homes.",
        badgeLabel = "TURNKEY",
        rateLabel = "From SAR 68/m²",
        scopePoints =
          listOf(
            "Subfloor leveling & underlayment prep",
            "Precision mitered trims and edges",
            "Clean protective wrap-up on completion",
          ),
        schedulingInfo = "Available after free in-home measurement",
        paymentInfo = "Flexible payment options including Cash on Delivery",
      ),
      ServiceOffering(
        id = "flooring_tile",
        pillar = PillarKind.FLOORING,
        category = MarketplaceCategory.FLOORING,
        title = "Porcelain & Tile Installation",
        summary = "Heat-resistant stone & ceramic tiling with flush transitions and clean grouting.",
        badgeLabel = "HEAVY DUTY",
        rateLabel = "From SAR 85/m²",
        scopePoints =
          listOf(
            "Precision tile alignment & clean grout lines",
            "Ideal for kitchens, majlis & high-traffic halls",
            "Post-installation surface wash & cleanup",
          ),
        schedulingInfo = "Scheduled project windows",
        paymentInfo = "Free estimate before work begins",
      ),
      // Home Care & Maintenance
      ServiceOffering(
        id = "home_cleaning",
        pillar = PillarKind.MAINTENANCE,
        category = MarketplaceCategory.HOME_CLEANING,
        title = "Deep Home Cleaning",
        summary = "Floor-safe residential cleaning for living rooms, kitchens, and baths.",
        badgeLabel = "SAME DAY",
        rateLabel = "4–5 Hr Dispatch",
        scopePoints =
          listOf(
            "Surface sanitization & dust removal",
            "Floor-safe care for hardwood, vinyl & tile",
            "Window tracks, fixtures & bath detailing",
          ),
        schedulingInfo = "Dammam, Dhahran, Khobar & Saihat: 4–5 hrs • Other areas later",
        paymentInfo = "Cash on Delivery & electronic payment accepted",
        estimatedSar = 190.0,
      ),
      ServiceOffering(
        id = "post_reno_clean",
        pillar = PillarKind.MAINTENANCE,
        category = MarketplaceCategory.HOME_CLEANING,
        title = "Post-Flooring & Move-In Clean",
        summary = "Detailed dust and residue cleanup before moving furniture into refreshed rooms.",
        badgeLabel = "EXPRESS",
        rateLabel = "Time Window",
        scopePoints =
          listOf(
            "Fine dust extraction from trims & corners",
            "Streak-free glass, doors & cabinet wipe-down",
            "Ready-to-live final inspection",
          ),
        schedulingInfo = "Book solo or alongside flooring install",
        paymentInfo = "Cash on Delivery available",
        estimatedSar = 250.0,
      ),
      ServiceOffering(
        id = "ac_appliance",
        pillar = PillarKind.MAINTENANCE,
        category = MarketplaceCategory.AC_REPAIR,
        title = "AC & Appliance Repair",
        summary = "Split AC servicing, cooling diagnostics, and household appliance troubleshooting.",
        badgeLabel = "EXPRESS",
        rateLabel = "On-Site Tech",
        scopePoints =
          listOf(
            "Split & central AC filter/coil maintenance",
            "Washer, fridge & kitchen appliance diagnostics",
            "General handyman mounting & minor repairs",
          ),
        schedulingInfo = "Same-day in Dammam, Dhahran, Khobar & Saihat",
        paymentInfo = "Pay on service completion (COD or digital)",
        estimatedSar = 140.0,
      ),
      ServiceOffering(
        id = "car_wash_home",
        pillar = PillarKind.MAINTENANCE,
        category = MarketplaceCategory.CAR_WASH,
        title = "At-Home Car Wash",
        summary = "Exterior foam wash & interior cabin vacuum right at your villa or apartment.",
        badgeLabel = "AT HOME",
        rateLabel = "COD Ready",
        scopePoints =
          listOf(
            "Water-conscious exterior foam & microfiber dry",
            "Interior cabin vacuum & dashboard wipe-down",
            "Tire & rim detailing at your driveway",
          ),
        schedulingInfo = "4–5 hrs across Dammam, Dhahran, Khobar & Saihat",
        paymentInfo = "Cash on Delivery available",
        estimatedSar = 55.0,
      ),
      // Delivery
      ServiceOffering(
        id = "water_delivery",
        pillar = PillarKind.DELIVERY,
        category = MarketplaceCategory.WATER_GAS,
        title = "Drinking Water Refill & Cases",
        summary = "Fast doorstep delivery for large water gallons and household bottled water packs.",
        badgeLabel = "4–5 HR SAME DAY",
        rateLabel = "Doorstep Drop",
        scopePoints =
          listOf(
            "Multi-gallon drinking water refill exchange",
            "Carton water packs for family & majlis",
            "Delivered in 4–5 hrs across Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Same-day 4–5 hrs (4 cities) • Other areas scheduled later",
        paymentInfo = "Cash on Delivery supported",
        estimatedSar = 18.0,
      ),
      ServiceOffering(
        id = "gas_delivery",
        pillar = PillarKind.DELIVERY,
        category = MarketplaceCategory.WATER_GAS,
        title = "Cooking Gas Cylinder Delivery",
        summary = "Reliable doorstep cooking gas cylinder exchange delivered within 4–5 hours.",
        badgeLabel = "4–5 HR SAME DAY",
        rateLabel = "COD Ready",
        scopePoints =
          listOf(
            "Safe doorstep cylinder swap & seal check",
            "Arrives within 4–5 hrs in Dammam, Dhahran, Khobar & Saihat",
            "Other areas scheduled for later delivery",
          ),
        schedulingInfo = "Same-day 4–5 hrs (4 cities) • Other sites later",
        paymentInfo = "Cash on Delivery supported",
        estimatedSar = 25.0,
      ),
      ServiceOffering(
        id = "groceries_essentials",
        pillar = PillarKind.DELIVERY,
        category = MarketplaceCategory.GROCERIES,
        title = "Groceries & Home Essentials",
        summary = "Everyday pantry items, detergents, and household staples delivered to your door.",
        badgeLabel = "4–5 HR SAME DAY",
        rateLabel = "Home Delivery",
        scopePoints =
          listOf(
            "Fresh essentials & pantry staples",
            "Household cleaning & paper supplies",
            "Delivered in 4–5 hrs across Dammam, Dhahran, Khobar & Saihat",
          ),
        schedulingInfo = "Same-day 4–5 hrs (4 cities) • Other sites later",
        paymentInfo = "Cash on Delivery & online checkout on ttsksa.com",
        estimatedSar = 95.0,
      ),
    )
}
