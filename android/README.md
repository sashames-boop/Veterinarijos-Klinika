# Android programėlė – Gyvūnų priežiūra

Šis atskiras Java + XML Android projektas yra desktop / Spring sistemos klientas.
Jis bendrauja su REST API ir nesijungia tiesiogiai prie MySQL.

Struktūra parinkta pagal dėstytojos gidą: Activity ekranai, SessionManager,
SharedPreferences, ArrayAdapter, HTTP užklausos fone ir pranešimai naudotojui.
Iš pateikto pavyzdinio Android projekto pasinaudota ekranų paskirstymo idėjomis.
Duomenų modeliai, keliai, sesija ir taisyklės pritaikyti mūsų sistemai:
CLIENT / VET / GROOMER, /api/registrations ir JSESSIONID slapukas.

## Paleidimas

1. Jei dar neatnaujinai DB po API papildymų, vieną kartą paleisk desktop main.Launcher.
   Jis naudoja Hibernate update ir papildo schemą.
2. Paleisk atnaujintą web.VetWebApp su DB_USERNAME ir DB_PASSWORD.
   Android kūrimo etape registracijos atsakymas papildytas serviceType lauku,
   todėl seną API procesą reikia paleisti iš naujo.
3. Android Studio atidaryk šį android aplanką, ne visą Maven projekto šaknį.
4. Naudok JDK 17 arba suderinamą Android Studio Gradle JDK.
   Projektas naudoja Gradle 8.13, AGP 8.13.2, compile/target SDK 36, min SDK 26.
   Jei Android Studio paprašo SDK, įdiek Android 36 platformą ir Build Tools 35.0.0.
   Šios versijos suderintos pagal [oficialią AGP lentelę](https://developer.android.com/build/releases/agp-8-13-0-release-notes).
5. Pasirink emuliatorių arba savo prijungtą telefoną ir paleisk app.

Komandinė eilutė iš android aplanko:

    .\gradlew.bat assembleDebug
    .\gradlew.bat testDebugUnitTest lintDebug

Surinktas diegiamas failas:

    app/build/outputs/apk/debug/app-debug.apk

Tai debug APK vietiniam kursinio demonstravimui. HTTP leidžiamas debug variante;
release variante naudojamas HTTPS. Programėlė nepaskelbta Google Play.

SDK kelias rašomas į vietinį, Git ignoruojamą local.properties.
Kopijuojant projektą į kitą kompiuterį, jį turi priderinti Android Studio.
Gradle, SDK ir AVD aplankų į repozitoriją kopijuoti nereikia.

## Serverio adresas

Naudotojų ekranuose serverio adreso keitimo nėra. Adresą kūrėjas nustato
vienoje vietoje: network/ApiClient.java konstantoje BASE_URL.

- Android emuliatoriui palik http://10.0.2.2:8080/api.
- Tikram telefonui įrašyk http://KOMPIUTERIO_VIETINIS_IP:8080/api ir iš naujo
  surink bei paleisk programėlę.
- SessionManager.getBaseUrl grąžina kode nustatytą adresą; senas base_url
  naudotojo nustatymas pašalinamas automatiškai atidarius atnaujintą programėlę.
- api_url nustatymuose tik pažymi, kuriam serveriui priklauso sesija. Pasikeitus
  kūrėjo nustatytam adresui ankstesnis naudotojas ir slapukas išvalomi.
- Neteisingą adresą įrašiusiems naudotojams programėlės duomenų rankiniu būdu
  valyti nereikia; pakanka paleisti atnaujintą versiją ir prisijungti iš naujo.

Tikram telefonui backend paleidimo konfigūracijoje nustatyk SERVER_ADDRESS=0.0.0.0,
nes dabar jis pagal nutylėjimą klausosi 127.0.0.1. Telefonas ir kompiuteris turi
būti tame pačiame tinkle, tinklas / Windows ugniasienė turi leisti pasiekti pasirinktą
API prievadą. Programėlė pati serverio nepaleidžia.
Emuliatoriaus adresas aprašytas [Android tinklo dokumentacijoje](https://developer.android.com/studio/run/emulator-networking).

## Kas ką gali daryti

| Klientas | Darbuotojas – Vet / Groomer |
| --- | --- |
| Sukurti kliento paskyrą ir prisijungti | Prisijungti su desktop sukurta darbuotojo paskyra |
| Pridėti, keisti ir šalinti savo augintinius | Valdyti savo savaitės darbo grafiką ir talpą |
| Ieškoti paslaugų ir rezervuoti | Matyti jam priskirtas paslaugas ir registracijas |
| Atšaukti nepradėtą savo registraciją | Patvirtinti / atšaukti nepradėtą savo registraciją |
| Matyti vykdymo informaciją ir nuotraukas | Pradėti, aprašyti ir užbaigti vykdymą, kelti nuotraukas, registruoti incidentą |
| Susirašinėti prie savo registracijos | Susirašinėti prie jam priskirtos registracijos |
| Po užbaigimo įvertinti darbuotoją ARBA įmonę | Po užbaigimo įvertinti klientą IR gyvūno elgesį |
| Skaityti profilius, komentuoti ir atsakyti | Skaityti profilius, komentuoti ir atsakyti |

Admin ir Manager prisijungimai Android meniu nesukuria – šioms rolėms skirta desktop.
Mygtukų matomumas padeda naudotojui, o tikrąsias teises kiekvienai operacijai tikrina API.

## Ekranai

- LoginActivity / RegisterActivity – prisijungimas ir kliento paskyros sukūrimas.
- MainActivity – meniu pagal rolę, šviežia paskyros patikra per /me.
  Atsijungimas veikia ir kai serveris nepasiekiamas.
- PetsActivity / PetFormActivity – savo augintinių CRUD.
- ServicesActivity – paieška su visais reikalavimuose išvardytais kriterijais ir rikiavimu.
- ServiceDetailsActivity – paslauga, gyvūnų rūšys / dydžiai, darbuotojai ir profiliai.
- BookingActivity – augintinis, dydis, darbuotojas, datos kalendorius ir laisvi laikai.
- RegistrationsActivity / RegistrationDetailsActivity – savos registracijos, būsenos, veiksmai.
- ChatActivity – žinutės, neperskaitytų žymėjimas, perskaitymo būsena, savo teksto keitimas / šalinimas.
- ExecutionActivity / PhotoActivity – vykdymas, incidentai ir privačios nuotraukos.
- ReviewsActivity – registracijos atsiliepimai, savo vertinimo keitimas / šalinimas ir vieši teikėjo įvertinimai.
- CompaniesActivity / ProfileActivity – vieši įmonių ir darbuotojų profiliai.
- CommentsActivity – klausimai, atsakymai, savo teksto redagavimas / šalinimas.
- WorkScheduleActivity – darbuotojo savaitės dienų CRUD.

Nuotrauka parenkama per sistemos paveikslų pasirinkimo langą.
Plačios prieigos prie galerijos ar kameros leidimų programėlei nereikia.

## Kaip bendrauja klasės

    Activity → ApiClient → Spring Controller → Service → Hibernate/JPA → MySQL
                  ↕
            SessionManager

Activity surenka formos duomenis ir parodo atsakymą.
BaseActivity vykdo tinklo užduotį atskirame ExecutorService, o rezultatą grąžina į
pagrindinę Android giją. Kol operacija vyksta, formos valdikliai laikinai išjungiami.
Uždaryto Activity atsakymai nebepritaikomi.

ApiClient:
- formuoja JSON, GET parametrus, multipart nuotraukos įkėlimą;
- siunčia JSESSIONID slapuką ir išsaugo serverio atnaujintą sesijos ID;
- apdoroja 204 be JSON, API klaidos error lauką ir HTTP būseną;
- privatiems paveikslams taip pat naudoja sesiją;
- tinklo užklausų nesiunčia per pagrindinę UI giją.

SessionManager saugo paskyros DTO, serverio adresą ir sesijos slapuką per
SharedPreferences. User DTO neturi slaptažodžio lauko.
Vietinė sesija nėra leidimas veikti neribotai: /me bei kiekviena API užklausa
gali grąžinti 401 arba užblokuotos paskyros klaidą. Tada atidaromas prisijungimas.
Programėlės atsarginė kopija išjungta, kad sesija nebūtų perkeliama su backup.

ApiModels yra lengvos Android atsakymų klasės, atitinkančios web/dto.
Jos nėra Hibernate modeliai. Datos saugomos kaip API grąžintas ISO tekstas,
todėl nereikia LocalDateTime Gson adapterio. Skaitinės datos naudojamos tik
kalendoriui ir laukų patikrai.

Ui apjungia pasikartojančias formos detales ir dialogus.
InfoAdapter iš XML item_info sukuria vieną sąrašo kortelę ir pernaudoja ją slenkant.
Kaskart atnaujina tekstą, matomumą ir foną, kad senos eilutės būsena nepersikeltų
kitam įrašui. Labels atskiria API enum reikšmes nuo angliškų pavadinimų.

## Sąsajos tekstai

Android sąsajos tekstai yra anglų kalba. Mygtukų, formų, pasirinkimų ir dialogų
tekstus keisk app/src/main/res/values/strings.xml. Activity klasės juos gauna per
getString(R.string.pavadinimas); pranešimuose su vardais ar skaičiais naudojami
resursų šablonai, pavyzdžiui %1$s ir %1$d.

Labels.name(context, code) API reikšmę, pavyzdžiui DOG, paverčia rodomu tekstu Dog.
Į API vis tiek siunčiamas originalus kodas. Nuo Android nepriklausomose tinklo ir
pagalbinėse klasėse klaidų tekstai liko Java eilutėmis, išverstomis į anglų kalbą.

BaseActivity sukuria anglišką ekrano kontekstą, todėl programėlės datos ir laiko
dialogai taip pat rodomi angliškai. Telefono kalba nekeičiama. ApiClient siunčia
Accept-Language: en, prašydamas angliškų serverio pranešimų. Įvesti duomenys
(vardai, aprašymai, komentarai) automatiškai neverčiami.

## Svarbesnės taisyklės

Paieška: tipas, kaina, miestas / atstumas, data ir laikas, rūšis, dydis, trukmė,
įvertinimas, vieta, prieinamumas. Rikiavimas: kaina, atstumas, įvertinimas, populiarumas.
Atstumui įvedamos koordinatės ir spindulys; automatinio GPS čia nėra.
API skaičiuoja tiesų atstumą iki įmonės, ne kelionės maršrutą.

Rezervavimas:
1. Užkraunama paslauga ir savo tinkamos rūšies augintiniai.
2. Pasirenkamas dydis, darbuotojas ir diena.
3. /services/{id}/availability grąžina laisvus pradžios laikus.
4. Pakeitus datą ar darbuotoją ankstesni laikai išvalomi.
5. POST /registrations siunčia petId, specialistId, serviceId, petSize, date, time.
   API galutinai patikrina užimtumą – kitas klientas laiką galėjo paimti po peržiūros.

Vykdymas: CONFIRMED → IN_PROGRESS → COMPLETED. Pradžią ir pabaigą fiksuoja serveris.
„Išsaugoti ir užbaigti“ pirmiausia išsaugo actions / distanceKm / fed, tada užbaigia.
Atstumą galima pildyti tik WALKING. Klientui rodoma peržiūra.

PhotoPreparation sumažina pasirinktą paveikslą, ištaiso EXIF pasukimą ir perrašo JPEG.
Į API siunčiamas multipart file laukas. Nuotraukos peržiūrimos per /photos/{id} su
sesija, o ne per viešą URL. Android telefono uploads aplanko kurti nereikia.

Atsiliepimo target išsaugant keisti negalima. Paslėptas / ištrintas atsiliepimas
nesuteikia teisės kurti antro tai pačiai registracijai. Vidurkius grąžina API iš
aktyvių atsiliepimų.

CommentThreads sudaro medį iš parentId ir išdėsto jį sąraše naudodamas aiškų steką,
be rekursinių Java kvietimų. Ryšio gylis neribojamas; vizualus įtraukimas ribojamas,
kad labai gilūs atsakymai liktų įskaitomi. Tėvinio komentaro šalinimas atsakymų neištrina.

Grafiko supaprastinimai išliko sutarti: darbo pradžios / pabaigos ir talpos tikrinimas,
pertraukų saugojimas, bet jos rezervavimo neblokuoja; nėra atostogų ir kitų
nedarbo intervalų. Visa paslauga neprivalo baigtis iki darbuotojo darbo pabaigos.

## Patikrinimas ir demonstravimas

Patikrintas rezultatas: assembleDebug, testDebugUnitTest ir lintDebug praėjo.
39 testai sėkmingi; ekranų bandymai vykdyti SDK 26 (Android 8.0) ir SDK 34
(Android 14) aplinkose. Lint: 0 klaidų; lieka rekomendaciniai įspėjimai apie
naujesnes bibliotekas, teksto formatavimą ir maketus. APK parašas patikrintas.

Automatiniai testai:
- ApiClientTest – tikros HTTP užklausos vietiniam MockWebServer: slapukai,
  pasibaigusi sesija, klaidos, 204, multipart, senos užklausos po atsijungimo.
- RulesTest – filtrai, teisės ir 10 000 komentarų gylio grandinė.
- ScreenTest – Robolectric Android aplinkoje tikri ekranai, sesijos išsaugojimas,
  prisijungimas po seno blogo serverio nustatymo, adreso keitimo nebuvimas
  klientų / darbuotojų ekranuose, rezervavimo duomenys ir vykdymo išsaugojimas
  prieš užbaigimą.
- EnglishUiTest – angliški tekstai ir dialogų kontekstas, kai įrenginio kalba
  lietuviška; nepakitusi telefono kalba ir API enum kodai.
- Android Lint – SDK suderinamumas, XML ir Android API naudojimas.

Testai naudoja bandomus duomenis ir nesijungia prie tavo MySQL.
Robolectric ekranų testai nepakeičia demonstravimo emuliatoriuje ar telefone
su tavo paleistu backend ir tikrais duomenimis.

Trumpa demonstravimo eiga:
1. Desktop sukurk įmonę, darbuotoją ir aktyvią paslaugą; priskirk darbuotoją,
   gyvūnų rūšį / dydį ir pasirinktos savaitės dienos darbo grafiką.
2. Android prisijunk klientu, pridėk augintinį, rask paslaugą, pasirink laiką ir rezervuok.
3. Parašyk žinutę; atsijunk ir prisijunk priskirtu darbuotoju.
4. Perskaityk žinutę, atsakyk, patvirtink registraciją ir pradėk paslaugą.
5. Išsaugok veiksmus, įkelk nuotrauką, prireikus incidentą, užbaik paslaugą.
6. Įvertink klientą ir gyvūno elgesį. Grįžk klientu ir įvertink darbuotoją arba įmonę.
7. Profilio komentaruose sukurk klausimą, atsakymą ir atsakymą į atsakymą.

Desktop pridėti vadovo žinučių, administratoriaus komentarų ir atsiliepimų
dialogai bei paslaugos vietos / įmonės koordinačių laukai. Naudojimą aprašo
[API dokumentacijos desktop skyrius](../docs/API.md#desktop-papildymai).
Bendrą Android ir desktop scenarijų dar reikia patikrinti su tavo MySQL.
