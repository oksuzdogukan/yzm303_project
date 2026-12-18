# Desk research: checking the rule engine assumptions

We could not do the site visit (guide §15, a +5 bonus), and we do not claim that bonus. To avoid building on untested guesses, we checked the rule engine assumptions in [`assumptions.md`](assumptions.md) against published rules on how buyers judge supplier documents. This file lists what we found. No finding comes from an interview, and none is invented.

## Method

- **Sources:** published regulations and the documents of standards and accreditation bodies. Blog posts and consultancy pages were used only to find these primary sources and are not cited as evidence.
- **Context:** Turkish public procurement (EKAP tenders) is the best-documented example of a buyer qualifying local suppliers by documents. A private buyer, as in the guide, is free to set stricter rules; where that matters, the finding says so.
- **Each finding** (`D-x`, desk finding) gives the source, the passage in its original language, what it means for us, and the assumptions it affects.
- **Statuses** in `assumptions.md` are updated from these findings. An assumption that no source checks stays **Open**.
- Accessed on 18/12/2026.

## Sources

| ID | Source | Copy we read |
|---|---|---|
| S-1 | Mal Alımı İhaleleri Uygulama Yönetmeliği (Resmî Gazete 04/03/2009, No. 27159), consolidated text with amendments up to 18/05/2024 | [hakedis.org copy (PDF)](https://hakedis.org/wp-content/uploads/2017/07/Mal_alim_ihaleleri_uygulama_yonetmeligi_20240518.pdf). Amendments after 18/05/2024 were not checked. |
| S-2 | Kamu İhale Genel Tebliği, article 56 | [herpoz.com copy (PDF)](https://herpoz.com/mevzuat/kamu-ihale-genel-tebligi/madde-56/pdf) |
| S-3 | IAF MD 21:2018, *Requirements for the Migration to ISO 45001:2018 from OHSAS 18001:2007* | [IAS copy (PDF)](https://cdn-v2.iasonline.org/wp-content/uploads/2021/02/20.-IAF-MD21.pdf) |
| S-4 | ISO/TC 283 news, *Migration period extended for ISO 45001:2018* (30/03/2020) | [committee.iso.org](https://committee.iso.org/sites/tc283/home/news/content-left-area/news-and-updates/migration-period-extended-for-is.html) |

S-1 and S-2 are copies hosted by third parties; the official texts are on mevzuat.gov.tr and ekap.kik.gov.tr. Before the presentation, compare the quoted passages with the official text.

## Findings

### D-1: A certificate only has to be valid on the deadline day

**Source:** S-1, article 42(1)(b).

> "Kalite yönetim sistem belgesi ve çevre yönetim sistem belgesinin, ihale veya son başvuru tarihinde geçerli olması yeterlidir."

*(A quality or environmental management certificate only needs to be valid on the tender or application deadline.)*

**Meaning for us:** a public buyer asks for no safety margin: the certificate only has to be valid on the deadline day. A margin such as the guide's 30 days is the buyer's own choice. Our `minRemainingDays` parameter covers both: 0 for the public rule, 30 for the guide's buyer. The regulation does not say whether a certificate is still valid on its own expiry date, so A-2 stays open.

**Affects:** A-1 (the buyer sets the margin on each criterion), A-2 (valid on its expiry date).

### D-2: Validity also depends on who issued the certificate

**Source:** S-1, article 42(1)(a) and (b); S-2, paragraph 56.8.

> "Kalite yönetim sistem belgesinin ve çevre yönetim sistem belgesinin Türk Akreditasyon Kurumu tarafından akredite edilen belgelendirme kuruluşları veya Uluslararası Akreditasyon Forumu Karşılıklı Tanınma Antlaşmasında yer alan ulusal akreditasyon kurumlarınca akredite edilmiş belgelendirme kuruluşları tarafından düzenlenmesi zorunludur." (42(1)(a))

> "Ancak ihale ilk ilan veya davet tarihinden önce akreditasyonu geri çekilen belgelendirme kuruluşunun düzenlediği kalite yönetim sistem belgesi ve/veya çevre yönetim sistem belgesinin sunulması durumunda bu belgeler geçerli kabul edilmez." (42(1)(b))

*(The certificate must be issued by a body accredited by TÜRKAK or by an IAF MLA member. A certificate from a body whose accreditation was withdrawn before the tender was announced is not valid.)*

**Meaning for us:** our engine judges a document by its dates only. `DocumentFact` has no issuer, so the engine cannot check accreditation. This is a real gap. For this term the reviewer checks the issuer when looking at the uploaded file; the engine does not. This is recorded as the new assumption A-15.

**Affects:** A-15 (new).

### D-3: A certificate can stop being valid before its printed expiry date

**Source:** S-2, paragraph 56.9.

> "Kalite yönetim sistem belgelendirilmesine ilişkin olarak ISO 9001:2008 standardı 13/11/2008 tarihinde yayımlanmış olup, 13/11/2010 tarihinden itibaren ISO 9001:2000 standardına göre verilen kalite yönetim sistem belgeleri geçersiz hale gelmiştir."

*(ISO 9001:2008 was published on 13/11/2008; from 13/11/2010, certificates issued against ISO 9001:2000 became invalid.)*

**Meaning for us:** when a standard is revised, certificates against the old version lose their validity at the end of the transition period, whatever date is printed on them. Our engine does not know standard versions; the document type (`ISO_9001`) stands for the current version. In practice the certification body reissues the certificate with a new expiry date, so the stored date stays correct. D-4 shows the same rule for a standard that was replaced entirely.

**Affects:** A-4 (only as context: the dates on a certificate are not the whole story).

### D-4: OHSAS 18001 certificates are no longer valid

**Sources:** S-3, "Requirements for the Migration"; S-4.

> "The IAF will only promote the acceptance of ISO 45001:2018 accredited certificates after the end of the ISO 45001:2018 migration period."
>
> "The expiry date of accredited certifications to OHSAS 18001:2007 issued during the migration period shall correspond to the end of the three-year migration period." (S-3)

> "Due to the COVID19 outbreak globally, the transition period for migrating accredited certification from OHSAS 18001:2007 to ISO 45001:2018 can be extended up to six months (11 September 2021) as detailed in the International Accreditation Forum (IAF) FAQ 10." (S-4)

S-3 also allows one exception: where a national law still requires OHSAS 18001 and has not been updated, the old certificate may stay valid longer.

**Meaning for us:** after September 2021, an accredited OHSAS 18001 certificate with a 2026 expiry date cannot exist, except under that national-law exception. The guide's example (§3.2, "OHSAS 18001 expired on 01/10/2026") and our golden test use such a certificate. The engine itself needs no change: the accepted document types are a parameter of each criterion, set by the buyer. The demo data and the presentation should use ISO 45001 only, and we should mention this in the oral exam.

**Affects:** A-3 (its demo data, not its rule).

### D-5: An equivalent certificate is accepted

**Source:** S-2, paragraph 56.11.

> "Dokümanda ve ilanda aday veya isteklilerin ihale konusu işe ilişkin sadece TS EN ISO 9001:2008 kalite yönetim belgesi ya da sadece EN ISO 9001:2008 kalite yönetim sistem belgesi sunacaklarına yönelik düzenleme yapılsa dahi aday veya isteklilerce uygun belgelendirme kuruluşundan alınan ISO 9001:2008 kalite yönetim sistem belgelerinin sunulması durumunda ihale komisyonlarınca bu belgeler kabul edilecektir."

*(Even if the tender asks only for TS EN ISO 9001 or only for EN ISO 9001, an ISO 9001 certificate from a suitable body must be accepted.)*

**Meaning for us:** the regulator itself treats several documents as alternatives for one requirement. This is our rule: a criterion lists the accepted document types, and any one valid document meets it.

**Affects:** A-3.

### D-6: Public buyers measure experience by completed contracts, not by years

**Source:** S-1, article 37(1)(a).

> "İlk ilan veya davet tarihinden geriye doğru son beş yıl içinde kesin kabul işlemleri tamamlanan mal alımlarıyla ilgili iş deneyimini gösteren belgelerin [...] istenilmesi zorunludur."

*(Experience is shown by documents of supply contracts whose final acceptance was completed in the five years before the tender was announced.)*

**Meaning for us:** a public buyer does not count years in business; it counts finished contracts. Our `MIN_EXPERIENCE_YEARS` rule uses a single number of years, as the guide does (§3.2, "8 years in the profile"). We keep it because the guide asks for it. The guide's "Reference projects" criterion, checked by a reviewer (`MANUAL_CHECK`), is the closer match to this practice. A rule type that counts finished contracts would be a new Creator and Evaluator; the existing rule types would not change.

**Affects:** A-6.

### D-7: A missing document is treated differently from missing information

**Source:** S-1, article 55(4) and (5).

> "Başvuru veya teklif zarfı içinde sunulması istenilen belgeler [...] herhangi birinin, aday veya isteklilerce sunulmaması halinde, bu eksik belgeler idarelerce tamamlatılamaz." (55(4))

> "Başvuru veya teklifin esasını değiştirecek nitelikte olmaması kaydıyla, sunulan belgelerde bilgi eksikliği bulunması halinde idarece belirlenen sürede bu eksik bilgilerin tamamlanması yazılı olarak istenir. [...] Belirlenen sürede bilgileri tamamlamayanların başvuru veya teklifleri değerlendirme dışı bırakılır [...]" (55(5))

*(A required document that was not submitted cannot be added later. Missing information in a submitted document can be completed within a set time; if it is not, the bid is excluded.)*

**Meaning for us:**

- **The distinction exists in practice.** The regulation treats a document that was never given differently from one that was given but is not good enough. We make the same split: MISSING and NOT_MET.
- **The consequence is different.** In a one-off tender, a missing document cannot be added later. Our platform keeps a supplier's file open, so a supplier can upload a missing document and apply again. That is why MISSING comes with an action for the supplier.
- **There is no conditional pass.** Whatever is not fixed in time leads to exclusion.

**Affects:** A-5, A-11.

### D-8: Pass/fail conditions and comparison factors are kept apart

**Sources:** S-1, article 58/A(8); articles 59(1) and 60(3).

> "Bu değerlendirme sonucunda ihalede öngörülen şartları sağlamadığı anlaşılan teklifler değerlendirme dışı bırakılır." (58/A(8))

> "Ekonomik açıdan en avantajlı teklif, sadece fiyat esasına göre veya fiyat ile birlikte fiyat dışındaki unsurlar da dikkate alınarak belirlenir." (59(1))

> "Ekonomik ve mali yeterlik kriterleri ile iş deneyim belgesi fiyat dışı unsur olarak öngörülemez." (60(3))

*(A bid that does not meet the conditions is excluded. The best bid is chosen by price alone, or by price together with weighted non-price factors. A qualification criterion cannot also be used as a non-price factor.)*

**Meaning for us:**

- **Two separate stages.** A qualification condition is pass/fail and excludes the bid. Non-price factors are weighted and only rank the bids that passed. A criterion is one or the other, never both.
- **The same split in our model.** A mandatory criterion decides QUALIFIED or NOT QUALIFIED (A-11). An optional criterion only changes the comparison score (A-12).

**Affects:** A-11, A-12.

## What we could not check

| Topic | Why not | Assumptions left Open |
|---|---|---|
| ISO 9001:2015 clause 8.4.1 (supplier evaluation criteria) | The standard is not freely available; we found only paraphrases | A-8, A-13 |
| Whether any document type has no expiry date | No source found in the time we had | A-4 |
| A reviewer's habits (how often and why automatic results are changed) | Only an interview could answer this | A-8, A-13 |
| Reason texts, date format, a version without mandatory criteria | Our own design decisions; research cannot check them | A-9, A-10, A-14 |

The questions at the end of [`assumptions.md`](assumptions.md) stay valid for any later interview with a buyer.
