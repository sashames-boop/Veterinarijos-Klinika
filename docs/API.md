# REST API – Android dalies sutartis

## Paleidimas ir sesija

1. Nustatyk DB_USERNAME ir DB_PASSWORD (žr. [DATABASE_CONFIG.md](DATABASE_CONFIG.md)).
2. Po šių modelių pakeitimų pirmiausia paleisk desktop main.Launcher:
   jo Hibernate update sukuria naujas lenteles ir stulpelius. Tada uždaryk desktop
   arba tęsk darbą jame ir paleisk web.VetWebApp. API naudoja validate, pati schemos nekeičia.
   Esamų registracijų statusas nustatomas pagal ankstesnius confirmed/cancelled laukus;
   tuščia paslaugos vieta reiškia AT_COMPANY.
3. Bazinis adresas kompiuteryje: http://localhost:8080/api.
4. POST /login su username ir password. Toliau siųsk serverio JSESSIONID slapuką.
   Android HTTP klientui reikės išsaugoti slapukus tarp užklausų. JWT čia nenaudojamas.
5. GET /me grąžina savo paskyrą; POST /logout panaikina sesiją.
   Užblokuota paskyra nepriimama, o esama sesija panaikinama.

Serveris pagal nutylėjimą klausosi 127.0.0.1. Android emuliatoriuje kompiuterio adresas
yra 10.0.2.2:8080. Tikram telefonui tame pačiame tinkle reikės paleidimo kintamojo
SERVER_ADDRESS=0.0.0.0 ir kompiuterio vietinio IP. Android tinklo konfigūraciją
priderinsime kurdami programėlę.

Anonimiškai leidžiami health, login, logout ir klientų paskyros sukūrimas POST /clients.
Kiti žemiau pateikti keliai reikalauja sesijos. „Viešas profilis“ reiškia, kad jo
komentarus ir teikėjo įvertinimus gali skaityti visi prisijungę naudotojai.

## Kaip susijusios klasės

Controller priima HTTP užklausą ir patikrina DTO laukus. Service vykdo taisykles,
tikrina objekto priklausymą ir dirba su JPA modeliais transakcijoje. DTO atsakymai
negrąžina Hibernate objektų grafų, slaptažodžių ar kitų dalyvių telefono numerių.

SessionInterceptor kiekvienai užklausai iš naujo patikrina sesijos naudotoją.
BookingAccess bendrai tikrina prieigą prie registracijos: klientas mato savo,
darbuotojas – jam priskirtą, vadovas – savo įmonės registraciją. Administratorius
turi administravimo prieigą. Atskiros operacijos gali turėti griežtesnes taisykles,
pavyzdžiui, atsiliepimą rašo tik tikras registracijos dalyvis.

## Paslaugos ir kalendorius

GET /services ir GET /services/{id}:
- Client mato tik aktyvias paslaugas aktyviose įmonėse.
- Vet/Groomer mato tik jiems priskirtas paslaugas, įskaitant neaktyvias istorijai.
- Manager mato savo įmonių paslaugas; Admin – visas.

GET /services filtrai (visi neprivalomi, gali būti derinami):

| Parametras | Pavyzdys / prasmė |
| --- | --- |
| name | pavadinimo fragmentas, nepaisant raidžių dydžio |
| type | VETERINARY, GROOMING, WALKING, PET_SITTING, PET_HOTEL, OTHER |
| minPrice, maxPrice | kainos ribos, įskaitytinai |
| city | tikslus miestas, nepaisant raidžių dydžio |
| latitude, longitude, maxDistanceKm | paieškos taškas ir maksimalus atstumas km |
| date, time | yyyy-MM-dd ir HH:mm; turi būti pateikti kartu |
| petType | DOG, CAT, RABBIT, FISH, MOUSE, BIRD, REPTILE, HAMSTER, GUINEA, OTHER |
| petSize | SMALL, MEDIUM, LARGE |
| minDurationMinutes, maxDurationMinutes | trukmės ribos minutėmis |
| minRating | minimalus aktyvių atsiliepimų vidurkis |
| location | AT_COMPANY, AT_CLIENT, OUTDOORS |
| available | true arba false; reikia date ir time |
| sort | name (numatyta), price, priceDesc, distance, rating, popularity |

Jei date/time pateikti be available, atrenkamos prieinamos paslaugos.
Prieinamumas reiškia, kad bent vienas paslaugai priskirtas, neužblokuotas tos pačios
įmonės darbuotojas tuo metu gali priimti gyvūną. Konkretus darbuotojas pakartotinai
tikrinamas rezervuojant.

Atsakyme papildomai yra location, distanceKm, rating, reviewCount, popularity,
available. Nepateikus datos, available=null. Neturint koordinačių distanceKm=null;
tokia įmonė nepatenka į atstumo filtro rezultatus. Atstumas skaičiuojamas tiesia linija
iki įmonės, net kai paslauga vyksta pas klientą ar lauke. Tai nėra maršruto ilgis.
Rating naudojamas įmonės vidurkis; jei ji dar neįvertinta – paslaugai priskirtų
darbuotojų aktyvių atsiliepimų vidurkis. Neįvertinta paslauga turi rating=null ir
nepatenka į minRating filtrą. Popularity – neatšauktų registracijų skaičius.

GET /services/{id}/availability?date=2026-12-14&employeeId=6&stepMinutes=30
grąžina darbuotojų employeeId, employeeName, date ir laisvų pradžios laikų times sąrašus.
employeeId neprivalomas; stepMinutes numatyta 30, leidžiama 1–120.
Nerodomi kitų klientų duomenys. Tai užimtumo peržiūra, vieta iki POST negarantuojama.

Grafikas:
- GET/POST /employees/{employeeId}/schedule
- GET/PUT/DELETE /employees/{employeeId}/schedule/{id}
- Kūnas: dayOfWeek (MONDAY–SUNDAY), startTime, endTime, breakStart, breakEnd, capacity.
- Admin gali valdyti visus; Manager – savo įmonės darbuotojus; darbuotojas – savo.
  Klientui skirtas availability, o ne darbuotojo grafiko redagavimas.
- Vienas įrašas darbuotojui ir savaitės dienai; startTime < endTime, capacity >= 1.
  Pertrauka arba visa nenurodyta, arba abu laikai nurodyti ir yra darbo intervale.

Sutarti supaprastinimai: rezervavimo pradžia turi patekti į darbo dieną ir valandas,
tikrinamas vienu metu prižiūrimų gyvūnų skaičius. Visa paslaugos trukmė neprivalo
tilpti iki darbo pabaigos. Pertraukos saugomos, bet rezervavimo neblokuoja;
atostogų ir kitų nedarbo intervalų šiame etape nėra.
Senoms registracijoms be paslaugos ryšio užimtumo skaičiavimui taikoma 30 min.
Atšauktos ir užbaigtos registracijos nebeužima vietos. Intervalų galai neįskaitomi:
09:00–10:00 registracija neužkerta kelio naujai 10:00 registracijai.

GET /companies ir /companies/{id} pateikia įmonės viešus duomenis.
GET /employees/{id} pateikia teikėjo viešą profilį: vardą, rolę, specializaciją ir įmonę,
be telefono, prisijungimo vardo ar slaptažodžio.
PATCH /companies/{id}/coordinates su latitude ir longitude bei
PATCH /services/{id}/location su location leidžiami Admin arba savo įmonės Manager.
Esamos paslaugų ir įmonių kūrimo / redagavimo formos lieka desktop dalyje.

## Registracija ir vykdymas

POST /registrations:
petId, specialistId, serviceId, petSize, date, time. Laikas priimamas HH:mm arba HH:mm:ss,
todėl galima tiesiogiai panaudoti kalendoriaus grąžintą reikšmę.
Klientas gali rezervuoti tik savo gyvūnui; Admin gali rezervuoti klientui.
Gyvūno rūšis ir dydis turi tikti paslaugai, darbuotojas turi būti jai priskirtas,
įmonė ir paslauga aktyvios, dalyviai neužblokuoti. Tikrinamas grafikas ir talpa.
PUT /registrations/{id} leidžia Admin pakeisti datą/laiką iki vykdymo pradžios.

Būsenos:
PENDING → POST /registrations/{id}/confirm → CONFIRMED
→ POST /registrations/{id}/start → IN_PROGRESS
→ POST /registrations/{id}/complete → COMPLETED.

Iki vykdymo pradžios POST /registrations/{id}/cancel perkelia į CANCELLED.
Atšauktos registracijos nebeatkuriamos patvirtinimu.
Patvirtinti gali priskirtas darbuotojas, savo įmonės vadovas arba Admin;
vykdyti gali priskirtas darbuotojas arba Admin. Klientas savo registraciją gali atšaukti,
bet negali pats patvirtinti ar užbaigti. Pradėta / užbaigta nebeatšaukiama ir neperkeliama.

GET/PUT /registrations/{id}/execution:
PUT priima actions (iki 4000 simbolių), distanceKm (>=0, tik WALKING), fed.
Redagavimas tik vykdant. Pradžios ir pabaigos laiką fiksuoja serveris.
PUT pakeičia visus šiuos laukus; nepateiktas neprivalomas laukas tampa null.

GET/POST /registrations/{id}/incidents:
pridėti gali darbuotojas arba Admin vykdymo metu, kūnas comment.
Peržiūri registracijos dalyviai ir Admin.
Ankstesnis /incidents administravimo API išlieka.

GET/POST /registrations/{id}/photos:
POST multipart/form-data, dalies pavadinimas file. Tik vykdant ir tik darbuotojui/Admin.
JPEG arba PNG iki 5 MB ir 16 megapikselių. Tikrinamas tikras paveikslo formatas,
originalus failo vardas nenaudojamas. Atsakyme url – GET /photos/{id}.
Nuotrauką atsisiųsti gali tik registracijos dalyviai arba Admin.
DELETE /photos/{id} leidžiamas įkėlėjui/Admin ir paslepia nuotrauką.

Failai saugomi uploads aplanke, metaduomenys – DB; aplankas neįtraukiamas į Git.
Vietą galima keisti app.upload-dir paleidimo savybe. DB ir šį aplanką atsarginei
kopijai reikia išsaugoti kartu. DELETE paslepia metaduomenis; disko failas išlieka.

Desktop registracijos detalių langas skaito tą patį aplanką. Jei API ir desktop
paleidžiami iš skirtingų darbo aplankų, abiem paleidimams nustatyk vienodą absoliutų
APP_UPLOAD_DIR kelią (arba JVM savybę -Dapp.upload-dir=...). Spring konfigūracijoje
pasirinktas kitas app.upload-dir taip pat turi sutapti su desktop nustatymu.

## Žinutės

- GET/POST /registrations/{id}/messages; POST kūnas text (1–4000 simbolių).
- GET /registrations/{id}/messages/unread-count → count.
- POST /registrations/{id}/messages/read pažymi matytas žinutes perskaitytomis.
- GET/PUT/DELETE /messages/{id}; PUT kūnas text.

Siunčia tik klientas, priskirtas darbuotojas ir įmonės vadovas.
Admin gali skaityti ir moderuoti, bet negali rašyti apsimesdamas dalyviu.
Redaguoja tik siuntėjas. Atsakyme sentAt, editedAt, savo readAt,
readAtByUser (naudotojo ID → perskaitymo laikas) ir unread.
GET savaime neperskaito žinučių; Android po parodymo iškviečia /read.
Po redagavimo kitų dalyvių perskaitymo žymos išvalomos.
unread=true Android sąsajoje reikia išskirti vizualiai.
DELETE išlaiko žinutės vietą su deleted=true ir text=null.

## Atsiliepimai

POST /registrations/{id}/reviews tik po COMPLETED:
- Klientas: target=EMPLOYEE arba COMPANY, rating=1–5, pasirenkamas comment.
- Priskirtas darbuotojas: target=CLIENT, rating=1–5, petRating=1–5, pasirenkamas comment.
- Vienas atsiliepimas dalyviui ir registracijai; tai tikrina ir unikalus DB raktas.
  Paslėptas / ištrintas atsiliepimas nesuteikia teisės kurti antro.

GET /registrations/{id}/reviews bei /ratings leidžiami registracijos dalyviams/Admin.
GET /employees/{id}/reviews, /companies/{id}/reviews ir atitinkami /rating yra
vieši prisijungusiems naudotojams. Kliento ir gyvūno vertinimai per viešą profilio API
nepateikiami. Jie matomi su dalyviui priklausančia registracija.
GET /reviews/{id} taiko tą pačią kliento vertinimo prieigos taisyklę.

PUT /reviews/{id} leidžia autoriui keisti balus ir komentarą, bet ne target.
DELETE leidžiamas autoriui/Admin ir nustato active=false.
PATCH /reviews/{id}/active su active leidžiamas tik Admin.
Vidurkiai ir vieši sąrašai apima tik aktyvius atsiliepimus.

## Profilio komentarai

GET /comments?companyId=20 arba ?employeeId=6.
POST /comments: companyId ARBA employeeId ir text.
Atsakant pakanka parentId ir text – profilis paveldimas iš tėvinio komentaro.
Nurodžius kitą profilį, užklausa atmetama.

GET/PUT/DELETE /comments/{id}. PUT priima text, redaguoja tik autorius.
Šalina autorius arba Admin. Ištrinamas tekstas, išlieka deleted=true vieta ir atsakymai.
Tėvo redaguojant pakeisti negalima. Neriboto gylio ryšys saugomas parent_id,
o API grąžina plokščią sąrašą su parentId: Android iš jo sudės medį.
Taip išvengiama ciklinio JPA objektų serializavimo ir gylio ribos JSON atsakyme.

## Klaidos ir patikrinimas

Sėkmė: GET/PUT/PATCH bei būsenos veiksmai 200, kūrimas 201, šalinimas 204.
Klaidos: 400 netinkami duomenys, 401 nėra sesijos, 403 nėra teisės,
404 objektas nerastas / paslauga nematoma, 409 neleistina būsena ar DB ryšių konfliktas,
413 per didelė nuotrauka. API klaidų kūne pateikia error tekstą.

Pavyzdžiai [api-requests.http](api-requests.http) ir
[api-workflow.http](api-workflow.http). Vykdyk atskirai, naudok savo objektų ID ir
atitinkamų rolių sesijas; užklausos kuria tikrus DB įrašus.

Patikrinta: Java 21 kompiliacija, 341 patikrinimas (įskaitant 18 HQL užklausų),
lokalios HTTP užklausos tikriems Spring MVC
valdikliams ir sesijų interceptor’iui su atminties duomenų pakaitalais;
Hibernate modelių DDL ir HQL patikra be JDBC ryšio.
Tai nepakeičia bandymo su tavo MySQL schema ir vėliau prijungta Android programėle.


## Desktop papildymai

Desktop ir toliau jungiasi prie bendros DB per CustomHibernate, ne per HTTP.
Nauji dialogai naudoja tuos pačius RegistrationMessage, ProfileComment ir Review
modelius kaip REST API. Naujos schemos ar naujų programos priklausomybių nereikia.

- Vadovas: Registrations → Registration details → Messages. Gali siųsti,
  redaguoti ir šalinti savo žinutes. Refresh atnaujina pokalbį, Mark as read
  įrašo perskaitymo laiką. Neperskaitytos žinutės paryškintos; pasirinkus žinutę
  matomi kitų dalyvių perskaitymo laikai ir jų naudotojų ID.
- Administratorius tuo pačiu keliu peržiūri ir šalina registracijos žinutes.
  Jis nėra pokalbio dalyvis, todėl nesiunčia žinučių ir nekeičia perskaitymo būsenos.
- Administratoriaus viršuje Comments atidaro visų profilių komentarus su paieška.
  Parent ID rodo, kuriam komentarui atsakyta. Delete selected išvalo tekstą ir
  pažymi deleted=true; atsakymai bei jų ryšiai išlieka. Svetimų autorių tekstai
  neperrašomi ir nekuriami jų vardu.
- Reviews atidaro visus atsiliepimus. Hide / restore selected keičia active;
  paslėptas tekstas išlieka administratoriui, o vieši API sąrašai ir vidurkiai
  apima tik aktyvius atsiliepimus.
- Paslaugos Create / Edit lange Location pasirenkama AT_COMPANY, AT_CLIENT
  arba OUTDOORS. Įmonės Create / Edit lange galima įrašyti Latitude ir Longitude.
  Abi koordinatės neprivalomos, tačiau pildomos kartu; tikrinamos ribos ±90 / ±180.

Klasės: RegistrationMessagesDialog, CommentsDialog, ReviewsDialog kuria langus;
DialogUtils apjungia smulkius bendrus lentelių ir klaidų rodymo veiksmus.
CustomHibernate tikrina aktyvią rolę ir įmonės / registracijos priklausomybę
kiekvienos naujos duomenų operacijos metu. Android pokalbis ir desktop mato
bendrus įrašus; pakeitimus kitame įrenginyje reikia atnaujinti per Refresh.

Paleidus Maven test vykdomi 13 DesktopFeaturesTest bandymų su atskira H2
atminties DB: įmonių ribojimas, blokavimas, žinučių nuosavybė ir perskaitymo
laikai, komentarų atsakymų išsaugojimas, atsiliepimų aktyvumas, paslaugos vieta ir
slaptažodžio atkūrimo teisės bei BCrypt saugojimas.
H2 yra tik test priklausomybė; tavo MySQL bandymuose nenaudojama.
JavaFX langų ir Android tarpusavio veikimą dar patikrink rankiniu būdu.


### Slaptažodžio atkūrimas desktop

Administratoriaus Users skirtuke pasirink naudotoją ir spausk Reset password.
Naujas slaptažodis įvedamas du kartus; seno slaptažodžio nereikia.
UsersController parodo dialogą, o CustomHibernate.resetUserPassword iš naujo
patikrina aktyvų administratorių ir įrašo tik pasirinkto naudotojo slaptažodį.
Naudojamas bendras Passwords.hash: bent 6 simboliai ir ne daugiau kaip 72 UTF-8
baitai; DB saugomas BCrypt hash. Galima atkurti visų rolių paskyras, taip pat
savo administratoriaus slaptažodį. Kiti paskyros laukai ir blokavimas nesikeičia.
Veiksmas pakeičia kito prisijungimo slaptažodį; jau aktyvių sesijų neuždaro.
