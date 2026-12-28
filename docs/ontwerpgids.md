# FIDYO · Maatje

Open de PDF voor de opdracht aan Claude en de weergave van alle 14 toestanden per thema. De losse PNG’s staan in Schermen. Gebruik FIDYO-paars.svg op lichte achtergronden en FIDYO-lavendel.svg op donkere. De letters van het woordmerk zijn vectorpaden. Gebruik de volledige naam FIDYO in lopende tekst. Voor de launcher staan de drie lagen en een vierkante export in App-icoon.

## Kleuren

| Material 3 | Licht | Donker |
|---|---|---|
| primary | #503CE6 | #B3A7FF |
| onPrimary | #FFFFFF | #221452 |
| primaryContainer | #E9E6FF | #322D56 |
| onPrimaryContainer | #282098 | #E8E6FF |
| secondary | #535773 | #C3C6E2 |
| onSecondary | #FFFFFF | #242844 |
| secondaryContainer | #E1E4F6 | #343852 |
| onSecondaryContainer | #242844 | #E6E8FF |
| tertiary | #14654D | #8CE4BF |
| onTertiary | #FFFFFF | #003827 |
| background | #F5F6FE | #0C0D16 |
| onBackground | #18193B | #F8F8FF |
| surface | #FFFFFF | #171925 |
| onSurface | #18193B | #F8F8FF |
| surfaceContainer | #E9EBF8 | #252738 |
| surfaceVariant | #E1E4F6 | #30334E |
| onSurfaceVariant | #575C77 | #B9BBCF |
| outline | #8489A6 | #787D99 |
| error | #AC2637 | #FFB3B9 |
| onError | #FFFFFF | #5E001A |
| errorContainer | #FFE2E5 | #51222F |
| onErrorContainer | #721626 | #FFE0E2 |

De hoofdknop loopt van #6649EF naar #4432D9 in licht en van #C6B9FF naar #AA9BFF in donker. De actieve download loopt van #6143EB naar #3B31CE in licht en van #4633AA naar #312483 in donker. Het logo zelf blijft effen.

## Typografie

Plus Jakarta Sans voor de app. Koppel de vier meegeleverde TTF-bestanden aan hun gewichten. Gebruik het kant-en-klare SVG-woordmerk met de vormen van DM Sans 900.

| Rol | Grootte sp | Gewicht | Regelhoogte sp |
|---|---|---|---|
| Titel | 29 | 800 | 36 |
| Video en percentage | 21 | 800 | 28 |
| Sectie | 18-19 | 800 | 26 |
| Hoofdknop | 16-17 | 800 | 24 |
| Tekst en invoer | 15-16 | 500-700 | 23 |
| Metadata en keuzes | 12-14 | 500-800 | 18-21 |
| Navigatie | 12,5 | 500 of 800 | 18 |

## Afmetingen

Alle maten in dp. Referentie 360 × 800. Gebruik echte systeemranden. Zijmarge 16-20, ruimte 8-16, tikgebied minstens 48 × 48. Navigatie 80 plus systeemruimte. Laat de hoogte met de tekst meegroeien.

| Element | Breedte × hoogte | Radius |
|---|---|---|
| Invoerkaart | 324 × 156 | 25 |
| Leeg linkveld | 296 × 58 | 15 |
| Plakken | 296 × 58 | 16 |
| Miniatuur | 336 × 189 | 22 |
| Formaat | 156 × 64 | 16 |
| Videokwaliteit | 74 × 48 | 15 |
| Downloaden | 324 × 56 | 18 |
| Bezig | 328 × 182 | 24 |
| Wachtrij | 328 × 84 | 20 |
| Geschiedenis | 328 × 86 per regel | 20 rond geheel |
| Instellingenkaart | 320 × 90 of 157 | 21 |
| Verwijdervenster | 320 × 386 | 28 |

## 5. Toestanden en toegankelijkheid

Gebruik een tijdelijke laag van 10% van de voorgrondkleur boven de achtergrond bij indrukken. Houd de tekst zelf volledig dekkend. Toon bij toetsenbordfocus een zichtbare ring van 2 dp met 2 dp ruimte rondom. ‘Geen’ betekent dat het onderdeel die toestand functioneel niet heeft.

| Onderdeel | Normaal | Ingedrukt | Uitgeschakeld | Geselecteerd of actief | Fout |
|---|---|---|---|---|---|
| Linkveld | surface, outline, linkicoon | Geef focus en toon cursor | Alleen-lezen met vergrendelde invoer | Rand 2 dp primary, label blijft staan | error-rand, icoon en uitleg |
| Plakken | primary en klembord | Laag 10% | surfaceVariant, geen tik | Vervang door wissen na plakken | ‘Geen videolink op het klembord.’ |
| Ophalen en downloaden | primary met onPrimary | Laag 10% | surfaceVariant en onSurfaceVariant | Bezigmelding, blokkeer dubbel tikken | Behoud invoer en bied herstel |
| Keuzeknoppen | surface en outline | Laag 10% | Gedempt met uitleg over beschikbaarheid | primary en vinkje, of primaryContainer met vinkje en rand voor formaat | Benoem ongeldige keuze bij de groep |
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

