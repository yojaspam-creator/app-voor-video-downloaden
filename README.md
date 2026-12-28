# FIDYO

Android-app om video's van YouTube, TikTok en Instagram via een link op te slaan als MP4 of MP3.
Alles draait op de telefoon zelf: geen server, account, advertenties of tracking.

<p>
  <img src="docs/schermen/1-start.png" width="19%" alt="Startscherm met linkveld">
  <img src="docs/schermen/2-video.png" width="19%" alt="Gevonden video met formaat en kwaliteit">
  <img src="docs/schermen/3-status.png" width="19%" alt="Voortgang van de download die je net startte">
  <img src="docs/schermen/4-downloads.png" width="19%" alt="Voortgang, wachtrij en geschiedenis">
  <img src="docs/schermen/5-instellingen.png" width="19%" alt="Instellingen in het donkere thema">
</p>

## Functies

- Video als MP4 of geluid als MP3, met vooraf de geschatte grootte.
- Vooraf een stuk kiezen en bekijken; alleen dat stuk wordt bewaard. De hele video wordt daarvoor
  wel eerst opgehaald.
- Downloaden met één tik via het deelmenu van een andere app.
- Wachtrij, geschiedenis en opnieuw proberen.

## Installeren

Download de APK bij **Actions**, open de nieuwste run en kies onder *Artifacts*:

- `FIDYO-arm64`: voor vrijwel elke telefoon vanaf ongeveer 2017.
- `FIDYO-universeel`: werkt op alle toestellen, maar is ruim twee keer zo groot.

Vereist Android 8.0 of hoger.

## Bouwen en testen

```sh
./gradlew assembleRelease      # APK's in app/build/outputs/apk/release
./gradlew testDebugUnitTest    # tests; schermafbeeldingen in app/build/schermen
```

De echte downloadmotor testen op een emulator, met een map waarin `clip.mp4` en het officiële
bestand `yt-dlp` staan:

```sh
python3 tools/testserver.py MAP
./gradlew connectedDebugAndroidTest
```

## Opbouw

| Map | Inhoud |
|---|---|
| `core` | Linkherkenning, formaatkeuze, foutmeldingen en voortgang; zonder Android-code |
| `engine` | yt-dlp uitvoeren en bijwerken, en knippen met FFmpeg |
| `download` | Wachtrij, achtergronddienst en meldingen |
| `data` | Geschiedenis, instellingen en opslag in Download/FIDYO |
| `ui` | Schermen; kleuren en letters staan in `ui/theme`, herbruikbare onderdelen in `ui/components` |

Het uiterlijk volgt de [ontwerpgids](docs/ontwerpgids.md) (Maatje). Knippen, het venster in het deelmenu
en de status na het starten van een download staan daar niet in en volgen dezelfde stijl.

## Ondertekenen

Zonder instellingen gebruikt de build de testsleutel in `signing/`. Die is openbaar en alleen voor
eigen gebruik. Voor publicatie stel je in GitHub de secrets `FIDYO_KEYSTORE_BASE64`,
`FIDYO_KEYSTORE_PASSWORD`, `FIDYO_KEY_ALIAS` en `FIDYO_KEY_PASSWORD` in.

## Licentie

GPL-3.0, zie [LICENSE](LICENSE). Dat is verplicht, omdat FIDYO de GPL-library
[youtubedl-android](https://github.com/yausername/youtubedl-android) gebruikt. De app bevat verder
yt-dlp, FFmpeg, Python, QuickJS en AndroidX Media3, en de lettertypen Plus Jakarta Sans en DM Sans (OFL 1.1, tekst in
`app/src/main/assets/licenties`). De werking is geïnspireerd op
[Seal](https://github.com/JunkFood02/Seal); er is geen code of vormgeving van Seal overgenomen.
