# Admin çatlarının yüklənməsi

Admin tətbiqini və backend-i birlikdə yeniləyin. Flutter tətbiqləri üçün bu dəyişiklikdə yeni build lazım deyil.

- `GET /api/v5/push/admin/chat-feed?group=orders|moto` mövcud admin autentifikasiyasından istifadə edir.
- İlk açılışda son 52 mesaj seçilir. `beforeId` əvvəlki mesajları, `afterId` isə bağlantı kəsiləndə buraxılmış yeni mesajları gətirir. Kursorlar istisna olmaqla müqayisə edilir. `limit` standart 52, maksimum 100-dür. Cavabda `pagination`, `hasMore`, `nextBeforeId` və `nextAfterId` qaytarılır. Əlavə bir mesaj oxunaraq növbəti səhifənin mövcudluğu müəyyən edilir, ümumi say sorğusu işləmir.
- Hər qrup üçün ayrıca indeksli seçmə aparılır və kiçik nəticələr birləşdirilir. Mesajların böyük `thumbnail` sahəsi və tam istifadəçi obyektləri yüklənmir. Mesajları görən şəxslərin adı və `identifyPhoto[0]` profil şəkli toplu sorğu ilə qaytarılır.
- `chat(group_id,id)` indeksi Hibernate-in mövcud schema update axını ilə əlavə edilir.
- Admin ekranları ilk sorğu bitənədək yüklənmə göstərir; sorğu alınmasa boş çat yazmaq yerinə yenidən yoxlama imkanı göstərilir. Geri qayıdarkən sessiyanın yaddaşındakı mesajlar dərhal görünür, arxa planda yenilənir.
- Admin yuxarı scroll etdikcə əvvəlki səhifələr yüklənir və Bakı tarixi üzrə başlıqlar göstərilir. Açıq ekranda oxunmuş tarixçə saxlanılır, ekranlar arasındakı yaddaş keşində son 52 mesaj qalır. Yeni mesajlar, göndərmə, redaktə, tamamlama və klaviatura avtomatik aşağı scroll etmir. Yeni mesaj göstəricisi ilə admin özü son mesaja keçə bilər.
- WebSocket HTTP sorğusunu gözləmir, fokus dəyişdikdə köhnə dinləyicilər təmizlənir. Hər canlı mesaj üçün əlavə HTTP sorğusu göndərilmir. Sorğu zamanı gələn dəyişikliklər saxlanılır və silinmiş mesaj gecikmiş səhifədən geri qayıtmır. Bağlantı bərpa ediləndə `afterId` səhifələri ardıcıl oxunur.
- Köhnə backend/native build zamanı uyğunluq yolu da `groupIds` və `limit=52` göndərir. Yeni server/build toplu profil sorğusundan istifadə edir.

Yoxlama zamanı JPA/H2 ilə qrupların ayrılması, səhifə sərhədləri, silinmə və yeni mesajlarla paralel tarixçə oxunuşu, ilk profil şəkli, autentifikasiya və ağır entity-lərin yüklənməməsi sınanır. React testləri tarixçə, bağlantının bərpası, tarix başlıqları və avtomatik scroll çağırışlarının olmamasını yoxlayır. Real cihazda scroll davranışı və istehsal serverində vaxt ölçümü ayrıca yoxlanmalıdır.
