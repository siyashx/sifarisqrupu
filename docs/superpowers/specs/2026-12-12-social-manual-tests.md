# Ələhbər / Zakaz Qrupu — əl ilə yoxlama

## Başlamazdan əvvəl

Yeni backend kodu yerli sifarisqrupu proyektinə birləşdirilib. İstehsal serverinə deploy edilməyib. Mobil tətbiqlər hazırda production ünvanına sorğu göndərir; yeni social API-lər serverə çıxmadan yeni bölmələrin canlı testi tam işləməyəcək. Backend və yeni mobil/admin buraxılışları birlikdə planlanmalıdır: köhnə şifrə endirmə üsulu bağlandığı üçün köhnə mobil girişə təsir var.

Google Cloud-da həmin Android/iOS açarları üçün Navigation SDK, uyğun Maps xidmətləri və billing aktiv olmalıdır. iOS 17+ və Android 24+ istifadə edin. Bu işdə Cloud/billing dəyişdirilməyib.

İki ayrı Ələhbər hesabı, bir Zakaz Qrupu və admin panel ilə yoxlamaq rahatdır. Sifariş sınağında bir hesab müştəri, digəri kuryer olsun. Sürücü dəyişmə sınağı üçün üçüncü kuryer hesabı faydalıdır.

İstifadəçinin son göstərişi ilə davam edən Android APK yığımları dayandırılıb. Əvvəl tamamlanmış yığımlar və avtomatik test nəticələri buraxılış qeydində göstərilir; yeni release APK yaradılmayıb.

## 1. Qlobal söhbət və köhnə sifarişlər

- Ələhbərdə Moto Taksi Çat açın. Yeni söhbət köhnə qarışıq sifariş tarixçəsindən ayrıdır.
- Birinci hesabdan mətn, ikincidən cavab göndərin. Hər ikisində ad və solda profil şəkli görünməlidir.
- Mesaja cavab verin, öz mətninizi düzəldin və silin. Digər cihazda dəyişiklik görünməli, özgəsinin mesajını dəyişmək/silmək mümkün olmamalıdır.
- Şəkil göndərin, önizləməni və toxunanda böyütmə/yaxınlaşdırmanı yoxlayın.
- Əvvəlki mesajlara qalxın: tarixçə hissə-hissə gəlsin; yeni mesaj gələndə oxuduğunuz yer dəyişməsin; aşağı düyməsi son mesaja qaytarsın.
- İnterneti qısa müddət söndürüb açın, digər hesabdan bir neçə mesaj göndərin. Heç bir aralıq mesaj itməməli və təkrar yaranmamalıdır.
- Aktiv reklam varsa, qlobal mesaj sequence-i üzrə hər beş mesajda yerini yoxlayın. Tarixçə yüklənəndə/reopen zamanı yer sürüşməməlidir.
- Köhnə sifariş lentində həqiqi sifarişlər qalsın; yeni qlobal mətn/şəkil oraya düşməsin. Köhnə group1 sifariş bildirişi sifariş lentini açsın.

## 2. Zakaz Qrupunda yalnız baxış

- Moto Taksi girişindən eyni qlobal söhbəti görün. Mətn/şəkil göndərən composer, şəxsi söhbət və tədbir yaratmaq girişi olmamalıdır.
- “Yazmaq üçün Ələhbəri aç” düyməsi quraşdırılmış Ələhbərdə həmin söhbəti açmalıdır. Ələhbər yoxdursa mağazaya keçidi yoxlayın.
- Ələhbərdən qlobal mesaj yazın: Zakazda tarixçə yenilənsin, lakin sosial sistem bildirişi/səs gəlməsin.

## 3. Profil şəkli

- Şəkli olmayan müştəridə ilk qlobal mesajda şəkil təklifi bir dəfə görünsün.
- “Başqa vaxt yükləyərəm” seçəndə Hesabdan dəyişmək barədə məlumat çıxsın. Tətbiqi bağlayıb açanda təkrar təklif çıxmasın.
- Başqa şəkilsiz hesabla təklifdən birbaşa upload-u yoxlayın.
- Həm müştəri, həm kuryer Hesab bölməsindən şəklini dəyişə bilsin. Söhbətdə yeni şəkil görünsün.
- Kuryerin sənəd şəkilləri varsa, profil dəyişəndə identifyPhoto-nun 1-ci və sonrakı indeksləri itməsin.

## 4. Tədbirlər

- Hazır başlıqla və sərbəst başlıqla tarix/saat/yer seçib tədbir yaradın.
- İkinci hesab qoşulsun: say artsın, təkrar qoşulma əlavə sıra yaratmasın.
- Qoşulmamış hesab iştirakçıların telefonunu görməsin. Qoşulduqdan sonra Əlaqə → Zəng et / Mesaj yaz işləsin.
- Təşkilatçı “Qlobal çata göndər” seçsin: səliqəli tədbir kartı və qoşul düyməsi görünsün. Təkrar paylaşım eyni kartı təkrarlamasın.
- İştirakçı ayrılsın, say azalsın. Təşkilatçı və ya admin bitirsin; bitmiş tədbirə yeni qoşulma olmasın.
- Admindən hazır başlıq əlavə edin/aktivliyini dəyişin və yeni tədbir formasında nəticəni yoxlayın.

## 5. Şəxsi mesajlar və bildirişlər

- Qlobal çatda başqa şəxsin avatarına/adına toxunub “Mesaj yaz” seçin. Cavab iki tərəfdə eyni söhbətdə görünsün.
- Mesajlar siyahısında son mesaj/oxunmamış say yenilənsin; internet qayıdanda oxunma qeydi işləsin.
- İstifadəçini şəxsi çatda bloklayın: yazmaq dayansın; blok açıldıqda davam etsin.
- Ekran bağlı/arxa planda şəxsi bildiriş yalnız uyğun hesaba və Ələhbərə getsin. Toxunanda həmin söhbət açılsın.
- Qlobal bildiriş əvvəlcə bağlıdır. Menyudan açın və sonra yeni qlobal mesaj bildirişini yoxlayın. Zakaz hər halda səssiz qalmalıdır.

## 6. Sifariş üzrə şəxsi çat

- Müştəri sifariş yaratsın, kuryer qəbul etsin. Əlaqə → Mesaj yaz hər iki tərəfi eyni sifariş söhbətinə aparsın.
- Hazır mesajları və sərbəst yazını yoxlayın. Sifarişi qəbul etməyən kuryer bu söhbəti oxuya/yaza bilməsin.
- Sürücünü dəyişin: əvvəlki sürücü dərhal girişini itirsin; yeni sürücüyə əvvəlki yazışma açılmasın. Müştəri əvvəlki hissəni yalnız oxuya bilsin.
- Sifarişi tamamlayın/ləğv edin: söhbət qalsın, yazı və hazır mesaj düymələri bağlı olsun.
- Şəxsi blok aktiv sifariş əlaqəsini bağlamamalıdır.

## 7. Tətbiqdaxili naviqasiya

- Cloud aktivliyindən sonra real telefonda məkan icazəsi və SDK istifadə şərtlərini qəbul edin.
- Kuryer götürülmə ünvanına gedəndə pickup, sifariş yola çıxanda təyinat marşrutu göstərilsin. Xarici xəritə tətbiqi açılmasın.
- Döngə təlimatı, ETA/məsafə, səsi aç/bağla və mərkəzlə düymələrini yoxlayın.
- Hərəkət zamanı serverdə kuryerin konumu yenilənsin. Naviqasiya bağlananda adi məkan izləməsi davam etsin.
- Sifariş bitsin/ləğv olunsun: köhnə marşrut yenidən başlamasın.
- Məkan bağlı/icazə rədd/marşrut tapılmayan hallarda izahlı mesaj və yenidən yoxlama olsun.
- Ekranı yana çevirin, iOS-da xəritənin üstündəki düymələrə toxunun: daşma və xəritəyə keçən yanlış toxunuş olmasın.

## 8. Admin və əsas geriyə uyğunluq

- Admin Moto Taksi Çat: tarixçə, yuxarı scroll, sticky tarix/aşağı düyməsi, mesaj və şəkil göndərmək, düzəltmək/silmək.
- İstifadəçi adı/avatarı uyğun UserDetails açsın; şəkil böyük açılsın.
- Admin tədbir yaratsın, paylaşsın, bitirsin; hazır başlıqları idarə etsin.
- Şəxsi yazışma məzmunu adminin qlobal lentinə düşməsin.
- İstifadəçi/admin girişi, hesab redaktəsi/bağlanması, sifariş qəbul/statusu və əvvəlki reklam axınlarını qısa yoxlayın.
