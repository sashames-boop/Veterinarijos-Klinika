# Duomenų bazės prisijungimas

Desktop programa, REST API ir `PasswordReset` naudoja du aplinkos kintamuosius:

- `DB_USERNAME` — MySQL naudotojo vardas.
- `DB_PASSWORD` — MySQL slaptažodis.

JDBC adresas ir tvarkyklė lieka esamuose konfigūracijos failuose.
Slaptažodis perduodamas tiksliai, nešalinant tarpų.

## Windows ir IntelliJ

Nustatyk kintamuosius Windows vartotojo **Environment Variables** nustatymuose.
Po pakeitimo iš naujo paleisk IntelliJ, kad nauji procesai juos paveldėtų.

Kitu kompiuteriu juos taip pat galima nustatyti per
**Run → Edit Configurations → Environment variables** atskirai desktop
(`main.Launcher`) ir API (`web.VetWebApp`) paleidimo konfigūracijoms.

Paprastas `.env` failas šiame projekte automatiškai neskaitomas.

## Kaip tai veikia

Desktop ir `PasswordReset` perduoda `DatabaseConfig.getProperties()` į
`Persistence.createEntityManagerFactory(...)`.
Spring API reikšmes pasiima per `${DB_USERNAME}` ir `${DB_PASSWORD}`
iš `application.properties`.

Jei kintamieji nenustatyti, paleidimas sustoja; kode nėra atsarginių
prisijungimo duomenų.
