# Ələhbər sosial bölmələri — buraxılış qeydi

12 dekabr uyğunluq düzəlişi: istifadəçinin tapşırığı ilə legacy UserController və AdminController 8b395eb vəziyyətinə tam qaytarılıb; password JSON sahələri də əvvəlki kimidir. Köhnə adminin sorğu sıfırlaması, profil/şifrə/telefon/rol redaktəsi, bloklama, yaratma və silmə əməliyyatları yeni auth başlığı tələb etmir. Aşağıdakı ilkin şifrə gizlətmə və legacy auth sərtləşdirmə qeydləri tarixi implementasiyanı təsvir edir, hazırkı legacy davranışa aid deyil. Yeni social API-lərin ayrıca autentifikasiyası saxlanılıb.

## Hazır davranış

- Moto Taksi Çat ayrıca sosial mesaj bazası və socket kanalı istifadə edir. Köhnə sifariş axınına mesaj yazmır.
- Ələhbərdə mətn/şəkil, cavab, şəxsi mesaj və tədbirlər. Zakaz Qrupunda yalnız baxış və Ələhbəri açmaq/yükləmək keçidi; sosial push həmişə səssizdir.
- Profil şəkli identifyPhoto[0]; digər sənəd şəkilləri saxlanır. İlk müştəri mesajında bir dəfə şəkil təklifi, Hesabda şəkil dəyişmək.
- Qlobal çat reklamları sabit mesaj sequence dəyərinə əsasən hər beş mesajda saxlanır.
- Şəxsi sifariş çatı yalnız müştəri və hazırkı sürücüyə açıqdır. Sürücü dəyişəndə əvvəlki sürücünün icazəsi ləğv edilir və yeni söhbət açılır. Bitmiş/ləğv edilmiş sifariş yalnız oxunur.
- Tədbirlər: sadə hazır başlıqlar, tarix/saat/yer, qoşulmaq/çıxmaq, qlobal çata paylaşmaq. Qoşulanlar bir-birinin əlaqəsini görə bilər. Admin tədbir və hazır başlıqları idarə edir.
- Admin qlobal mesajları görə, göndərə, dəyişə və silə bilir. Şəxsi mesaj məzmunu admin ekranlarına verilməyib.
- Ələhbərdə Google Navigation SDK; pickup/destination sifariş statusuna uyğun dəyişir. Adi xəritələr də həmin native SDK ilə işləyir. SDK konumu mövcud server konum göndərişinə qoşulur.

## Əməliyyat və uyğunluq

**Bu dəyişikliklər istehsal serverinə deploy edilməyib.** Backend və mobil buraxılış birlikdə planlanmalıdır.

Köhnə açıq User/Admin JSON cavablarında şifrələrin çıxması dayandırılıb; şifrə/telefon dəyişiklikləri autentifikasiya tələb edir. Bütün istifadəçilərin şifrələrini endirib giriş yoxlayan köhnə tətbiqlər yeni backend ilə uyğun deyil. Yeni mobil versiyaları və admin APK-nı birlikdə buraxın, mövcud minimum-versiya mexanizmi ilə köhnə buraxılışları yeniləməyə yönəldin. Geriyə qaytararkən bu təhlükəsizlik fərqini nəzərə alın.

Yeni social_* cədvəlləri mövcud Hibernate ddl-auto=update ilə yaradılır; köhnə sifariş/WhatsApp cədvəlləri dəyişdirilmir və köhnə sifariş mesajları qlobal söhbətə daşınmır. Deploy-dan əvvəl DB ehtiyat nüsxəsi və mövcud rollback proseduru istifadə olunmalıdır.

Qlobal çat bildirişi standart olaraq bağlıdır; Ələhbərdə istifadəçi ayrıca aça bilər. Bu seçim minlərlə sosial bildirişin sifariş bildirişlərini ləngitməsinin qarşısını alır. Şəxsi/sifariş mesajları iştirakçılara ünvanlanır. Zakaz sosial bildiriş qəbul etmir.

## Google Cloud və cihaz yoxlaması

- iOS minimum 17, Android minimum 24. iOS Swift Package Manager və Android desugaring qurulub.
- Mövcud Android/iOS API açarlarının Cloud layihəsində Navigation SDK və uyğun Maps xidmətləri, billing və paket/bundle məhdudiyyətləri yoxlanmalıdır.
- Cloud hesabına bu sessiyada giriş edilməyib; API aktivləşdirmə/billing dəyişdirilməyib.
- Debug Android APK və iOS simulator yığımı yoxlanır. Həqiqi yolda marşrut, səsli təlimat və arxa planda konum ötürülməsi real telefonda ayrıca yoxlanmalıdır. Yığımın keçməsi bu cihaz sınaqlarını əvəz etmir.

## Yerli yoxlama əmrləri

Backend: ./mvnw test
Ələhbər və Zakaz: flutter test; flutter analyze
Admin: npm run test:push
Ələhbər: flutter build apk --debug; flutter build ios --simulator --debug

Təhlükəsizlik sınaqları: yad istifadəçi/sürücü dəyişməsi/bitmiş sifariş, eyni mesajın təkrarı, paralel sequence, şəxsi socket destination, istifadəçi dəyişəndən sonra gec cavab, bildiriş auditoriyası və oxunmuş mesajın push-unun ləğvi.

## Yekun baxışın qərarları

Müstəqil kod baxışı dörd mühüm məsələ tapdı: canlı detail/send cavabının REST tarixçə kursorunu qabaqlaması, köhnə API ilə blokun açılması, profilin icazəsiz ad/şəkil dəyişməsi və groupId=1 sifariş bildirişinin qlobal çatı açması. Hər biri üçün əvvəl uğursuz olan regression sınağı yazıldı və düzəliş tətbiq olundu. Xırda təxirə salınmış tapıntı yoxdur.

Qərarlar:

1. İstifadəçinin bütün işi başlamaq tapşırığı əsasında inline implementasiya, sonda ayrıca kod baxışı seçildi; əlavə mərhələ təsdiqləri ilə iş dayandırılmadı. Daha az ara baxışın riski yekun müstəqil yoxlama ilə azaldıldı.
2. Şəxsi çatın təhlükəsizliyi üçün köhnə JSON şifrə sızması və hesabın ələ keçirilməsi yolları bağlandı. Bu dəyişiklik köhnə mobil girişlə uyğunluğu dəyişir; birlikdə buraxılış tələb edir.
3. Ələhbərdə qlobal push istifadəçi seçimi ilə açılır; Zakaz həmişə səssizdir. Əks halda sosial fan-out sifariş bildirişlərini ləngidə bilər; seçim açılmasa qlobal push gəlməyəcək.
4. Qlobal söhbət boş, ayrıca tarixçə ilə başlayır. Köhnə sifariş tarixçəsi saxlanır, sosial çata daşınmır; istifadəçi köhnə sifarişi sifariş lentindən tapacaq.
5. Daha geniş köhnə profil/sənəd oxuma və əlaqəsiz iş API-lərinin tam giriş nəzarəti bu dəyişiklikdə yenidən qurulmadı. Şifrələr, identity dəyişiklikləri və yeni sosial giriş nöqtələri qorundu; köhnə API-lərdə ayrıca texniki borc qalır.
6. Google Cloud və real cihaz davranışı yığımla təsdiqlənə bilməz. Cloud aktivlik/billing yoxlaması və həqiqi yol/arxa plan/səs sınağı buraxılışdan qabaq edilməlidir.
7. Backendin sınaqdan keçmiş dəyişiklikləri istifadəçinin göstərdiyi yerli checkout-a inteqrasiya edilir. İstehsal deploy-u və server dəyişiklikləri bu işdə edilmir.

## Təsdiqlənmiş yekun nəticələr

12 dekabr 2026:

- Backend worktree və əsas yerli checkout: 220 test, 0 uğursuz / 0 xəta.
- Ələhbər: 166 test keçdi (tədbirə qoşul/ayrıl və əlaqə icazəsi widget sınağı daxil).
- Zakaz Qrupu: 146 test keçdi.
- Admin: 104 Node testi və 78 native sorğu yolu yoxlaması keçdi; yeni JS ekranları Babel ilə parse edildi.
- Flutter analizində error yoxdur; mövcud xəbərdarlıq/info-lar qalır. Yeni xəritə uyğunlaşdırıcısında deprecated bitmap/zIndex uyğunluq istifadələri də info verir.
- Ələhbər iOS simulator yığımı keçdi. Əvvəlki Android debug yığımı keçmişdi; son Ələhbər/Zakaz Android yığımları istifadəçinin göstərişi ilə dayandırıldı. Yeni release yığımı hazırlanmadı.
- Müstəqil kod baxışının dörd mühüm tapıntısı uğursuz→uğurlu regression sınaqları ilə düzəldildi; təxirə salınmış xırda tapıntı yoxdur.
- Canlı server deploy-u, Google Cloud aktivliyi, real cihaz naviqasiya/səs/arxa plan sınağı yerinə yetirilməyib.

Əl ilə yoxlama addımları: [2026-12-12-social-manual-tests.md](2026-12-12-social-manual-tests.md).
