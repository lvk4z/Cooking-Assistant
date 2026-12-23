# Asystent gotowania – dokumentacja projektu

Przedmiot: Systemy mobilne – Android (AGH)
Autor: Łukasz Zegar
Platforma: Android (minSdk 26 / Android 8.0, compileSdk / targetSdk 37)
Technologie: Kotlin 2.2.10, Jetpack Compose (Material 3), Room 3, Navigation 3
Identyfikator pakietu: `com.example.cookingassistant` (wersja 1.0)

---

## 1. Opis projektu

Aplikacja prowadzi użytkownika przez przepis kulinarny krok po kroku bez konieczności dotykania ekranu telefonu. Podczas gotowania dłonie są często mokre lub brudne, dlatego przełączanie kroków obsługiwane jest głosem oraz gestami nad czujnikiem zbliżeniowym, a treść bieżącego kroku odczytywana jest przez syntezator mowy.

Aplikacja składa się z trzech ekranów:

1. Lista przepisów (`RecipeListScreen`) – wyświetla przepisy z lokalnej bazy danych wraz z liczbą składników i kroków. Przy pierwszym uruchomieniu baza zapisuje trzy przepisy startowe (Jajecznica, Naleśniki, Makaron z sosem pomidorowym). Z ekranu można skopiować szablon JSON do schowka i zaimportować własny przepis z pliku.
2. Składniki (`RecipeIngredientsScreen`) – prezentuje listę składników przed rozpoczęciem gotowania. Pozycje można odhaczać na checkliście, ale nie jest to wymagane do przejścia dalej.
3. Ekran gotowania (`CookingScreen`) – wyświetla aktualny krok, pasek postępu oraz aktywne minutniki. Sterowanie głosem i gesty działają w tle bez dodatkowych paneli na ekranie (komunikat pojawia się wyłącznie przy braku zgody na mikrofon lub błędzie nasłuchu). Dopóki widok gotowania jest otwarty, ekran nie wygasa. Do dyspozycji są również przyciski ekranowe (*Wstecz*, *Dalej*, *Powtórz*, *Wyjdź do listy*).

## 2. Główne funkcje

- Automatyczny odczyt kroków po polsku przy pomocy systemowego syntezatora mowy (`TextToSpeech`). Aktualny krok można powtórzyć przyciskiem, komendą głosową albo gestem.
- Rozpoznawanie mowy offline w oparciu o bibliotekę Vosk i polski model `vosk-model-small-pl-0.22`, bez wysyłania nagrań do sieci. Aplikacja reaguje na komendy `dalej`, `wstecz`, `powtórz`, pytania o ilość składnika (np. *„ile mąki?”*, *„jaka ilość mleka?”*) oraz pytania o pozostały czas minutników (*„ile czasu zostało?”*). Na czas odtwarzania TTS nasłuch jest wstrzymywany, aby uniknąć rozpoznawania własnego głosu.
- Gesty bezdotykowe z użyciem czujnika zbliżeniowego: jedno machnięcie dłonią przechodzi do następnego kroku, dwa machnięcia cofają do poprzedniego, a przytrzymanie dłoni nad czujnikiem przez min. 800 ms powtarza bieżący krok.
- Minutniki kroków działające równolegle i w tle. Kroki z określonym czasem uruchamiają timer automatycznie; każdy minutnik można zrestartować. Po upływie czasu aplikacja podaje nie tylko numer kroku, ale też czynność do wykonania (`timerDoneText`) – przy otwartym ekranie głosowo, a w tle w powiadomieniu dźwiękowym.
- Przywracanie stanu po ubiciu procesu przez system: stos nawigacji, numer kroku i terminy aktywnych minutników wracają do zapisanej postaci.
- Lokalna baza przepisów (Room 3) oraz import nowych przepisów z plików JSON przez systemowy selektor plików.

## 3. Wykorzystane mechanizmy Androida

| Obszar | Komponenty i API | Zastosowanie w projekcie |
|---|---|---|
| Interfejs i motyw | Jetpack Compose (BOM `2026.08.00`), Material 3 (`MaterialTheme`, `lightColorScheme`, `Scaffold`, `Card`, `LazyColumn`, `LinearProgressIndicator`), `ComponentActivity`, `enableEdgeToEdge` | Budowa trzech ekranów, wspólna jasna paleta (`CookingAssistantTheme`), obsługa pasków systemowych. |
| Ekran i zasoby | `LocalView.keepScreenOn` w `DisposableEffect`, `strings.xml`, `plurals.xml` | Utrzymanie włączonego ekranu podczas gotowania; teksty UI oraz polska odmiana minut, sekund, składników i kroków. |
| Nawigacja | Navigation 3 (`navigation3-runtime`, `navigation3-ui` `1.1.7`), `NavDisplay`, `NavEntry`, `mutableStateListOf`, `rememberSaveableStateHolderNavEntryDecorator`, `rememberViewModelStoreNavEntryDecorator` | Typowane klucze tras (`RecipeListRoute`, `IngredientsRoute`, `CookingRoute`), zapis stosu przez `rememberSaveable` i `listSaver`, zakres `ViewModel` przypisany do wpisów stosu. |
| Architektura i cykl życia | `ViewModel`, `viewModelFactory` + `initializer`, `SavedStateHandle` (`createSavedStateHandle()`), `StateFlow` + `collectAsStateWithLifecycle`, `LifecycleEventObserver` | Przechowywanie stanu ekranów, zapis kroku i terminów timerów, uruchamianie i zatrzymywanie nasłuchu oraz czujnika w `ON_START` / `ON_STOP`. |
| Baza danych | Room 3 (`androidx.room3` `3.0.2`), KSP (`2.3.6`), `AndroidSQLiteDriver`, `Flow` | Przechowywanie przepisów w tabeli `recipes` (`AppDatabase`, `RecipeDao`, `RecipeEntity`) i reaktywny odczyt listy. |
| Pliki i schowek | `ActivityResultContracts.OpenDocument`, `ContentResolver.openInputStream`, `ClipboardManager`, `ClipData`, `org.json` (`JSONObject`, `JSONArray`) | Import pliku JSON przez Storage Access Framework, serializacja składników i kroków, kopiowanie szablonu do schowka. |
| Mowa (TTS i ASR) | `android.speech.tts.TextToSpeech`, `UtteranceProgressListener`, `<queries>` (`ACTION_TTS_SERVICE`), `vosk-android` (`0.3.75`) + `jna`, `StorageService`, `Handler(Looper.getMainLooper())`, `Executors` | Odczyt komunikatów po polsku (`pl-PL`), lokalna transkrypcja 16 kHz z modelu w `assets`, ładowanie modelu w osobnym wątku i powrót na wątek główny. |
| Czujniki | `SensorManager`, `Sensor.TYPE_PROXIMITY`, `SensorEventListener`, `SystemClock.elapsedRealtime()` | Wykrywanie machnięć i przytrzymań dłoni nad telefonem z pomiarem czasu monotonicznego. |
| Alarmy i powiadomienia | `AlarmManager` (`setExactAndAllowWhileIdle` z fallbackiem na `setAndAllowWhileIdle`, `ELAPSED_REALTIME_WAKEUP`), `PendingIntent.getBroadcast`, `BroadcastReceiver`, `NotificationManager`, `NotificationChannel`, `Notification.Builder`, `RingtoneManager`, `AudioAttributes` | Powiadomienia dźwiękowe po zakończeniu minutnika niezależnie od stanu UI (`CookingTimerScheduler`, `CookingTimerFinishedReceiver`). |
| Uprawnienia | `RECORD_AUDIO`, `POST_NOTIFICATIONS` (API 33+), `SCHEDULE_EXACT_ALARM` (API 31+), `ActivityResultContracts.RequestPermission`, `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` | Obsługa zgód w czasie działania aplikacji oraz otwieranie ustawień dokładnych alarmów. |

## 4. Struktura kodu i architektura

Aplikacja jest jedno-modułowa i korzysta z prostego układu MVVM bez bibliotek DI (bez Hilt/Dagger). Ekrany Compose otrzymują gotowy stan i funkcje zwrotne (callbacki), nie zależą od biblioteki nawigacji ani bazy danych, a instancje `ViewModel` tworzone są przez fabryki `viewModelFactory`.

Kod znajduje się w pakiecie `com.example.cookingassistant` (`app/src/main/java/com/example/cookingassistant/`):

- `MainActivity.kt` – punkt wejścia aplikacji, konfiguracja Navigation 3 oraz zapis i odtwarzanie stosu tras.
- `data/` – warstwa danych: konfiguracja bazy Room 3 (`AppDatabase`), zapytania (`RecipeDao`), encja (`RecipeEntity`), modele (`Recipe`, `Ingredient`, `Step`), serializacja i szablon JSON (`RecipeJsonCodec`) oraz repozytorium z przepisami domyślnymi (`RecipeRepository`).
- `ui/` – logika ekranów i minutników: `RecipeListViewModel`, `CookingViewModel`, modele stanu i funkcje odtwarzania timerów (`CookingUiState`), planowanie alarmów i odbiornik powiadomień (`CookingTimerScheduler`, `CookingTimerFinishedReceiver`).
- `ui/screens/` i `ui/theme/` – ekrany Compose (`RecipeListScreen`, `RecipeIngredientsScreen`, `CookingScreen`, `SpeechTranscription`) oraz definicja palety kolorów (`CookingAssistantTheme`).
- `voice/` – obsługa syntezy mowy (`TtsManager`), lokalnego nasłuchu Vosk (`SpeechManager`) i parser komend oraz pytań głosowych (`VoiceCommand.kt`).
- `gesture/` – rejestracja czujnika zbliżeniowego i obsługa timeoutów (`ProximityGestureManager`) oraz maszyna stanów rozróżniająca gesty (`ProximityGestureInterpreter`).

## 5. Budowanie i format importu JSON

Projekt budowany jest przez Gradle (AGP `9.4.1` z wbudowaną obsługą Kotlina, KSP `2.3.6`, Java 17). Przed właściwą kompilacją zadanie `prepareVoiceModel` pobiera archiwum `vosk-model-small-pl-0.22.zip`, sprawdza jego sumę SHA-256 i wypakowuje pliki do `assets/model-pl` – pierwsze budowanie wymaga dostępu do sieci.

Struktura pliku JSON przyjmowanego przy imporcie:

```json
{
  "title": "Nazwa przepisu",
  "ingredients": [
    { "amount": "200 gramów mąki", "names": ["mąka", "mąki", "mąkę"] }
  ],
  "steps": [
    { "text": "Wymieszaj składniki w misce." },
    {
      "text": "Smaż przez 3 minuty.",
      "timerSeconds": 180,
      "timerDoneText": "Zdejmij patelnię z ognia i przełóż na talerz."
    }
  ]
}
```

Tablica `names` zawiera formy odmiany używane przy pytaniach głosowych o ilość składnika (przy jej braku używana jest wartość pola `amount`). Pola `timerSeconds` (dodatnia liczba całkowita) oraz `timerDoneText` (komunikat po zakończeniu odliczania) są opcjonalne.

## 6. Testy i znane ograniczenia

W `app/src/test` znajdują się trzy zestawy testów jednostkowych (JUnit 4):

- `CookingTimerStateTest` – utrzymanie indeksu kroku w granicach przepisu, serializacja i przywracanie terminów timerów, obliczanie pozostałego czasu (z zaokrągleniem w górę) oraz odrzucanie błędnych i powielonych wpisów.
- `TimerVoiceQuestionTest` – rozpoznawanie pytań o pozostały czas minutników i pomijanie pytań na inne tematy.
- `ProximityGestureInterpreterTest` – interpretacja pojedynczego i podwójnego machnięcia, przytrzymania oraz blokady (cooldown) po wykryciu gestu.

Znane ograniczenia obecnej wersji:

- `SavedStateHandle` przywraca stan po odtworzeniu procesu przez system w obrębie zachowanego zadania. Wymuszone zatrzymanie aplikacji, usunięcie jej z ostatnich aplikacji lub restart telefonu kasuje zapisany krok i alarmy (oparte o zegar `elapsedRealtime`).
- Dostępny jest import nowych przepisów z JSON, natomiast aplikacja nie zawiera jeszcze formularza edycji ani usuwania istniejących przepisów.
- Dokładność powiadomień w tle zależy od nadania zgód `POST_NOTIFICATIONS` (Android 13+) oraz `SCHEDULE_EXACT_ALARM` (Android 12+). Bez zgody na dokładne alarmy system może opóźnić powiadomienie.
- Obsługa gestów wymaga fizycznego czujnika zbliżeniowego; na telefonach bez sensora pozostaje nieaktywna.
