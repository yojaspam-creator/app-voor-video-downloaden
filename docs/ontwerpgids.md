
# FIDYO · Vouw

Ontwerpgids voor Android · Jetpack Compose en Material 3

Het lege scherm legt de nadruk op **Plakken**. Met een geldige link wordt **Video ophalen** de hoofdactie. Zodra de video is gevonden, verschuift die nadruk naar **Downloaden**. De gevouwen F komt terug in de kop, de illustratie en het app-icoon.

## 1. Schermen en bediening

Elke afbeelding meet 1080 × 2400 px. Het ontwerp gaat uit van 360 × 800 dp bij 3 px per dp. In de app bepaalt de beschikbare ruimte de indeling. De statusbalk en gebarenbalk in de afbeeldingen zijn voorbeelden.

| Nr. | Scherm | Gedrag |
|---|---|---|
| 01 | Nieuw, leeg | Plakken leest het klembord na een tik. Het veld accepteert ook typen. Een gedeelde link komt in hetzelfde veld. |
| 02 | Link geplakt | Het label blijft zichtbaar. Het kruis wist de invoer. Video ophalen wordt actief bij een bruikbare link. |
| 03 | Ophalen | Toon ‘Video ophalen...’ met een bewegende balk zonder percentage. Het kruis stopt het ophalen en wist de link. |
| 04 | Bijwerken | Bij een noodzakelijke update verschijnt ‘Downloader wordt eerst bijgewerkt...’. Ga daarna verder met ophalen. |
| 05 | Liggende video | Behoud de volledige miniatuur waar mogelijk. Zet de duur op een ondoorzichtig vlak. De gekozen kwaliteit geldt voor de zichtbare indeling. |
| 06 | Staande video en lange titel | Gebruik 9:16 naast de tekst. De volledige titel mag doorgroeien. Bij te weinig breedte komt de titel onder de miniatuur. MP3 toont alleen bitrates. |
| 07 | Ophalen mislukt | Behoud de link en leg de oorzaak uit. Toon bij een mogelijk verouderde downloader beide herstelacties. Geef bij invoerfouten een gerichte aanwijzing onder het veld. |
| 08 | Downloads | Zet actieve taken boven de wachtrij. Het kruis annuleert alleen de betreffende taak. Een voltooid bestand kan worden geopend, gedeeld en verwijderd. |
| 09 | Geschiedenis | Toon ‘Mislukt’ met oorzaak of ‘Geannuleerd’ met icoon. Bij een taak zonder bestand is alleen verwijderen uit de lijst beschikbaar. |
| 10 | Lege lijst | De knop Nieuwe download opent Nieuw. |
| 11 | Verwijderen | Bestand verwijderen wist bestand en vermelding. Alleen uit lijst bewaart het bestand. Annuleren, terug en buiten het venster tikken behouden beide. |
| 12–13 | Instellingen | Twee posities van één scrollbare lijst. Bewaar formaat en de beide kwaliteitskeuzes apart. De getoonde versienummering en instellingen zijn voorbeeldwaarden. |
| 14 | Grote tekst | Voorbeeld met grotere letters. Laat de illustratie vervallen, plaats Plakken onder het veld en maak de navigatie hoger. De deeltip blijft bereikbaar door te scrollen. |

Gebruik bij nieuwe taken de waarden uit Instellingen. Wisselen tussen MP4 en MP3 onthoudt per formaat de laatst gekozen kwaliteit. Toon alle beschikbare opties als één keuzegroep. Plaats de uitleg over H.264 alleen bij een passend bestandsformaat. Gebruik echte titels, makers, formaten, versies, voortgang en resterende tijd uit de app.

## 2. Kleuren

De waarden hieronder zijn de vaste merkkleuren. Gebruik de on-rol als voorgrond van de gelijknamige achtergrond. Voor de inactieve hoofdknop gelden surfaceVariant en onSurfaceVariant. De voorbeeldschermen tonen ‘Kleuren van je achtergrond’ uit.

| Material 3 | Licht | Donker |
|---|---|---|
| primary | #4938E8 | #BDB8FF |
| onPrimary | #FFFFFF | #241B78 |
| primaryContainer | #EBECFF | #343065 |
| onPrimaryContainer | #282098 | #E8E6FF |
| secondary | #535773 | #C3C6E2 |
| onSecondary | #FFFFFF | #242844 |
| secondaryContainer | #E1E4F6 | #343852 |
| onSecondaryContainer | #242844 | #E6E8FF |
| tertiary | #14654D | #8CE4BF |
| onTertiary | #FFFFFF | #003827 |
| background | #F7F8FF | #101122 |
| onBackground | #16183C | #F3F2FF |
| surface | #FFFFFF | #191B31 |
| onSurface | #16183C | #F3F2FF |
| surfaceContainer | #F0F1FC | #22243E |
| surfaceVariant | #E1E4F6 | #30334E |
| onSurfaceVariant | #525673 | #C3C6E1 |
| outline | #8185A3 | #888DB2 |
| error | #AC2637 | #FFB3B9 |
| onError | #FFFFFF | #5E001A |
| errorContainer | #FFE2E5 | #51222F |
| onErrorContainer | #721626 | #FFE0E2 |


| Extra toepassing | Licht | Donker |
|---|---|---|
| Scheidingslijn en kaartrand | #DFE1F2 | #383A56 |
| Verloop bovenaan naar background | #ECEEFF | #232544 |
| Duurlabel met witte tekst | #16183C | #16183C |
| Dimlaag achter het venster | #07091C op 60% | #07091C op 60% |

De controle van 68 vaste tekst-achtergrondcombinaties, inclusief ingedrukte en uitgeschakelde knoppen, gaf minimaal **5,66 op 1**. Zie Ontwerp/Contrast.csv voor de berekening per paar. Gebruik outline voor bedieningselementen en de lichtere scheidingslijn alleen voor decoratieve begrenzing.

Vanaf Android 12 kan de gebruiker de systeemkleuren inschakelen. Controleer dan de uiteindelijke combinaties opnieuw, ook na een themawissel. Gebruik het vaste kleurpaar als het contrast onder 4,5 op 1 valt. Behoud de merkkleuren in logo en illustratie. Bij ‘Systeem’ volgt het thema de apparaatinstelling.

## 3. Typografie

**Plus Jakarta Sans** uit Google Fonts. Vier statische TTF-bestanden met Latijnse tekens en de OFL-licentie staan in Lettertype. Koppel elk bestand expliciet aan zijn gewicht via FontFamily. Laat Android voor ontbrekende tekens in videotitels een systeemlettertype kiezen. Alle tekst schaalt mee via sp. De standaard letterafstand is −0,1 sp en vanaf 16 sp −0,3 sp. Gebruik −0,85 sp voor de grote koppen.

| Toepassing | Grootte in sp | Gewicht | Regelhoogte in sp |
|---|---|---|---|
| Schermkop | 29 | 800 | 36 |
| Statuskop | 27 | 800 | 34 |
| Kop bij lege lijst | 26 | 800 | 34 |
| Dialoogtitel | 22 | 800 | 29 |
| Videotitel en foutkop | 20 | 800 | 27 |
| Sectie Downloads | 19 | 800 | 26 |
| Sectie Instellingen en smalle videotitel | 18 | 800 | 25 |
| Hoofdknop | 16 | 700 | 24 |
| Invoerhint | 16 | 500 | 24 |
| Percentage | 16 | 800 | 24 |
| Groepsnaam, kaarttitel en dialoogknop | 15 | 700 | 22 |
| Uitleg | 15 | 500 | 23 |
| Plakken en geselecteerde keuze | 14 | 700 | 20 |
| Keuze, snelheid en resterende tijd | 14 | 600 | 20 |
| Link, maker, status en aanvullende uitleg | 14 | 500 | 21 |
| Vier kwaliteitsopties naast elkaar | 13 | 600 of 700 | 18 |
| Bestandsgegevens en kleine uitleg | 13 | 500 | 18 |
| Navigatie normaal en geselecteerd | 12,5 | 500 of 700 | 18 |
| Veldlabel en duur | 12 | 600 of 700 | 16 |

## 4. Maten en indeling

Alle waarden zijn in dp. Hoogtes van tekstdragende onderdelen zijn minima bij de getoonde tekstgrootte. Laat ze meegroeien met de inhoud. Gebruik afgeronde rechthoeken zonder schaduw voor de bediening.

| Onderdeel | Afmetingen en ruimte | Hoekstraal |
|---|---|---|
| Pagina | 20 links en rechts, 320 beschikbaar op 360 breed | — |
| Afstanden | 4 binnen tekstgroepen, 8 tussen opties, 12–16 tussen onderdelen, 24–32 tussen secties | — |
| Kop Nieuw | Logo circa 108 × 27, gecentreerd, 16 onder de statusbalk | — |
| Klein beeldmerk | 31 × 29, rechts in de schermkop | — |
| Linkveld | 66 hoog, 16 binnenruimte, tekst begint 48 vanaf de linkerrand | 21 |
| Plakken | 109 × 48 in het veld, 9 rondom aan de rechterkant | 14 |
| Hoofdknop | 56 hoog, volle breedte, 8 tussen icoon en tekst | 18 |
| Keuzeknop | Minimaal 48 hoog, 8 tussenruimte, rand 1 of 1,7 bij selectie | 14 |
| Voorbeeldvideo | Liggend 320 × 180 of staand 126 × 224, 16 tot tekstkolom | 20 of 18 |
| Duur | 48 × 22, 10 van de onder- en rechterrand | 7 |
| Lijstminiatuur | 72 × 56, 12 tot de tekst | 12 |
| Downloadkaart | 14–16 binnenruimte, bezig 151 hoog, wachtrij 88 | 21 |
| Geschiedeniskaart | Voltooid 138, mislukt 157, geannuleerd 122 hoog | 21 |
| Voortgang | 7 hoog bij downloads, 6 bij ophalen | Halve hoogte |
| Foutkaart | 300 hoog, binnenruimte 20, knoppen 52 hoog met 12 ertussen | 24 |
| Dialoog | 320 breed, 386 hoog, 20 binnenruimte, acties 52, 50 en 48 hoog | 28 |
| Instellingen | Schakelkaart 89–90 hoog, updatekaart 157 hoog | 21 |
| Schakelaar | 50 × 30 zichtbaar, hele rij bedienbaar | 15 |
| Pictogram | Bron 24 × 24, doorgaans 18–24 zichtbaar, tikgebied minimaal 48 × 48 | — |
| Navigatie | 80 hoog plus onderste systeemruimte, 3 gelijke doelen, indicator 58 × 32 | 12 |

Gebruik Scaffold met NavigationBar en scrollbare inhoud binnen de systeemranden. De afbeeldingen bevatten 30 dp boven en 27 dp onder voor het systeem. Lees in de app de werkelijke insets uit. Gebruik imePadding bij het toetsenbord. Houd de primaire actie bereikbaar, ook op kleine schermen.

Gebruik FlowRow voor de opties als de labels te breed worden. Verdeel ze over twee rijen of één kolom. Laat titels en foutmeldingen doorlopen. Geef een URL horizontale scrollruimte. Verplaats Plakken onder de invoer als de tekst anders wordt ingekort. Geef de navigatie genoeg hoogte voor meerregelige labels. Beperk de lettergrootte niet. Controleer ook 200% met een smalle schermbreedte en geopend toetsenbord.

## 5. Toestanden en toegankelijkheid

Gebruik een tijdelijke laag van 10% van de voorgrondkleur boven de achtergrond bij indrukken. Houd de tekst zelf volledig dekkend. Toon bij toetsenbordfocus een zichtbare ring van 2 dp met 2 dp ruimte rondom. ‘Geen’ betekent dat het onderdeel die toestand functioneel niet heeft.

| Onderdeel | Normaal | Ingedrukt | Uitgeschakeld | Geselecteerd of actief | Fout |
|---|---|---|---|---|---|
| Linkveld | surface, outline, linkicoon | Geef focus en toon cursor | Alleen-lezen met vergrendelde invoer | Rand 2 dp primary, label blijft staan | error-rand, icoon en uitleg |
| Plakken | primary en klembord | Laag 10% | surfaceVariant, geen tik | Vervang door wissen na plakken | ‘Geen videolink op het klembord.’ |
| Ophalen en downloaden | primary met onPrimary | Laag 10% | surfaceVariant en onSurfaceVariant | Bezigmelding, blokkeer dubbel tikken | Behoud invoer en bied herstel |
| Keuzeknoppen | surface en outline | Laag 10% | Gedempt met uitleg over beschikbaarheid | primaryContainer, vinkje en rand | Benoem ongeldige keuze bij de groep |
| Navigatie | Icoon en label | Laag rond icoon | Houd alle drie bereikbaar | Gevuld vlak, vet label en geselecteerde status | Toon fout op betreffende pagina |
| Icoonknop | Tikvlak 48 × 48 met actienaam | Ronde laag | Verberg ongeldige actie of leg uit | Geen blijvende selectie | Geef de mislukte actie in tekst aan |
| Miniatuur en titel | Beeld, titel, maker, duur | Geen eigen actie | Geen | Geen | Neutraal video- of audio-icoon bij ontbrekend beeld |
| Voortgang | Balk met percentage, snelheid en tijd | Geen | Verberg na stoppen | Onbepaald bij ophalen, bepaald bij download | Stop de balk en toon oorzaak |
| Downloadkaart | Titel en bestandsgegevens | Alleen de actie reageert | Verberg openen en delen zonder bestand | Actieve status staat ook in tekst | Fouticoon, Mislukt en oorzaak |
| Wachtrij | Volgorde en annuleren | Laag op het kruis | Blokkeer tijdens annuleren | Verplaats naar Bezig bij start | Zet in geschiedenis met uitleg |
| Schakelaar | Links, tekst Uit | Laag rond knop | Vermeld beperking bij de rij | Rechts, vinkje en tekst Aan | Herstel vorige waarde en meld oorzaak |
| Bijwerken | Tekstknop met update-icoon | Laag 10% | Geen tweede update | ‘Bezig met bijwerken...’ met voortgang | ‘Bijwerken mislukt.’ en Opnieuw proberen |
| Foutkaart | errorContainer met tekst en icoon | Alleen herstelactie reageert | Blokkeer tijdens herstel | Toon voortgang bij herstel | Bewaar oorzaak en toon nieuwe poging |
| Verwijdervenster | Acties onder elkaar, Annuleren onderaan | Laag op gekozen actie | Blokkeer tijdens wissen | Geen vooraf gekozen verwijderactie | Houd vermelding en meld ‘Verwijderen mislukt.’ |
| Lege lijst | Illustratie en korte tekst | Alleen knop reageert | Geen | Geen | Gebruik geen lege lijst bij een leesfout |

Gebruik voor mobiel netwerk de teksten ‘Uit · Alleen via wifi’ en ‘Aan · Wifi en mobiel netwerk’. Voor achtergrondkleuren zijn dat ‘Uit · Vanaf Android 12’ en ‘Aan · Kleuren van je achtergrond’. Houd de huidige instelling bij een fout.

### Schermlezer

Geef knoppen zonder zichtbaar label een concrete omschrijving, bijvoorbeeld ‘Link wissen’, ‘Download van Boven de wolken annuleren’ en ‘Akoestische sessie delen’. Laat decoratieve illustraties en dubbele iconen weg uit de leesvolgorde. Groepeer opties met selectableGroup en geef de gekozen optie door als geselecteerd. Gebruik per schakelrij één bediening met de actuele aan- of uitstatus.

Geef de actieve download door met de werkelijke voortgang. Kondig statusovergangen aan zonder iedere snelheidswijziging voor te lezen. Verplaats focus bij een fout naar de uitleg. Houd de focus binnen het verwijdervenster en zet hem bij sluiten terug op de oorspronkelijke actie of het volgende lijstitem.

## 6. Logo en app-icoon

Het beeldmerk is een F met twee schuine vouwen en een teruggeslagen uiteinde. De snijhoek verbindt de letter met de gevouwen downloadpijl. Gebruik het complete logo in Nieuw en de losse F in de andere schermkoppen. Geef het logo minimaal een kwart van de beeldmerkhoogte aan vrije ruimte. Rek de bestanden niet uit.

In Logo staan de combinatie, het losse woordmerk en de F als SVG en transparante PNG. ‘Licht’ is bedoeld voor een lichte achtergrond en ‘donker’ voor een donkere. De letters zijn omgezet naar vectorpaden. Voor eenkleurige toepassingen zijn ook zwart en wit opgenomen.

De lagen in App-icoon hebben een eigen werkvlak van 108 × 108 dp. De voorgrond en monochrome variant hebben dezelfde positie binnen de veilige centrale cirkel met diameter 66 dp. Gebruik de volledige paarse achtergrond. Laat de launcher het masker bepalen. FIDYO-512.png is de vierkante PNG met een groter beeldmerk. Gebruik deze afbeelding alleen als zelfstandige export. De twee startillustraties staan in Illustraties. Rasteriseer ze desgewenst vooraf voor Compose zodat het kleurverloop en de schaduwen gelijk blijven.

## 7. Eigen pictogrammen

In Iconen staan 24 monochrome SVG-bestanden met een viewBox van 24 × 24. Gebruik de Compose-tint van het betreffende onderdeel. De standaardlijndikte is 1,9 dp bij 24 dp. Maak het aanraakgebied groter dan het getekende icoon.

| Groep | Bestanden zonder extensie |
|---|---|
| Navigatie | nieuw, downloads, instellingen |
| Invoer en bediening | link, plakken, verder, sluiten, vinkje, uitklappen, inklappen |
| Media en bestanden | video, audio, openen, delen, verwijderen |
| Status | wachtrij, fout, geannuleerd, opnieuw, leeg |
| Instellingen | informatie, netwerk, weergave, bijwerken |

## 8. Beweging

| Gebeurtenis | Duur | Uitwerking |
|---|---|---|
| Aanraken en loslaten | 80 en 120 ms | Laag verschijnt en verdwijnt binnen de vorm. |
| Geldige link | 160 ms | Laat Plakken overgaan in wissen en activeer Video ophalen. |
| Ophalen en bijwerken | 1200 ms per cyclus | Een segment beweegt rustig door de balk. Toon geen fictief percentage. |
| Video gevonden | 220 ms | Laat het voorbeeld en de keuzes opkomen vanuit 8 dp lager. Behoud de focus. |
| Formaat of kwaliteit | 140 ms | Laat het vinkje en de rand overgaan. Wissel de opties in 180 ms. |
| Download | 180 ms | Interpoleer tussen bekende percentages. Stop direct bij annuleren. |
| Navigatie | 180 ms | Wissel de geselecteerde indicator en de inhoud met een korte vervaging. |
| Foutmelding | 180 ms | Laat de uitleg opkomen en staan totdat de gebruiker handelt. |
| Dialoog openen en sluiten | 200 en 150 ms | Vervaag dimlaag en venster. Schaal van 96% naar 100% bij openen. |
| Schakelaar | 160 ms | Verplaats de knop en wissel de tekst en het vinkje. |

Respecteer de systeeminstelling voor minder beweging. Gebruik bij uitgeschakelde animaties directe overgangen en een vaste tekststatus voor onbepaalde voortgang. Geen enkele handeling wacht op een animatie.

## 9. Overdracht

Open Start.html voor de lokale galerij. Schermen bevat de originele PNG’s. Ontwerp bevat de kleurtabel als JSON, een Kotlin-voorbeeld en de contrastcontrole. Voeg in het Kotlin-bestand de pakketnaam van het eigen project toe. De getoonde voorbeeldlinks, landschappen, makers en bestandsgroottes dienen als testinhoud.

De PNG’s zijn ontwerpvoorbeelden. Controleer de uiteindelijke Compose-implementatie met TalkBack, 200% tekst, dynamische kleuren, een smal scherm, een geopend toetsenbord en lange videotitels. Controleer ook een afgebroken update en een bestand dat buiten de app is verwijderd.

