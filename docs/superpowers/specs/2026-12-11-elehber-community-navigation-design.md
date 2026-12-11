# Ələhbər söhbət, tədbir və naviqasiya layihəsi

Tarix — 11 dekabr 2026

Vəziyyət — istifadəçi təsdiqləyib; yerli tətbiq və backend implementasiyası hazırlanıb, istehsal deploy-u ayrıca mərhələdir.

## Məqsəd

Ələhbərdə Moto Taksi adı saxlanılmaqla ümumi söhbət, şəkillər, tədbirlər və şəxsi yazışmalar yaratmaq. Zakaz Qrupunda həmin söhbəti yalnız səssiz izləmək mümkün olsun. Müştəri və sürücü sifarişin içindən yazışa bilsin. Kuryer başqa xəritə tətbiqinə çıxmadan sifariş üzrə naviqasiya etsin.

Sadə ekranlar, aydın düymələr, mövcud reklamlar və sürətli çat əsas tələblərdir. Mövcud sifariş qəbulunu və bildiriş auditoriyalarını qorumaq vacibdir.

## Araşdırılmış mövcud quruluş

- Ələhbər və Zakaz Qrupu Flutter tətbiqləridir. Admin panel React Native, backend Spring Java 17-dir.
- Köhnə Moto Taksi çatı `groupId=1` istifadə edir. Sifariş lenti `0` və `1` qruplarını birlikdə oxuyur. Hətta tətbiqdən yazılan bəzi həqiqi sifarişlər də `1` qrupuna yazılır.
- Köhnə `/api/chats` və `/topic/sifarisqrupu` axını şəxsi yazışma üçün uyğun deyil. Məxfi mesajlar bu axına göndərilməməlidir.
- Mövcud `PushAuth` hesabı təsdiqləyir. Push cihazları tətbiq və aktiv rol üzrə ayrılır.
- Sifarişdə `customerId` və qəbul etmiş `courierId` var. Təklif almış, amma qəbul etməmiş kuryer söhbət iştirakçısı sayılmır.
- Profil şəkli `identifyPhoto[0]`-dır. Digər indekslərdə sənədlər ola bilər. Onlar saxlanılmalıdır.
- Ələhbərdə Google Maps və Directions var, naviqasiya düyməsi xarici tətbiq açır. Kuryer məkan axını və arxa plan xidməti artıq mövcuddur.
- Ələhbər hazırda Android API 24 və iOS 15 minimumunu istifadə edir. Flutter 3.44.2, Android Gradle Plugin 9.1.1 var. iOS-da CocoaPods aktivdir, Flutter SwiftPM söndürülüb.
- Reklam yerləşdirilməsi ümumi çat sırasındakı hər beş mesajdan sonra işləyir. Səhifə daxilindəki indeksə bağlanmamalıdır.

## Yanaşmalar və istifadəçinin seçimi

1. Google Navigation SDK ilə tətbiqdaxili naviqasiya. Döngələr, səsli istiqamətlər və marşrutun yenilənməsi SDK tərəfindən idarə olunur. Billing, Navigation SDK aktivləşdirilməsi və native xəritə inteqrasiyasının yenilənməsi tələb olunur.
2. Mövcud Google Maps və Directions üzərində xüsusi marşrut ekranı. Mövcud quruluşa daha yaxındır, amma tam naviqasiya davranışlarını ayrıca qurmaq və sınamaq lazımdır.

İstifadəçi birinci yanaşmanı seçdi. Backenddə qlobal söhbəti köhnə sifariş cədvəlindən ayrı saxlamaq müəllifin texniki seçimidir. Bununla həqiqi köhnə sifarişlər saxlanılır və yeni söhbətlər sifariş lentinə düşmür.

## Bölmələr və istifadə axını

### Qlobal söhbət

- Mövcud Moto Taksi girişinin adı saxlanılır. Ələhbərdə bu giriş yeni qlobal söhbəti açır.
- Yeni global söhbət boş tarixçə ilə başlayır. Köhnə qarışıq sifariş qeydləri ora daşınmır və silinmir. Bu, məlumat qarışmasının qarşısını almaq üçün müəllifin seçimidir.
- Başlıqda yığcam Tədbirlər və Mesajlar girişləri olur. Söhbət ekranına əlavə statistika panelləri yığılmır.
- Mesaj sətrində solda profil şəkli, yanında ad, mətn və ya şəkil, kiçik vaxt göstərilir. Şəkil üçün ölçüsü sabit önizləmə və böyütmə pəncərəsi olur.
- Mətn və şəkil göndərmək, öz mesajını düzəltmək və silmək, mesaja cavab vermək mümkündür. Admin qlobal mesajı silə və mövcud yazı qadağasını tətbiq edə bilir.
- Müştəri və kuryer yaza bilir. Deaktiv və yazması bloklanmış hesablar üçün server yoxlaması olur.
- Zakaz Qrupunda eyni Moto Taksi bölməsi bu axının yalnız oxunan versiyasını göstərir. Yazı sətri əvəzinə Ələhbərdə yaz düyməsi olur. Quraşdırılıbsa Ələhbər açılır, əks halda uyğun mağaza keçidi açılır.
- Zakazda qlobal söhbət üçün push, lokal səs və mesaj bildirişi yaradılmır. Ələhbərdə ayrıca söhbət bildiriş seçimi olur. Bu, kuryerin işə onlayn çıxması ilə qarışdırılmır.
- Zakazın ana sifariş lenti və Ələhbərin suşi sifarişləri yeni qlobal axını oxumur. Köhnə `0` və `1` sifariş məlumatlarının mənası dəyişdirilmir.
- Aktiv çat reklamları əvvəlki kartlarla qalır. Yeni qlobal axının server tərəfindən təyin olunan dəyişməz ardıcıllığı hər beş mesajdan sonra reklam yeri verir. Səhifələmə və yenidən daxilolma reklam yerlərini dəyişmir. Silinmiş mesaj üçün ardıcıllıq yenidən nömrələnmir.

### Profil şəkli

- Şəkilsiz müştərinin ilk göndərmə cəhdində bir dəfə profil şəkli pəncərəsi göstərilir.
- Şəkil yüklə düyməsi mövcud imgbb yükləmə quruluşundan istifadə edir. Yükləmə və profilin saxlanılması uğurla bitdikdən sonra mesaj göndərilməsinə davam edilir.
- Başqa vaxt yükləyərəm seçimi bir dəfəlik qərar kimi hesab üzrə serverdə saxlanılır. Sonra İstədiyiniz zaman Hesab bölməsindən profil şəklinizi dəyişdirə bilərsiniz məlumatı göstərilir və mesaj göndərilə bilir.
- Müştəri və kuryerin Hesab səhifəsində profil şəkli, yükləmə vəziyyəti və şəkli dəyiş düyməsi olur.
- Yalnız `identifyPhoto[0]` dəyişir. Digər şəkillər və şəxsi hesab məlumatları göndərilən tam istifadəçi obyektləri ilə əzilməməlidir. Ayrı authenticated profil əməliyyatı istifadə olunur.
- Başqalarına göstərilən profil cavabı yalnız ad, profil şəkli və icazəli əlaqə məlumatlarını ehtiva edir. Şifrə və sənəd şəkilləri qaytarılmır.

### Tədbirlər

- Tədbirlər səhifəsində sadə aktiv tədbir siyahısı və Yeni tədbir düyməsi olur.
- Yaratma forması hazır başlıq seçimi və ya öz başlığı, vaxt və istəyə bağlı görüş yeri ilə məhdudlaşır. Vaxt ilkin olaraq indi seçilir.
- İlkin hazır başlıqlar arasında Çay içirəm, gələn var olur. Admin hazır başlıqları əlavə, redaktə və deaktiv edə bilir.
- Tədbirin yaradıcısı ilkin iştirakçıdır. Qoşul və ayrıl eyni hesab üçün təkrar iştirak yaratmır.
- Kartda başlıq, vaxt, yer varsa yer və iştirakçı sayı göstərilir. Detalda iştirakçıların şəkli, adı və Əlaqə düyməsi olur.
- Telefon və şəxsi mesaj seçimləri tədbirə qoşulmuş şəxslər üçün açılır. Qoşulmamış izləyiciyə telefon siyahısı verilməməlidir.
- Qlobal çata göndər yaradıcının və adminin əməliyyatıdır. Təkrar toxunuş eyni tədbirin eyni paylaşımını çoxaltmır. Çat kartı canlı tədbir vəziyyətini göstərir və Qoşul düyməsi işləyir.
- Yaradıcının və adminin Tədbiri bitir əməliyyatı var. Qarışıqlığı azaltmaq üçün vaxtdan 24 saat sonra tədbir avtomatik bitmiş kimi görünür. Bu müddət müəllifin təklifidir.
- Bitmiş və ləğv edilmiş tədbirin köhnə çat kartından yenidən qoşulmaq olmur.
- Zakazın oxunan qlobal çatında tədbir kartı görünür. Qoşulmaq və mesaj yazmaq Ələhbərdə davam edir.

### Şəxsi mesajlar

- Ələhbərin Mesajlar səhifəsində söhbətlər, son mesaj və oxunmamış say görünür.
- Qlobal çatda istifadəçinin adına və ya şəklinə toxunmaq kiçik profil pəncərəsi və Mesaj yaz düyməsi açır. Tədbir iştirakçılarından da eyni şəxsi çata keçilir.
- İki hesab arasında bir əsas şəxsi söhbət yaradılır. Özünə şəxsi söhbət yaratmaq olmur.
- Mətn, cavab və oxunma göstəricisi dəstəklənir. Şəkil göndərmə bu mərhələdə istifadəçinin istədiyi qlobal çata aiddir. Şəxsi mesajlarda reklam göstərilmir.
- Yalnız söhbətin iştirakçıları tarixçəni oxuya, mesaj göndərə və oxunma vəziyyətini dəyişə bilir. Admin panelin ümumi çat ekranına şəxsi mətnlər ötürülmür.
- Bloklanmış hesab yazışa bilmir. İstifadəçi istəmədiyi şəxsdən yeni şəxsi mesajları bloklaya bilir.
- İstifadəçilərarası blok şəxsi söhbətə aiddir. Aktiv sifarişdə müştəri ilə təyin olunmuş kuryerin zəruri yazışması açıq qalır. Sistem üzrə deaktiv hesabın girişi isə bütün axınlarda bağlanır. Bu sərhəd müəllifin seçimidir.

### Sifarişin şəxsi çatı

- Hər sifariş və qəbul etmiş kuryer cütü üçün ayrıca söhbət olur. İştirakçılar həmin sifarişin müştərisi və qəbul etmiş kuryeridir.
- Sifariş kartında Əlaqə daxilində Zəng et və Mesaj yaz göstərilir. WhatsApp seçimi bu sifariş əlaqəsindən çıxır.
- Mətn sahəsinin üstündə rol və statusa uyğun yığcam hazır mesajlar olur. Məsələn Yoldayam, Mən çatdım, Bir azdan düşürəm.
- Kuryer dəyişdirilərsə köhnə kuryerin girişi dərhal bağlanır. Hər oxuma və göndərmə serverdə cari sifarişlə yoxlanılır.
- Yeni kuryer üçün təmiz söhbət açılır. O, əvvəlki kuryerin yazışmasını görmür. Müştəri əvvəlki hissəni yalnız oxunan şəkildə görə bilir. Növbədəki şəxsi push da göndərilməzdən əvvəl cari sifariş təyinatı ilə yoxlanılır. Bu, məxfilik üçün müəllifin seçimidir.
- Tamamlanmış və ləğv edilmiş sifarişin çatı iştirakçılar üçün oxunan tarixçə kimi qalır, yeni mesaj qəbul etmir. Bu, müəllifin təklifidir.
- Müştəri və kuryerin şəxsi söhbəti sifariş söhbətindən ayrı saxlanılır.

## Backend və məlumat axını

- Yeni global mesaj, şəxsi söhbət, iştirakçı, mesaj, oxunma vəziyyəti, tədbir, tədbir iştirakçısı və hazır tədbir başlığı üçün ayrıca cədvəllər olur.
- Global mesajın server sırası və vaxtı serverdə yaranır. Müştəridən gələn göndərən adı, id-si və vaxtı həqiqət kimi qəbul edilmir.
- Şəxsi söhbət, sifariş söhbəti və tədbir iştirakçılığı üçün unikal məhdudiyyətlər qoyulur. Paralel qoşulmalar və göndərmə təkrarları idempotent açarla idarə olunur.
- Mesajlar başlanğıcda son 40 qeyd ilə gəlir. Daha köhnə mesajlar `beforeId`, bərpa zamanı yeniləri `afterId` ilə yüklənir. Limit serverdə məhdudlaşdırılır.
- Söhbət mesajları `(conversation_id,id)` indeksi ilə alınır. Ad və profil şəkli toplu gətirilir, hər mesaj üçün ayrıca sorğu göndərilmir.
- Yeni API `/api/v5/social` daxilində hesabın mövcud authenticated sessiyası ilə işləyir. Əməliyyat icazələri serverdə yoxlanılır.
- WebSocket üçün yeni authenticated istifadəçi növbəsi əlavə olunur. Şəxsi mətn ümumi `/topic/sifarisqrupu` üzərinə çıxmır. Başqasının istifadəçi növbəsinə abunə olmaq qadağan edilir.
- Əvvəlki sifariş WebSocket müştərilərinin bağlantısı saxlanılır. Şəxsi axına keçid hüququ yalnız authenticated bağlantıya verilir.
- REST tarixçə həqiqət mənbəyidir. Socket yenilənməsi itərsə tətbiq açıldıqda və bağlantı qayıtdıqda son server id-si ilə boşluq tamamlanır.
- Mesaj əvvəl serverdə saxlanılır, commit-dən sonra socket/push hadisəsi yaranır. Push mətnində şəxsi söhbət məzmunu saxlanılmır.
- Yeni global və şəxsi mesaj bildirişləri yalnız ELEHBER cihazlarına yönəlir. ZAKAZ filtrinin həm növbəyə salınarkən, həm göndərilərkən testi olur.
- Şəkil mesajında server yalnız icazəli HTTPS şəkil keçidini qəbul edir. Fayl tipi, ölçü və mətn uzunluğu məhdudlaşdırılır. Ümumi sürət limitləri təsadüfi çoxsaylı göndərişləri saxlayır.
- Şəkil önizləməsinin ölçüsü əvvəlcədən ayrılır, keş və yüklənmə görünüşü olur. Şəkil gələndə bütün çatın mövqeyi dəyişmir.
- Mesaj göndərilməsi uğursuz olarsa qaralama qalır və təkrar göndərmək olur. Təkrar eyni server mesajını yaratmır.

## Admin panel

- Mövcud Moto Taksi çat girişi yeni qlobal söhbəti göstərir. Sifariş qrupu əvvəlki sifariş axını ilə davam edir.
- Admin global mesaj yaza və silə, istifadəçinin yazı qadağasını idarə edə bilir. Bildiriş göndərmə əməliyyatı yalnız Ələhbərin yeni qlobal auditoriyasına aiddir.
- Tədbirlər üçün sadə siyahı və hazır başlıqlar idarəsi əlavə olunur. Admin tədbir yarada, bitirə, ləğv edə və qlobal çata paylaşa bilir.
- Native Android admin marşrut icazələri yeni endpointlər üçün genişləndirilir. Admin şifrəsi JavaScript daimi yaddaşına çıxarılmır.
- Mövcud tarix üzrə qruplanma, yuxarı səhifələmə, sticky tarix və aşağıya keç düyməsi saxlanılır. Tarixçəyə baxarkən gələn mesaj ekranı aşağı atmır.

## Google Navigation SDK

- Seçilmiş provayder Google Navigation SDK-dır. Google Cloud layihəsində billing və Android/iOS Navigation SDK aktiv olmalıdır. Mövcud Maps açarının bunlara icazəsi ayrıca yoxlanılır.
- Ən yeni rəsmi Flutter paketi `google_navigation_flutter 0.13.0` Android API 24 və iOS 17 minimumunu tələb edir. iOS inteqrasiyası SwiftPM tələb edir. Tətbiq hazırda iOS 15-dir. iOS 17 minimumuna keçid istifadəçinin layihə təsdiqində ayrıca təsdiqləməli olduğu əsas uyğunluq qərarıdır.
- Plugin Google Maps SDK-nı özü gətirir. İki uyğunsuz native Maps asılılığını yanaşı saxlamaq əvəzinə Ələhbərin Google xəritə ekranları həmin paketin adi xəritə komponentinə keçirilir. Koordinat və marker uyğunlaşdırılması ayrıca xəritə qatında həll olunur.
- Waze-dən kopyalanmış ekran əvəzinə iri döngə göstərişi, qalan məsafə/vaxt, təkrar mərkəzləşdir və səsi aç/bağla düymələri ilə Ələhbərin rənglərinə uyğun görünüş qurulur. Məcburi Google mətnləri saxlanılır.
- Yeni sifariş qəbulundan sonra `to_customer` mərhələsində götürülmə ünvanı, `on_the_way` mərhələsində təyinat ünvanı seçilir. Qəbul etməmiş sifariş üçün avtomatik aktiv naviqasiya başlanmır.
- Status dəyişikliyi hədəfi yeniləyir. Çat və əlaqə pəncərəsinin açılması sifarişi və məkan göndərişini dayandırmır.
- İcazə, istifadə şərtləri və route status nəticələri yoxlanılır. Koordinat və marşrut yoxdursa anlaşılır xəta və yenidən yoxla olur. Xarici xəritəyə avtomatik yönləndirmə olmur.
- Naviqasiyadan geri çıxmaq sifarişi ləğv etmir. Sifariş tamamlandıqda/ləğv olunduqda və hesabdan çıxışda SDK naviqasiyası dayandırılır.
- SDK məkan hadisəsi ilə mövcud serverə məkan göndərişi arasında bir idarə olunan axın olur. Paralel GPS axınlarının batareya sərfiyyatı və təkrar göndərişləri yoxlanılır. SDK-nın olduğu kimi arxa plan problemi həll etdiyi fərz edilmir.
- Android foreground xidməti, iOS background location, ekran kilidi və tətbiqdən kənara çıxış ayrıca real cihaz sınağı tələb edir. Emulator marşrut simulyasiyası real cihaz sınağı ilə eyni sayılmır.
- Azərbaycanda real götürülmə və təyinat koordinatları ilə route mövcudluğu yoxlanılır. İki təkər rejimi həmin bölgədə dəstəklənməzsə sürücülük rejimi aydın və ardıcıl istifadə olunur.

## Qurulma ardıcıllığı

1. Backenddə authenticated social əsasları, icazələr, mesaj səhifələməsi, profil şəkli və testlər.
2. Ələhbər global söhbət və Zakazda səssiz oxunan ekran. Reklam və sifariş izolyasiyasının yoxlanması.
3. Tədbirlər, şəxsi və sifariş söhbətləri, Əlaqə keçidləri və admin idarəsi.
4. Native Google xəritə uyğunlaşdırılması, Google Navigation SDK və sifariş status inteqrasiyası.
5. Android və iOS yığılması, emulator və mümkün olan real cihaz sınaqları. Sonra backend əvvəl, yeni tətbiqlər sonra olmaqla geriyə uyğun yayım.

Məhsul versiyası, minimum versiya ekranı və mağaza linkləri yalnız buraxılış hazırlanarkən birlikdə yoxlanılır. Bu sənəd istehsal serverində dəyişiklik etmir və sessiyaları sıfırlamır.

## Qəbul yoxlamaları

- İki Ələhbər hesabı arasında mətn və şəkil gedir. Müştəri və kuryer eyni global söhbəti görür.
- Eyni global mesaj Zakaz Moto Taksi ekranında görünür, Zakaz ana sifariş lentində görünmür. Zakazdan göndərmək olmur, həmin cihaza global push və səs gəlmir.
- Həqiqi sifariş bildirişləri əvvəlki tətbiq, rol, mute və onlayn qaydalarını saxlayır.
- Profil pəncərəsi eyni hesab üçün bir dəfə göstərilir. Yükləmə və sonradan dəyişmə digər sənəd şəkillərini saxlayır.
- Tarixçəni yuxarı açmaq, bağlantını kəsib bərpa etmək və şəkil yüklənməsi mesajları çoxaltmır, reklam sırasını və scroll mövqeyini pozmur.
- Tədbir yaratmaq, qoşulmaq/ayrılmaq, qlobal kartdan qoşulmaq və bitmiş tədbirdən qoşulmanın rədd edilməsi işləyir.
- Üçüncü hesab şəxsi və sifariş mesajlarını REST və WebSocket ilə oxuya/göndərə bilmir. Kuryer dəyişəndə əvvəlkinin girişi bağlanır.
- Sifariş əlaqəsində Mesaj yaz düzgün order söhbətini açır. Hazır mesajlar göndərilir, terminal sifarişdə göndərmə bağlanır.
- Naviqasiya sifarişin mərhələsinə uyğun hədəfi açır, status dəyişikliyini izləyir, xarici xəritə açmır və bitmiş sifarişdən sonra dayanır.
- Android və iOS-da portret/landşaft, klaviatura və safe area daxilində daşma olmur. Admin native marşrutları release quruluşunda işləyir.
- Yoxlanmamış Cloud aktivləşdirməsi, real cihaz və ya canlı push addımları yekun hesabatda açıq göstərilir.

## Təsdiq gözləyənlər

- Ümumi ekran və məlumat axını layihəsi.
- Google SDK üçün Ələhbərin minimum iOS versiyasının 15-dən 17-yə keçirilməsi. Android minimumu 24 olaraq qalır.
- Müəllifin sadəlik üçün təklif etdiyi tədbirlərin 24 saat sonra bitməsi və terminal sifariş çatının yalnız oxunan qalması. İstifadəçi bunları dəyişə bilər.
- Yoxlamadan sonra müəllifin müəyyən etdiyi sərhədlər — təmiz qlobal tarixçə, kuryer dəyişəndə yeni söhbət və şəxsi blokun aktiv sifariş əlaqəsinə təsir etməməsi.

## Mənbələr

- https://developers.google.com/maps/documentation/cross-platform/navigation
- https://pub.dev/packages/google_navigation_flutter/versions/0.13.0
- https://github.com/googlemaps/flutter-navigation-sdk
