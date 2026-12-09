package uz.hamroh.app.data

import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.LegalDocStatus
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.LegalSection

object HamrohLegalContent {

  private val unresolvedPlaceholderTokens =
    listOf(
      "[Korxonaning",
      "[STIR]",
      "[Manzil]",
      "[Rasmiy elektron pochta]",
      "[Telefon yoki rasmiy aloqa kanali]",
      "[Domen]",
      "tasdiqlanganidan keyin belgilanadi",
    )

  fun containsUnresolvedPlaceholders(text: String): Boolean =
    unresolvedPlaceholderTokens.any { token -> text.contains(token) }

  val ownerTermsSections: List<LegalSection> =
    listOf(
      LegalSection(
        number = "1",
        title = "1. Umumiy qoidalar",
        bodyBlocks =
          listOf(
            "1.1. Hamroh — shaharlar va hududlar o‘rtasida safar qiluvchi haydovchilar hamda yo‘lovchilarni o‘zaro bog‘lovchi raqamli platforma.",
            "1.2. Platformaning asosiy maqsadi safar xarajatlarini kamaytirish, qulay transport imkoniyatlarini yaratish, haydovchi va yo‘lovchilar o‘rtasidagi ishonchni oshirishdan iborat.",
            "1.3. Hamroh orqali foydalanuvchilar:",
            "• Safar e’lonlarini joylashtirishi;\n• Mos haydovchi yoki yo‘lovchilarni topishi;\n• Safar narxini kelishishi;\n• Bandlov yaratishi;\n• O‘zaro yozishishi;\n• Safar shartlarini tasdiqlashi;\n• Safar yakunida baho va fikr qoldirishi mumkin.",
            "1.4. Hamroh haydovchi va yo‘lovchi o‘rtasida aloqa va kelishuvni tashkil etuvchi platforma hisoblanadi. Transport xizmatini amalda tegishli haydovchi ko‘rsatadi.",
            "1.5. Platformaning ushbu maqomi uning qonunchilikda belgilangan majburiyatlari va javobgarligini bekor qilmaydi.",
            "1.6. Platformadan foydalanishda O‘zbekiston Respublikasi qonunchiligiga va ushbu foydalanish qoidalariga rioya qilish talab etiladi.",
          ),
      ),
      LegalSection(
        number = "2",
        title = "2. Ro‘yxatdan o‘tish va foydalanuvchi hisobi",
        bodyBlocks =
          listOf(
            "2.1. Foydalanuvchi ro‘yxatdan o‘tishda o‘ziga tegishli, haqiqiy ma’lumotlarni kiritishi kerak.",
            "2.2. Foydalanuvchi telefon raqamini amaldagi tasdiqlash tartibiga muvofiq tasdiqlashi lozim.",
            "2.3. Quyidagilar taqiqlanadi:",
            "• Boshqa shaxs nomidan ruxsatsiz hisob ochish;\n• Soxta telefon raqamidan foydalanish;\n• Soxta hujjatlar taqdim etish;\n• Bonuslarni takroran olish maqsadida bir nechta hisob yaratish;\n• Boshqa foydalanuvchining hisobidan ruxsatsiz foydalanish;\n• Hisobni sotish yoki uchinchi shaxsga berish.",
            "2.4. Foydalanuvchi o‘z paroli va hisobga kirish ma’lumotlarining xavfsizligini ta’minlashi kerak.",
            "2.5. Hisobga begona shaxs kirganidan shubhalangan foydalanuvchi imkon qadar tez platformaning yordam xizmatiga murojaat qilishi kerak.",
          ),
      ),
      LegalSection(
        number = "3",
        title = "3. Foydalanuvchi toifalari",
        bodyBlocks =
          listOf(
            "Hamroh platformasida quyidagi asosiy foydalanuvchi toifalari mavjud.",
            "3.1. Yo‘lovchi — Safarga chiqishni rejalashtirayotgan va mos haydovchi izlayotgan foydalanuvchi.",
            "3.2. Shaxsiy haydovchi — O‘z yo‘nalishi bo‘yicha safarga chiqayotgan va yo‘l xarajatlarini bo‘lishish yoki hamroh topish istagidagi haydovchi.",
            "3.3. Professional haydovchi — Yo‘lovchi tashish faoliyati bilan qonuniy asosda shug‘ullanayotgan, tegishli ruxsatnomalar va hujjatlarga ega haydovchi.",
            "3.4. Shaxsiy va professional haydovchilar uchun tegishli talablar amaldagi qonunchilik asosida belgilanadi.",
            "3.5. Shaxsiy haydovchi maqomi qonunchilikda talab qilinadigan litsenziya, ruxsatnoma yoki boshqa majburiyatlardan avtomatik ravishda ozod qilmaydi.",
            "3.6. Foydalanuvchi bitta hisob orqali yo‘lovchi va haydovchi rejimlaridan foydalanishi mumkin. Haydovchi sifatida e’lon joylashtirish va yo‘lovchi olish uchun tegishli verifikatsiyadan o‘tish talab etiladi.",
          ),
      ),
      LegalSection(
        number = "4",
        title = "4. Haydovchini tasdiqlash",
        bodyBlocks =
          listOf(
            "4.1. Haydovchi platformadan haydovchi sifatida to‘liq foydalanishdan oldin shaxsi va transport vositasini tasdiqlashi kerak.",
            "4.2. Tasdiqlash jarayonida amaldagi talablar asosida quyidagi ma’lumotlar so‘ralishi mumkin:",
            "• Shaxsni tasdiqlovchi hujjat;\n• Haydovchilik guvohnomasi;\n• Transport vositasining ro‘yxatdan o‘tganlik hujjati;\n• Avtomobil davlat raqami;\n• Avtomobil rusumi va rangi;\n• Qonunchilikda talab qilinadigan litsenziya va ruxsatnomalar;\n• Tekshiruv uchun zarur boshqa ma’lumotlar.",
            "4.3. Haydovchi faqat foydalanishga qonuniy huquqi bo‘lgan va tegishli talablarga javob beradigan avtomobil bilan safar tashkil qilishi mumkin.",
            "4.4. Hujjatlar muddati tugaganida yoki transport vositasi o‘zgarganida haydovchi tegishli ma’lumotlarni yangilashi kerak.",
            "4.5. Verifikatsiyadan o‘tmagan yoki arizasi rad etilgan haydovchining safar e’loni joylashtirishiga ruxsat berilmaydi.",
            "4.6. Tasdiqlangan haydovchi belgisi tegishli tekshiruv o‘tkazilganini anglatadi, lekin safarning mutlaq xavfsizligiga kafolat bermaydi.",
          ),
      ),
      LegalSection(
        number = "5",
        title = "5. E’lon joylashtirish qoidalari",
        bodyBlocks =
          listOf(
            "5.1. Yo‘lovchi ham, haydovchi ham safar e’loni yaratishi mumkin.",
            "5.2. Har bir e’londa safarga tegishli ma’lumotlar aniq va haqiqiy bo‘lishi kerak:",
            "• Jo‘nash hududi;\n• Borish hududi;\n• Safar sanasi;\n• Jo‘nash vaqti yoki jo‘nash sharti;\n• Yo‘lovchilar yoki bo‘sh o‘rinlar soni;\n• Bir kishilik narx;\n• Bagaj shartlari;\n• Olib ketish shartlari.",
            "5.3. E’londagi bir kishilik boshlang‘ich narx 1 000 so‘mdan kam bo‘lmasligi kerak.",
            "5.4. Foydalanuvchi e’lonni nashr etishdan oldin kiritilgan ma’lumotlarni tekshirishi va tasdiqlashi lozim.",
            "5.5. Quyidagi e’lonlarni joylashtirish taqiqlanadi:",
            "• Soxta safarlar;\n• Mavjud bo‘lmagan bo‘sh o‘rinlar;\n• Ataylab noto‘g‘ri ko‘rsatilgan narx;\n• Noto‘g‘ri avtomobil yoki haydovchi ma’lumotlari;\n• Safarga aloqador bo‘lmagan reklama;\n• Qonunga zid faoliyatni targ‘ib qiluvchi e’lonlar;\n• Boshqa foydalanuvchilarni chalg‘ituvchi takroriy e’lonlar.",
            "5.6. Haydovchi avtomobilning ruxsat etilgan yo‘lovchi sig‘imidan ortiq o‘rin taklif qilishi mumkin emas.",
            "5.7. Muddati tugagan e’lon asosida yangi bandlov yaratishga yo‘l qo‘yilmaydi.",
            "5.8. Boshqa kunga safar tashkil qilish uchun yangi sana va shartlar tasdiqlanishi kerak.",
          ),
      ),
      LegalSection(
        number = "6",
        title = "6. Safarning jo‘nash shartlari",
        bodyBlocks =
          listOf(
            "6.1. Haydovchi safarning jo‘nash shartini amaldagi imkoniyatlardan birini tanlash orqali belgilaydi.",
            "6.2. Belgilangan vaqtda jo‘nash — haydovchi ko‘rsatilgan va kelishilgan vaqtda safarni boshlash majburiyatini oladi.",
            "6.3. O‘rinlar to‘lganda jo‘nash — yo‘lovchi safarning boshlanish vaqti bo‘sh o‘rinlarning to‘lishiga bog‘liq ekanligini oldindan bilishi kerak.",
            "6.4. Hozir jo‘nash — haydovchi safarni yaqin vaqtda boshlashga tayyor ekanligini bildiradi. Aniq uchrashuv shartlari bandlov davomida kelishiladi.",
            "6.5. Haydovchi o‘rinlar to‘lishini kutayotgan bo‘lsa, yo‘lovchiga belgilangan vaqtda ketishini yolg‘on va’da qilishi taqiqlanadi.",
            "6.6. Safar vaqti o‘zgarganda haydovchi yo‘lovchini xabardor qilishi va kelishuvni yangilashi kerak.",
          ),
      ),
      LegalSection(
        number = "7",
        title = "7. Narx belgilash va kelishish",
        bodyBlocks =
          listOf(
            "7.1. Safar narxi haydovchi yoki yo‘lovchi tomonidan taklif qilinadi.",
            "7.2. Tomonlar narxni o‘zaro kelishish huquqiga ega.",
            "7.3. E’londagi narx yakuniy kelishilgan narx hisoblanmaydi.",
            "7.4. Bandlov tasdiqlanishidan oldin bir kishilik narx, yo‘lovchilar soni va jami to‘lov miqdori aniq ko‘rsatilishi kerak.",
            "7.5. Safar ikki tomonlama tasdiqlanganidan keyin narxni bir tomonlama o‘zgartirish taqiqlanadi.",
            "7.6. Qo‘shimcha yo‘lovchi, bagaj, manzil yoki boshqa xizmat uchun narx o‘zgarishi zarur bo‘lsa, tomonlar yangi shartlarga rozilik bildirishi kerak.",
            "7.7. Haydovchi oldindan kelishilmagan qo‘shimcha to‘lovni majburan talab qilishi mumkin emas.",
          ),
      ),
      LegalSection(
        number = "8",
        title = "8. Raqamli safar kelishuvi",
        bodyBlocks =
          listOf(
            "8.1. Safar haydovchi va yo‘lovchi tomonidan o‘zaro tasdiqlanganidan keyin bandlangan hisoblanadi.",
            "8.2. Raqamli safar kelishuvida quyidagilar qayd etiladi:",
            "• Haydovchi va yo‘lovchi;\n• Safar yo‘nalishi;\n• Jo‘nash sanasi va sharti;\n• Transport vositasi;\n• Yo‘lovchilar soni;\n• Kelishilgan jami narx;\n• Olib ketish va tushirish shartlari;\n• Bagaj shartlari;\n• To‘lov usuli.",
            "8.3. Tomonlar tasdiqlashdan oldin barcha shartlarni diqqat bilan tekshirishlari kerak.",
            "8.4. Oddiy chat xabari yoki telefon orqali suhbat tasdiqlangan raqamli kelishuvni avtomatik o‘zgartirmaydi.",
            "8.5. Tasdiqlangan kelishuvga o‘zgartirish kiritish uchun ikki tomonning roziligi talab qilinadi.",
            "8.6. Kelishuv va tegishli tasdiqlash ma’lumotlari nizolarni ko‘rib chiqishda foydalanilishi mumkin.",
          ),
      ),
      LegalSection(
        number = "9",
        title = "9. Haydovchining majburiyatlari",
        bodyBlocks =
          listOf(
            "Haydovchi quyidagilarga majbur:",
            "• Kelishilgan vaqt va joyga yetib kelish;\n• Yo‘lovchini kelishilgan manzilgacha olib borish;\n• Kelishilgan narxga rioya qilish;\n• Haqiqiy bo‘sh o‘rinlar sonini ko‘rsatish;\n• Transport vositasini soz holatda saqlash;\n• Yo‘l harakati qoidalariga rioya qilish;\n• Yo‘lovchilarga hurmat bilan munosabatda bo‘lish;\n• Kechikish yoki safar o‘zgarishi haqida xabar berish;\n• Safar davomida yo‘lovchilarning xavfsizligini ta’minlash uchun zarur choralarni ko‘rish;\n• Kelishilgan bagaj shartlariga rioya qilish.",
            "Haydovchiga quyidagilar taqiqlanadi:",
            "• Yo‘lovchini roziligisiz boshqa haydovchiga topshirish;\n• Tasdiqlangan avtomobil o‘rniga kelishilmagan avtomobil bilan kelish;\n• Mast yoki transport boshqarishga yaroqsiz holatda safar qilish;\n• Yo‘lovchini majburan boshqa manzilda tushirib qoldirish;\n• Xavfsizlik kamaridan foydalanishga to‘sqinlik qilish;\n• Haydash vaqtida ilovadan xavfli tarzda foydalanish;\n• Yo‘lovchiga nisbatan tahdid, tazyiq yoki haqorat qilish;\n• Kelishilgan narxdan ortiq pulni majburan talab qilish.",
          ),
      ),
      LegalSection(
        number = "10",
        title = "10. Yo‘lovchining majburiyatlari",
        bodyBlocks =
          listOf(
            "Yo‘lovchi quyidagilarga majbur:",
            "• Kelishilgan vaqt va joyda tayyor bo‘lish;\n• Yo‘lovchilar sonini to‘g‘ri ko‘rsatish;\n• Bagaj haqida oldindan xabar berish;\n• Kelishilgan safar haqini to‘lash;\n• Avtomobilga zarar yetkazmaslik;\n• Haydovchi va boshqa yo‘lovchilarga hurmat bilan munosabatda bo‘lish;\n• Safar xavfsizligi qoidalariga rioya qilish;\n• Safarga chiqa olmasa haydovchini imkon qadar tez xabardor qilish.",
            "Yo‘lovchiga quyidagilar taqiqlanadi:",
            "• Kelishilganidan ortiq yo‘lovchi bilan kelish;\n• Taqiqlangan yoki xavfli yuklarni olib chiqish;\n• Haydovchini xavfli tezlikda yurishga majburlash;\n• Haydovchini ataylab chalg‘itish;\n• Safar haqini asossiz ravishda to‘lashdan bosh tortish;\n• Haydovchi yoki boshqa yo‘lovchilarga tahdid qilish.",
          ),
      ),
      LegalSection(
        number = "11",
        title = "11. Safarni boshlash va yakunlash",
        bodyBlocks =
          listOf(
            "11.1. Safarni tasdiqlash uchun platformada tegishli raqamli kodlar qo‘llaniladi.",
            "11.2. Safarni boshlash kodi yo‘lovchiga tegishli bo‘lib, haydovchiga oldindan ko‘rsatilmaydi.",
            "11.3. Yo‘lovchi avtomobil va haydovchi ma’lumotlarini tekshirgach, safarga chiqqanidan keyin boshlash kodini haydovchiga beradi.",
            "11.4. Safarni yakunlash kodi yo‘lovchi kelishilgan manzilga yetib kelganidan keyin beriladi.",
            "11.5. Kodlarni muddatidan oldin olish, bosim orqali talab qilish yoki ruxsatsiz aniqlash taqiqlanadi.",
            "11.6. Safarning belgilangan vaqti o‘tib ketishi uning avtomatik ravishda yakunlanganini anglatmaydi.",
            "11.7. Safar holati bo‘yicha muammo yuzaga kelganda tomonlar platformaning mavjud murojaat mexanizmlaridan foydalanishlari mumkin.",
          ),
      ),
      LegalSection(
        number = "12",
        title = "12. Safarni bekor qilish",
        bodyBlocks =
          listOf(
            "12.1. Haydovchi yoki yo‘lovchi safarga chiqa olmasa, bandlovni imkon qadar tez bekor qilishi va sababini ko‘rsatishi kerak.",
            "12.2. Quyidagilar bekor qilishga sabab bo‘lishi mumkin:",
            "• Sog‘liq bilan bog‘liq muammo;\n• Transport vositasining nosozligi;\n• Favqulodda holat;\n• Safar rejasining o‘zgarishi;\n• Tomonlardan birining kelishilgan shartlarga rioya qilmasligi;\n• Xavfsizlik bilan bog‘liq xavotirlar.",
            "12.3. Haqiqatan bekor qilingan, yakunlanmagan bandlov uchun safar komissiyasi hisoblanmaydi.",
            "12.4. Safarni boshlab bo‘lgandan keyin yuzaga kelgan muammolar tegishli nizo yoki murojaat tartibida ko‘rib chiqiladi.",
            "12.5. Bitta yo‘lovchining bandlovi bekor qilinishi boshqa yo‘lovchilarning bandlovlarini avtomatik ravishda bekor qilmasligi kerak.",
            "12.6. Ataylab soxta bandlov yaratish, takroriy ravishda kelishuvga rioya qilmaslik va boshqa foydalanuvchilarga zarar yetkazish maqsadidagi bekor qilishlar qoidabuzarlik sifatida ko‘rib chiqilishi mumkin.",
            "12.7. Alohida tasdiqlangan va e’lon qilingan siyosat mavjud bo‘lmasa, bekor qilish uchun avtomatik moliyaviy jarima qo‘llanilmaydi.",
          ),
      ),
      LegalSection(
        number = "13",
        title = "13. To‘lov tartibi",
        bodyBlocks =
          listOf(
            "13.1. Platformaning dastlabki to‘lov modelida yo‘lovchi safar haqini haydovchiga bevosita to‘laydi.",
            "13.2. Tomonlar amaldagi imkoniyatlarga muvofiq naqd pul yoki karta orqali o‘tkazma usulini kelishishlari mumkin.",
            "13.3. Safar narxi O‘zbekiston milliy valyutasi — so‘mda belgilanadi.",
            "13.4. Hamroh orqali to‘lanadigan xizmat haqlari, agar mavjud bo‘lsa, foydalanuvchiga oldindan tushunarli tarzda ko‘rsatilishi kerak.",
            "13.5. Platforma qabul qilmagan yoki nazorat qilmagan bevosita to‘lovni avtomatik qaytarish imkoniyati bo‘lmasligi mumkin. Bu holat foydalanuvchining qonuniy talab va murojaat huquqini bekor qilmaydi.",
            "13.6. To‘lovga oid nizolar tomonlar taqdim etgan ma’lumotlar, raqamli kelishuv va mavjud dalillar asosida ko‘rib chiqiladi.",
          ),
      ),
      LegalSection(
        number = "14",
        title = "14. Hamroh xizmat haqi",
        bodyBlocks =
          listOf(
            "14.1. Hamroh muvaffaqiyatli yakunlangan bandlovning kelishilgan jami narxidan haydovchiga belgilangan foiz miqdorida xizmat haqi hisoblaydi.",
            "14.2. Komissiya:",
            "• E’lon joylashtirilganda;\n• Taklif yuborilganda;\n• Bandlov tasdiqlanganda;\n• Safar boshlanganda undirilmaydi.",
            "14.3. Komissiya muvaffaqiyatli yakunlangan bandlov bo‘yicha bir marta hisoblanadi.",
            "14.4. Xizmat haqi hisob-kitobi safarning kelishilgan jami narxi asosida belgilanadi.",
            "14.5. Yo‘lovchidan ushbu komissiya alohida undirilmaydi.",
            "14.6. Komissiya miqdori va tegishli hisob-kitoblar haydovchining shaxsiy kabinetida ko‘rsatiladi.",
            "14.7. Xizmat haqi shartlariga o‘zgartirish kiritilganda foydalanuvchilar oldindan xabardor qilinadi.",
          ),
      ),
      LegalSection(
        number = "15",
        title = "15. Xush kelibsiz bonusi",
        bodyBlocks =
          listOf(
            "15.1. Bonus dasturining talablariga javob beradigan tasdiqlangan haydovchiga belgilangan miqdorda bir martalik reklama krediti taqdim etiladi.",
            "15.2. Bonus faqat Hamroh xizmat haqini qoplash uchun ishlatiladi.",
            "15.3. Bonus:",
            "• Naqd pul hisoblanmaydi;\n• Bank kartasiga chiqarilmaydi;\n• Boshqa foydalanuvchiga o‘tkazilmaydi;\n• Yo‘lovchiga safar haqi sifatida berilmaydi.",
            "15.4. Komissiya birinchi navbatda bonus balansidan qoplanadi.",
            "15.5. Bonus yetarli bo‘lmasa, qolgan summa haydovchining shaxsiy balansidan qoplanadi.",
            "15.6. Bonus va shaxsiy balans alohida hisoblanadi.",
            "15.7. Soxta hisoblar, takroriy ro‘yxatdan o‘tish yoki boshqa firibgarlik usullari orqali bonus olish taqiqlanadi.",
            "15.8. Bonusdan noqonuniy foydalanish aniqlanganda platforma tegishli holatni tekshirish va asossiz hisoblangan bonusni bekor qilish choralarini ko‘rishi mumkin.",
          ),
      ),
      LegalSection(
        number = "16",
        title = "16. O‘zaro muloqot qoidalari",
        bodyBlocks =
          listOf(
            "16.1. Hamroh ichki chat orqali safarga oid masalalarni kelishish imkoniyatini beradi.",
            "16.2. Chatdan quyidagi maqsadlarda foydalanish mumkin:",
            "• Narxni kelishish;\n• Jo‘nash vaqtini aniqlashtirish;\n• Uchrashuv joyini kelishish;\n• Safarga oid savollar berish;\n• Kechikish yoki muammo haqida xabar berish.",
            "16.3. Chat orqali haqorat, tahdid, tazyiq, spam, firibgarlik, nomaqbul reklama va noqonuniy takliflar yuborish taqiqlanadi.",
            "16.4. Telefon raqamlari va tegishli maxfiy aloqa ma’lumotlari ikki tomonlama kelishuv tasdiqlanganidan keyin ruxsat etilgan ishtirokchilarga ochiladi.",
            "16.5. Boshqa foydalanuvchining telefon raqami, yozishmalari yoki shaxsiy ma’lumotlarini uning ruxsatisiz tarqatish taqiqlanadi.",
          ),
      ),
      LegalSection(
        number = "17",
        title = "17. Reyting va sharhlar",
        bodyBlocks =
          listOf(
            "17.1. Safar yakunlangandan keyin tegishli haydovchi va yo‘lovchi bir-biriga baho qoldirishi mumkin.",
            "17.2. Reyting quyidagi mezonlarni qamrab olishi mumkin:",
            "• Vaqtga rioya qilish;\n• Xushmuomalalik;\n• Kelishilgan narxga rioya qilish;\n• Safar shartlariga rioya qilish;\n• Xavfsizlik;\n• Avtomobilning holati va qulayligi.",
            "17.3. Sharhlar haqiqiy safar tajribasiga asoslangan bo‘lishi kerak.",
            "17.4. Soxta baholar, haqoratli sharhlar, tuhmat, tahdid va shaxsiy ma’lumotlarni oshkor qiluvchi fikrlar taqiqlanadi.",
            "17.5. Foydalanuvchi asossiz yoki qoidalarga zid sharh ustidan murojaat qilishi mumkin.",
            "17.6. Salbiy, ammo haqiqiy va qoidalarga muvofiq sharh faqat salbiy bo‘lgani uchun olib tashlanmaydi.",
          ),
      ),
      LegalSection(
        number = "18",
        title = "18. Hamroh Safety — xavfsizlik",
        bodyBlocks =
          listOf(
            "18.1. Foydalanuvchilar safar davomida o‘z xavfsizligiga e’tibor berishlari kerak.",
            "18.2. Yo‘lovchiga avtomobilga chiqishdan oldin quyidagilarni tekshirish tavsiya etiladi:",
            "• Haydovchining shaxsi;\n• Avtomobil rusumi;\n• Avtomobil davlat raqami;\n• Kelishilgan safar yo‘nalishi.",
            "18.3. Hamroh xavfsizlikka oid mavjud imkoniyatlar orqali foydalanuvchilarning murojaatlarini qabul qilishi mumkin.",
            "18.4. SOS, ishonchli kontaktlar, safarni ulashish va GPS kuzatuvi kabi funksiyalar ishga tushirilgan taqdirdagina faol xizmat sifatida taqdim etiladi.",
            "18.5. Hamroh davlat tezkor yordam xizmatlarining o‘rnini bosmaydi.",
            "18.6. Hayot yoki sog‘liq uchun bevosita xavf yuzaga kelganda foydalanuvchi tegishli tezkor yordam xizmatiga murojaat qilishi kerak.",
            "18.7. Xavfsizlik bilan bog‘liq jiddiy holatlar ustuvor tartibda ko‘rib chiqilishi lozim.",
          ),
      ),
      LegalSection(
        number = "19",
        title = "19. Firibgarlik va tizimni suiiste’mol qilish",
        bodyBlocks =
          listOf(
            "Quyidagilar taqiqlanadi:",
            "• Soxta safar va bandlovlar yaratish;\n• Safarni amalda bajarmasdan yakunlangan deb ko‘rsatish;\n• Bonuslardan noqonuniy foydalanish;\n• Reytinglarni sun’iy oshirish;\n• Soxta verifikatsiya ma’lumotlari yuborish;\n• Mavjud bo‘lmagan yo‘lovchi yoki haydovchi hisoblarini yaratish;\n• Platforma orqali topilgan bandlovni komissiyadan qochish maqsadida soxta tarzda bekor qilish;\n• Safar tasdiqlash kodlarini ruxsatsiz olish;\n• Platformaning xavfsizlik mexanizmlarini chetlab o‘tish;\n• Boshqa foydalanuvchilarning maxfiy ma’lumotlarini noqonuniy olish.",
            "19.1. Shubhali faoliyat aniqlanganida holat mavjud dalillar asosida tekshiriladi.",
            "19.2. Bitta shubhali signal foydalanuvchini avtomatik ravishda aybdor deb hisoblash uchun yetarli emas.",
            "19.3. Foydalanuvchiga tegishli holat bo‘yicha tushuntirish berish imkoniyati taqdim etilishi kerak.",
          ),
      ),
      LegalSection(
        number = "20",
        title = "20. Qoidabuzarlik uchun choralar",
        bodyBlocks =
          listOf(
            "Qoidabuzarlikning turi, og‘irligi, takrorlanishi va mavjud dalillarga qarab quyidagi choralar ko‘rib chiqilishi mumkin:",
            "• Ogohlantirish;\n• Qoidalarga zid e’lonni olib tashlash;\n• Hisobni qayta verifikatsiya qilish;\n• Yangi e’lon joylashtirishni vaqtincha cheklash;\n• Ayrim funksiyalardan foydalanishni cheklash;\n• Hisobni vaqtincha yoki doimiy bloklash.",
            "20.1. Moliyaviy jarimalar faqat qonuniy asos va oldindan e’lon qilingan, tasdiqlangan siyosat mavjud bo‘lsa qo‘llanilishi mumkin.",
            "20.2. Jiddiy xavfsizlik xavfi aniqlanganda platforma foydalanuvchilarni himoya qilish maqsadida vaqtinchalik choralar ko‘rishi mumkin.",
            "20.3. Foydalanuvchi o‘ziga nisbatan qo‘llanilgan cheklov ustidan murojaat qilish huquqiga ega.",
          ),
      ),
      LegalSection(
        number = "21",
        title = "21. Shaxsiy ma’lumotlar va maxfiylik",
        bodyBlocks =
          listOf(
            "21.1. Hamroh foydalanuvchilarning shaxsiy ma’lumotlariga xizmatni taqdim etish, verifikatsiya, xavfsizlik, bandlov va qonuniy majburiyatlarni bajarish maqsadida ishlov beradi.",
            "21.2. Telefon raqami, aniq yashash yoki uchrashuv manzili, avtomobil davlat raqami hamda shaxsni tasdiqlovchi hujjatlar ommaviy e’lonlarda oshkor etilmaydi.",
            "21.3. Tasdiqlangan bandlov uchun zarur aloqa va transport ma’lumotlari faqat tegishli ishtirokchilarga belgilangan tartibda ochiladi.",
            "21.4. Haydovchining shaxsni tasdiqlovchi hujjatlari yo‘lovchiga taqdim etilmaydi.",
            "21.5. Shaxsiy ma’lumotlarga ishlov berish, ularni saqlash, himoya qilish, uchinchi shaxslarga taqdim etish va o‘chirish tartibi alohida Maxfiylik siyosatida belgilanadi.",
          ),
      ),
      LegalSection(
        number = "22",
        title = "22. Murojaatlar va nizolar",
        bodyBlocks =
          listOf(
            "22.1. Haydovchi yoki yo‘lovchi quyidagi masalalar bo‘yicha platformaga murojaat qilishi mumkin:",
            "• Kelishilgan narxning o‘zgarishi;\n• Haydovchi yoki yo‘lovchining kelmasligi;\n• Xavfli haydash;\n• Safarning kelishilgan manzilgacha bajarilmasligi;\n• Noto‘g‘ri moliyaviy hisob-kitob;\n• Haqorat yoki tahdid;\n• Soxta e’lon;\n• Shaxsiy ma’lumotlarning noqonuniy tarqatilishi;\n• Boshqa qoidabuzarliklar.",
            "22.2. Murojaatni ko‘rib chiqishda raqamli kelishuv, bandlov tarixi, tegishli yozishmalar va qonuniy ravishda olingan boshqa dalillardan foydalanilishi mumkin.",
            "22.3. Tomonlar murojaat bo‘yicha o‘z tushuntirishlarini berish huquqiga ega.",
            "22.4. Platformaning ichki murojaat tartibi foydalanuvchining sudga yoki tegishli vakolatli davlat organlariga murojaat qilish huquqini cheklamaydi.",
          ),
      ),
      LegalSection(
        number = "23",
        title = "23. Platformaning huquq va majburiyatlari",
        bodyBlocks =
          listOf(
            "Hamroh quyidagi majburiyatlarni oladi:",
            "• Platformaning barqaror va xavfsiz ishlashi uchun zarur choralarni ko‘rish;\n• Foydalanish shartlarini tushunarli shaklda taqdim etish;\n• Shaxsiy ma’lumotlarni himoya qilish;\n• Xizmat haqlarini ochiq ko‘rsatish;\n• Murojaatlarni belgilangan tartibda ko‘rib chiqish;\n• Qoidalarni barcha foydalanuvchilarga adolatli qo‘llash.",
            "Hamroh quyidagi huquqlarga ega:",
            "• Qonunga yoki platforma qoidalariga zid e’lonlarni cheklash;\n• Zarur hollarda foydalanuvchini qayta tekshirish;\n• Firibgarlik holatlarini tekshirish;\n• Platformaning texnik imkoniyatlarini yangilash;\n• Qonunchilikka muvofiq xizmat shartlarini o‘zgartirish.",
          ),
      ),
      LegalSection(
        number = "24",
        title = "24. Javobgarlik va favqulodda holatlar",
        bodyBlocks =
          listOf(
            "24.1. Haydovchi transport xizmatini ko‘rsatish bo‘yicha o‘z zimmasidagi qonuniy va kelishilgan majburiyatlar uchun javob beradi.",
            "24.2. Yo‘lovchi o‘z xatti-harakatlari hamda safar kelishuvi bo‘yicha zimmasiga olgan majburiyatlar uchun javob beradi.",
            "24.3. Hamroh platformani boshqarish, o‘z xizmatlari va qonunchilikda belgilangan majburiyatlari doirasida javobgar hisoblanadi.",
            "24.4. Noqulay ob-havo, yo‘llarning yopilishi, transport nosozligi, internet uzilishi va tomonlarning nazoratidan tashqaridagi boshqa holatlar safarning bajarilishiga ta’sir qilishi mumkin.",
            "24.5. Bunday vaziyatlarda tomonlar bir-birini xabardor qilishi va xavfsizlikni ustuvor deb bilishi kerak.",
            "24.6. Ushbu qoidalarning hech biri qonunchilikda kafolatlangan foydalanuvchi huquqlarini bekor qilmaydi yoki cheklamaydi.",
          ),
      ),
      LegalSection(
        number = "25",
        title = "25. Hisobni yopish",
        bodyBlocks =
          listOf(
            "25.1. Foydalanuvchi o‘z hisobini yopish yoki shaxsiy ma’lumotlariga oid qonuniy huquqlarini amalga oshirish bo‘yicha murojaat qilishi mumkin.",
            "25.2. Hisobni yopish mavjud qonuniy moliyaviy majburiyatlarni avtomatik ravishda bekor qilmaydi.",
            "25.3. Qonunchilik, hisob-kitob yoki nizolarni ko‘rib chiqish uchun saqlanishi zarur ma’lumotlar tegishli muddat davomida saqlanishi mumkin.",
            "25.4. Ma’lumotlarni saqlash va o‘chirish tartibi Maxfiylik siyosatida belgilanadi.",
          ),
      ),
      LegalSection(
        number = "26",
        title = "26. Qoidalarga o‘zgartirish kiritish",
        bodyBlocks =
          listOf(
            "26.1. Hamroh platformaning rivojlanishi yoki qonunchilikdagi o‘zgarishlar sababli foydalanish qoidalarini yangilashi mumkin.",
            "26.2. Muhim o‘zgarishlar foydalanuvchilarga tegishli tartibda oldindan ma’lum qilinadi.",
            "26.3. Zarur hollarda foydalanuvchidan yangilangan qoidalarni qayta tasdiqlash so‘raladi.",
            "26.4. Hujjatning amaldagi versiyasi platformada ochiq holda joylashtiriladi.",
          ),
      ),
      LegalSection(
        number = "27",
        title = "27. Qoidalarni qabul qilish",
        bodyBlocks =
          listOf(
            "27.1. Foydalanuvchi ro‘yxatdan o‘tish jarayonida ushbu qoidalar bilan tanishganini va ularga roziligini faol tasdiqlash orqali bildiradi.",
            "27.2. Qoidalar va Maxfiylik siyosati ro‘yxatdan o‘tmasdan ham o‘qish uchun ochiq bo‘lishi kerak.",
            "27.3. Platforma foydalanuvchi tomonidan qabul qilingan hujjat versiyasi va tasdiqlash vaqtini qayd etadi.",
          ),
      ),
      LegalSection(
        number = "28",
        title = "28. Aloqa ma’lumotlari",
        bodyBlocks =
          listOf(
            "Platforma nomi: Hamroh",
            "Operator: [Korxonaning yuridik nomi]",
            "STIR: [STIR]",
            "Yuridik manzil: [Manzil]",
            "Elektron pochta: [Rasmiy elektron pochta]",
            "Yordam xizmati: [Telefon yoki rasmiy aloqa kanali]",
            "Rasmiy veb-sayt: [Domen]",
            "© Hamroh.",
          ),
      ),
    )

  fun renderSectionsText(sections: List<LegalSection>): String =
    sections.joinToString("\n\n") { sec ->
      buildString {
        append(sec.title)
        sec.bodyBlocks.forEach { block ->
          append("\n")
          append(block)
        }
      }
    }

  fun parseSectionsFromRawText(raw: String): List<LegalSection> {
    if (raw.isBlank()) return ownerTermsSections
    val blocks = raw.split(Regex("\\n{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
    val numberedRegex = Regex("^(\\d+)\\.\\s+(.+)$")
    val parsed = mutableListOf<LegalSection>()
    for (block in blocks) {
      val lines = block.lines()
      val header = lines.firstOrNull()?.trim().orEmpty()
      val match = numberedRegex.matchEntire(header)
      if (match != null) {
        parsed +=
          LegalSection(
            number = match.groupValues[1],
            title = header,
            bodyBlocks = lines.drop(1).filter { it.isNotBlank() },
          )
      }
    }
    return if (parsed.isNotEmpty()) parsed
    else listOf(LegalSection(number = "1", title = "Matn", bodyBlocks = blocks))
  }

  val initialTermsDraft: LegalDocumentVersion by lazy {
    val body =
      "HAMROH PLATFORMASIDAN FOYDALANISH QOIDALARI\n" +
        "Hujjat versiyasi: 1.0 — loyiha\n" +
        "Kuchga kirish sanasi: tasdiqlanganidan keyin belgilanadi.\n" +
        "Platforma operatori: [Korxonaning to‘liq yuridik nomi]\n\n" +
        renderSectionsText(ownerTermsSections)
    LegalDocumentVersion(
      id = "doc_terms_v1_0_draft",
      type = LegalDocType.TERMS_OF_SERVICE,
      version = "1.0 — loyiha",
      language = AppLanguage.UZ,
      title = "Hamroh platformasidan foydalanish qoidalari",
      subtitle = "Loyiha matni · 28 bo‘lim",
      effectiveDateLabel = "Tasdiqlanganidan keyin belgilanadi",
      publishedAtLabel = "Hali rasman nashr qilinmagan",
      operatorLabel = "[Korxonaning to‘liq yuridik nomi]",
      status = LegalDocStatus.DRAFT,
      isLegalReviewed = false,
      isOwnerProvided = true,
      requiresReacceptance = false,
      approvedByRole = null,
      sections = ownerTermsSections,
      fullText = body,
      statusNotice =
        "Ushbu hujjat loyiha maqomida (v1.0 — loyiha). Operator rekvizitlari ([Korxonaning yuridik nomi], [STIR]) to‘ldirilmagan va yuridik kuchga kirish sanasi tasdiqlanmagan.",
    )
  }

  val initialPrivacyNoticeDraft: LegalDocumentVersion by lazy {
    val sections =
      listOf(
        LegalSection(
          number = "1",
          title = "Maxfiylik siyosati holati",
          bodyBlocks =
            listOf(
              "Mustaqil Maxfiylik siyosati hujjati hali loyiha egasi va yuridik mutaxassis tomonidan tasdiqlangan shaklda taqdim etilmagan.",
              "Ushbu bo‘lim sun’iy yuridik bandlar bilan to‘ldirilmaydi; tasdiqlangan hujjat kiritilgandan keyin e’lon qilinadi.",
            ),
        ),
        LegalSection(
          number = "2",
          title = "Qoidalarning 21-bo‘limidagi amaldagi tamoyillar",
          bodyBlocks =
            listOf(
              "21.1. Hamroh foydalanuvchilarning shaxsiy ma’lumotlariga xizmatni taqdim etish, verifikatsiya, xavfsizlik, bandlov va qonuniy majburiyatlarni bajarish maqsadida ishlov beradi.",
              "21.2. Telefon raqami, aniq yashash yoki uchrashuv manzili, avtomobil davlat raqami hamda shaxsni tasdiqlovchi hujjatlar ommaviy e’lonlarda oshkor etilmaydi.",
              "21.3. Tasdiqlangan bandlov uchun zarur aloqa va transport ma’lumotlari faqat tegishli ishtirokchilarga belgilangan tartibda ochiladi.",
              "21.4. Haydovchining shaxsni tasdiqlovchi hujjatlari yo‘lovchiga taqdim etilmaydi.",
              "21.5. Ma’lumotlarni saqlash, himoya qilish va o‘chirish tartibi alohida tasdiqlanadigan Maxfiylik siyosatida belgilanadi.",
            ),
        ),
      )
    val body =
      "HAMROH MAXFIYLIK SIYOSATI (XABARNOMA)\n" +
        "Hujjat versiyasi: 0.1 — loyiha\n\n" +
        renderSectionsText(sections)
    LegalDocumentVersion(
      id = "doc_privacy_v0_1_draft",
      type = LegalDocType.PRIVACY_POLICY,
      version = "0.1 — loyiha",
      language = AppLanguage.UZ,
      title = "Maxfiylik siyosati",
      subtitle = "Tasdiqlangan to‘liq hujjat kutilmoqda",
      effectiveDateLabel = "Tasdiqlanganidan keyin belgilanadi",
      publishedAtLabel = "Hali rasman nashr qilinmagan",
      operatorLabel = "[Korxonaning to‘liq yuridik nomi]",
      status = LegalDocStatus.DRAFT,
      isLegalReviewed = false,
      isOwnerProvided = false,
      requiresReacceptance = false,
      approvedByRole = null,
      sections = sections,
      fullText = body,
      statusNotice =
        "To‘liq Maxfiylik siyosati hali tasdiqlanmagan. Quyida faqat Foydalanish qoidalarining 21-bo‘limida keltirilgan ma’lumotlar aks ettirilgan.",
    )
  }
}
