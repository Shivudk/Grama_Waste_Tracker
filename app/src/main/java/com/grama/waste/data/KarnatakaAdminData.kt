package com.grama.waste.data

data class KarnatakaDistrict(
    val name: String,
    val taluks: List<KarnatakaTaluk>
)

data class KarnatakaTaluk(
    val name: String,
    val hoblis: List<KarnatakaHobli>
)

data class KarnatakaHobli(
    val name: String,
    val gramPanchayats: List<String>
)

data class KarnatakaHierarchy(
    val districts: List<KarnatakaDistrict> = emptyList()
) {
    fun districtNames(): List<String> = districts.map { it.name }.sortedNatural()

    fun talukNames(district: String): List<String> =
        districts.firstOrNull { it.name.equalsNormalized(district) }?.taluks?.map { it.name }?.sortedNatural().orEmpty()

    fun hobliNames(district: String, taluk: String): List<String> =
        districts.firstOrNull { it.name.equalsNormalized(district) }
            ?.taluks?.firstOrNull { it.name.equalsNormalized(taluk) }
            ?.hoblis?.map { it.name }?.filter { it.isNotBlank() }?.sortedNatural().orEmpty()

    fun gramPanchayatNames(district: String, taluk: String, hobli: String): List<String> =
        districts.firstOrNull { it.name.equalsNormalized(district) }
            ?.taluks?.firstOrNull { it.name.equalsNormalized(taluk) }
            ?.hoblis?.firstOrNull { it.name.equalsNormalized(hobli) }
            ?.gramPanchayats?.filter { it.isNotBlank() }?.distinctBy { it.normalized() }?.sortedNatural().orEmpty()

    fun hasUsableChildren(district: String, taluk: String): Boolean =
        hobliNames(district, taluk).isNotEmpty()

    fun withFallback(fallback: KarnatakaHierarchy): KarnatakaHierarchy {
        val mergedDistricts = (districts + fallback.districts)
            .groupBy { it.name.normalized() }
            .map { (_, districtGroup) ->
                val primary = districtGroup.first()
                val fallbackDistrict = districtGroup.drop(1).firstOrNull() ?: primary
                val mergedTaluks = (primary.taluks + fallbackDistrict.taluks)
                    .groupBy { it.name.normalized() }
                    .map { (_, talukGroup) ->
                        val talukPrimary = talukGroup.first()
                        val talukFallback = talukGroup.drop(1).firstOrNull() ?: talukPrimary
                        val mergedHoblis = (talukPrimary.hoblis + talukFallback.hoblis)
                            .groupBy { it.name.normalized() }
                            .map { (_, hobliGroup) ->
                                val hobliPrimary = hobliGroup.first()
                                val gps = hobliGroup.flatMap { it.gramPanchayats }
                                    .filter { it.isNotBlank() }
                                    .distinctBy { it.normalized() }
                                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })
                                hobliPrimary.copy(gramPanchayats = gps.ifEmpty { listOf(talukPrimary.name) })
                            }
                            .ifEmpty { listOf(KarnatakaHobli("${talukPrimary.name} Hobli", listOf(talukPrimary.name))) }
                        talukPrimary.copy(hoblis = mergedHoblis)
                    }
                primary.copy(taluks = mergedTaluks)
            }
        return KarnatakaHierarchy(mergedDistricts)
    }

    private fun List<String>.sortedNatural(): List<String> = distinctBy { it.normalized() }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })
}

object KarnatakaAdminData {
    private fun fallbackHoblis(taluk: String) = listOf(KarnatakaHobli("$taluk Hobli", listOf(taluk)))

    val districts: List<KarnatakaDistrict> = listOf(
        KarnatakaDistrict("Bagalkote", listOf("Badami", "Bagalkote", "Bilagi", "Guledgudda", "Hunagunda", "Ilkal", "Jamkhandi", "Mudhol", "Rabakavi Banahatti", "Teradal").asTaluks()),
        KarnatakaDistrict("Ballari", listOf("Ballari", "Kampli", "Kurugodu", "Sandur", "Siruguppa").asTaluks()),
        KarnatakaDistrict("Belagavi", listOf("Athani", "Bailhongal", "Belagavi", "Chikodi", "Gokak", "Hukkeri", "Kagawad", "Khanapur", "Kittur", "Mudalagi", "Nippani", "Raibag", "Ramdurg", "Savadatti", "Yaragatti").asTaluks()),
        KarnatakaDistrict("Bengaluru Rural", listOf("Devanahalli", "Doddaballapura", "Hosakote", "Nelamangala").asTaluks()),
        KarnatakaDistrict("Bengaluru Urban", listOf("Anekal", "Bengaluru East", "Bengaluru North", "Bengaluru South", "Yelahanka").asTaluks()),
        KarnatakaDistrict("Bidar", listOf("Aurad", "Basavakalyan", "Bhalki", "Bidar", "Chitaguppa", "Hulasuru", "Humanabad", "Kamalnagar").asTaluks()),
        KarnatakaDistrict("Chamarajanagara", listOf("Chamarajanagara", "Gundlupet", "Hanur", "Kollegala", "Yelandur").asTaluks()),
        KarnatakaDistrict("Chikkaballapura", listOf("Bagepalli", "Chikkaballapura", "Chintamani", "Gauribidanur", "Gudibanda", "Sidlaghatta").asTaluks()),
        KarnatakaDistrict("Chikkamagaluru", listOf("Ajjampura", "Chikkamagaluru", "Kadur", "Koppa", "Mudigere", "Narasimharajapura", "Sringeri", "Tarikere").asTaluks()),
        KarnatakaDistrict("Chitradurga", listOf("Challakere", "Chitradurga", "Hiriyur", "Holalkere", "Hosadurga", "Molakalmuru").asTaluks()),
        KarnatakaDistrict(
            "Davanagere",
            listOf(
                KarnatakaTaluk("Channagiri", fallbackHoblis("Channagiri")),
                KarnatakaTaluk("Davanagere", fallbackHoblis("Davanagere")),
                KarnatakaTaluk(
                    "Harihar",
                    listOf(
                        KarnatakaHobli("Myduru Hobli", listOf("Myduru")),
                        KarnatakaHobli(
                            "Harihar Hobli",
                            listOf(
                                "Bannikodu", "Belludi", "Devarabelakere", "Guttur", "Halivana", "Hanagavadi",
                                "Haralahalli", "Jigali", "Kadaranayakanahalli", "Kondajji", "Kokkanur", "Kumbalur",
                                "Kunibelekere", "Nandigavi", "Rajanahalli", "Sarati", "Ukkadagathri", "Vasana",
                                "Yelavatti", "Yelehole"
                            )
                        )
                    )
                ),
                KarnatakaTaluk("Honnali", fallbackHoblis("Honnali")),
                KarnatakaTaluk("Jagaluru", fallbackHoblis("Jagaluru")),
                KarnatakaTaluk("Nyamathi", fallbackHoblis("Nyamathi"))
            )
        ),
        KarnatakaDistrict("Dharwad", listOf("Alnavar", "Annigeri", "Dharwad", "Hubballi", "Hubballi Urban", "Kalghatgi", "Kundgol", "Navalgund").asTaluks()),
        KarnatakaDistrict("Gadag", listOf("Gadag", "Gajendragad", "Lakshmeshwar", "Mundargi", "Naragund", "Ron", "Shirahatti").asTaluks()),
        KarnatakaDistrict("Hassan", listOf("Alur", "Arkalgud", "Arsikere", "Belur", "Channarayapatna", "Hassan", "Holenarasipura", "Sakaleshpura").asTaluks()),
        KarnatakaDistrict("Haveri", listOf("Byadgi", "Hangal", "Haveri", "Hirekerur", "Ranebennur", "Rattihalli", "Savanur", "Shiggaon").asTaluks()),
        KarnatakaDistrict("Kalaburagi", listOf("Afzalpur", "Aland", "Chincholi", "Chitapur", "Jevargi", "Kalaburagi", "Kamalapura", "Kalagi", "Sedam", "Shahabad", "Yadrami").asTaluks()),
        KarnatakaDistrict("Kodagu", listOf("Kushalanagara", "Madikeri", "Ponnampet", "Somwarpet", "Virajpet").asTaluks()),
        KarnatakaDistrict("Kolar", listOf("Bangarapet", "Kolar", "Malur", "Mulbagal", "Srinivaspur").asTaluks()),
        KarnatakaDistrict("Koppal", listOf("Gangavathi", "Kanakagiri", "Karatagi", "Koppal", "Kukanur", "Kushtagi", "Yelburga").asTaluks()),
        KarnatakaDistrict("Mandya", listOf("Krishnarajpet", "Maddur", "Malavalli", "Mandya", "Nagamangala", "Pandavapura", "Srirangapatna").asTaluks()),
        KarnatakaDistrict("Mysuru", listOf("Heggadadevanakote", "Hunsur", "Krishnarajanagara", "Mysuru", "Nanjangud", "Periyapatna", "Piriyapatna", "Saragur", "Tirumakudalu Narasipura").asTaluks()),
        KarnatakaDistrict("Raichur", listOf("Devadurga", "Lingsugur", "Manvi", "Maski", "Raichur", "Sindhanur", "Sirwar").asTaluks()),
        KarnatakaDistrict("Ramanagara", listOf("Channapatna", "Harohalli", "Kanakapura", "Magadi", "Ramanagara").asTaluks()),
        KarnatakaDistrict("Shivamogga", listOf("Bhadravati", "Hosanagara", "Sagar", "Shikaripura", "Shivamogga", "Sorab", "Thirthahalli").asTaluks()),
        KarnatakaDistrict("Tumakuru", listOf("Chikkanayakanahalli", "Gubbi", "Koratagere", "Kunigal", "Madhugiri", "Pavagada", "Sira", "Tiptur", "Tumakuru", "Turuvekere").asTaluks()),
        KarnatakaDistrict("Udupi", listOf("Brahmavara", "Byndoor", "Hebri", "Kapu", "Karkala", "Kundapura", "Udupi").asTaluks()),
        KarnatakaDistrict("Uttara Kannada", listOf("Ankola", "Bhatkal", "Dandeli", "Haliyal", "Honnavar", "Joida", "Karwar", "Kumta", "Mundgod", "Siddapura", "Sirsi", "Yellapura").asTaluks()),
        KarnatakaDistrict("Vijayanagara", listOf("Harapanahalli", "Hoovina Hadagali", "Hagaribommanahalli", "Hospet", "Kotturu", "Kudligi").asTaluks()),
        KarnatakaDistrict("Vijayapura", listOf("Almel", "Babaleshwar", "Basavana Bagewadi", "Chadchan", "Devara Hipparagi", "Indi", "Kolhar", "Muddebihal", "Nidagundi", "Sindagi", "Talikoti", "Tikota", "Vijayapura").asTaluks()),
        KarnatakaDistrict("Yadgir", listOf("Gurmitkal", "Hunsgi", "Shahapur", "Shorapur", "Vadagera", "Yadgir").asTaluks())
    )

    val defaultHierarchy = KarnatakaHierarchy(districts)

    fun districtNames(): List<String> = defaultHierarchy.districtNames()

    fun talukNames(district: String): List<String> = defaultHierarchy.talukNames(district)

    fun hobliNames(district: String, taluk: String): List<String> = defaultHierarchy.hobliNames(district, taluk)

    fun gramPanchayatNames(district: String, taluk: String, hobli: String): List<String> = defaultHierarchy.gramPanchayatNames(district, taluk, hobli)

    private fun List<String>.asTaluks(): List<KarnatakaTaluk> = map { KarnatakaTaluk(it, fallbackHoblis(it)) }
}

fun String.normalized(): String = trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

fun String.equalsNormalized(other: String): Boolean = normalized() == other.normalized()
