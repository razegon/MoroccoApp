# MoroccoApp -- Developer Journal

## Aktualizacja 3 grudnia 2026 — lokalizacja użytkownika, dystans POI i dane Maroka

### Implementacja lokalizacji na mapach

Dodano dwa współdzielone komponenty w `commonMain`:
- `MapUserLocationLayer` — opakowuje MapLibre `LocationIndicatorLayer`, prezentuje pozycję użytkownika i promień dokładności, dobiera kolor przez `getGpsAccuracyColor()` i obsługuje kliknięcie wskaźnika;
- `MapLocationTrackingEffect` — reaguje na zmianę pozycji i aktualizuje kamerę tylko wtedy, gdy śledzenie jest jawnie aktywne.

`PlaceMapSection` i `CityMapSection` korzystają z tych komponentów. Ręczne rozpoczęcie przesuwania mapy wyłącza śledzenie. Sam dostęp do GPS nie powoduje automatycznego podążania kamery.

W mapach pełnoekranowych dostępne są kontrolki dokładności i śledzenia. `MapLocationButton` obsługuje uprawnienia, żądanie lokalizacji oraz przejście do ustawień systemowych. Po powrocie z ustawień stan dostawcy lokalizacji jest odświeżany przez zmianę `locationProviderVersion`.

`CityDetailsContent` przekazuje wspólny `LocationState` do osadzonej i pełnoekranowej mapy miasta. Po późniejszej optymalizacji lokalizacja jest aktywna, gdy mapa jest widoczna na pierwszej stronie szczegółów albo gdy działa tryb pełnoekranowy. Nie powinna działać, gdy mapa jest ukryta lub użytkownik ogląda inną stronę pagera.

`FullscreenCityMapScreen` tworzy własny stan lokalizacji, ponieważ jest osobną trasą pełnoekranową.

Uwaga dotycząca mapy pojedynczego miejsca: w aktualnym archiwum `PlaceDetailsContent` tworzy stan z `enabled = isMapFullscreen`. Zatem GPS jest aktywny w pełnoekranowej mapie miejsca; nie należy zakładać, że działa również w osadzonej mapie miejsca.

### Dystans od użytkownika do wybranego POI

`CityPlacePreviewCard` otrzymał parametr `userLocation: Position?`. `CityMapSection` przekazuje ostatnią pozycję GPS do karty. Karta oblicza dystans do aktualnie wybranego POI, o ile obie lokalizacje mają poprawne współrzędne.

Zastosowano wzór Haversine:
- obliczenie odbywa się lokalnie w `commonMain`;
- wynik jest odległością w linii prostej po powierzchni Ziemi;
- nie jest to trasa piesza ani drogowa;
- wynik jest aktualizowany po zmianie pozycji GPS.

Formatowanie zostało doprecyzowane po pierwszym buildzie: najpierw dystans jest zaokrąglany do pełnych metrów, a następnie wybierana jest jednostka. Wartość od 1000 m po zaokrągleniu jest pokazywana w kilometrach z jednym miejscem po przecinku, np. `1,0 km`; mniejsze wartości są pokazywane w metrach.

`AnimatedContent` w karcie korzysta z `selected` przekazanego przez `targetState`, zamiast ponownie odczytywać zewnętrzne `placeData`. Dzięki temu zawartość karty odpowiada elementowi aktualnie animowanemu.

### Ograniczenie aktywności GPS w City Details

Po aktualizacji kodu ograniczono działanie dostawcy lokalizacji w `CityDetailsContent` do sytuacji, gdy mapa jest widoczna lub otwarta na pełnym ekranie. Usunięto także zduplikowane importy `rememberDefaultLocationProvider` i `rememberLocationState`.

### Aktualizacja danych Maroka

W osobnym zakresie zmieniono:
- `ma_cities.json`;
- `ma_monuments.json`;
- `ma_nature.json`;
- `MapConfig.kt`.

Zmiany danych zostały umieszczone w oddzielnym commicie od zmian GPS i karty POI.

### Commity funkcjonalne

Zmiany zostały rozdzielone na dwa commity:
1. `Add user location and POI distance to maps`
2. `Update Morocco places data and map configuration`

Hashy commitów nie zapisano w przekazanym materiale. Nie ma też potwierdzenia push ani merge do `main`; te operacje pozostają kolejnym etapem po aktualizacji dokumentacji.

### Weryfikacja

Użytkownik potwierdził:
- `:shared:compileKotlinMetadata` — build OK;
- `:app:assembleDebug` — build OK;
- rzeczywiste wyświetlanie dystansu od aktualnej pozycji GPS do wybranego POI.

Nie oznacza to potwierdzenia działania na iOS. Testy wieloplatformowe i zachowanie na iOS pozostają otwarte.

---

## Aktualizacja 11 listopada 2026 — rozwój modułu map

### Chronologia commitów mapowych

#### 11 listopada
- `90fa2e8 feat(map): add animated POI preview card` — karta podglądu
  wybranego POI, współdzielony `selectedPlaceId`, animowane przejścia
  pomiędzy wybranymi miejscami oraz przejście do istniejącego ekranu
  szczegółów.
- `0bc8af3 fix(ui): expand details pager on description pages` —
  poprawka wysokości pagera na stronach opisowych.
- `e70ad01 fix(map): preserve fullscreen city and place maps on rotation`
  — zachowanie pełnoekranowych map miasta i miejsca po obrocie ekranu.

#### 10 listopada
- `c912485 Refactor map components and add city POI markers` —
  wydzielenie `MapMarker`, `MarkerScale`, `MarkerStyle` i
  `PlaceMarkerStyles`; ikony kategorii POI; `iconKey` w GeoJSON;
  `cluster = true` w źródle GeoJSON mapy miasta; ujednolicenie
  obsługi kliknięć markerów.

#### 9 listopada
- `cf81d92 Implement fullscreen city and place maps` — osobne widoki
  pełnoekranowej mapy miasta i miejsca, `FullscreenCityMapScreen`,
  `CityMapSection`, przycisk fullscreen i integracja nawigacji.
- `63dd202 Fix fullscreen map location handling` — poprawki obsługi
  lokalizacji w pełnoekranowym kontekście mapy.

#### 8 listopada
- `7b4e121 Add GPS tracking to map` — przycisk śledzenia GPS i zmiany
  w `PlaceMapSection`.
- `5214509 Add GPS location recentering on marker tap` — ponowne
  centrowanie mapy na pozycji użytkownika po kliknięciu markera.
- `1e3cfef Add GPS accuracy indicator to map` — wskaźnik dokładności
  lokalizacji i aktualizacje modelu stanu GPS.

#### 7 listopada
- `7fed432 Document map architecture and GPS implementation` —
  dokumentacja architektury map i GPS.
- `6d7125e Add map navigation and GPS location support` — nawigacja
  mapowa i podstawowa obsługa lokalizacji GPS.
- `6e819e0 Refactor Place model and map area data` — refaktoryzacja
  modelu miejsca, DTO, mappera i danych obszarów mapy.

#### 6 listopada
- `c74b49c Implement place maps and map navigation` — pierwsza
  integracja mapy miejsca z ekranem szczegółów i nawigacją.

### Potwierdzone szczegóły implementacji markerów

`c912485` wprowadził `MapMarker` wykorzystujący `SymbolLayer`.
GeoJSON zawiera `placeId` oraz `iconKey`, a callback wyszukuje
odpowiadający `PlaceData`. Dla źródła GeoJSON w `CityMapSection`
ustawiono `cluster = true`. Diff potwierdza włączenie grupowania,
ale nie opisuje kompletnego UI klastrów.

### Stan gałęzi w chwili dokumentowania

Na podstawie `git log` przekazanego 11 listopada:
- aktywna gałąź: `feature/kmp-maps`;
- lokalny `HEAD`: `90fa2e8`;
- `origin/feature/kmp-maps` wskazywał na `cf81d92`;
- commity po `cf81d92` były widoczne lokalnie, ale nie ma potwierdzenia
  ich wypchnięcia na remote.

Nie traktować lokalnego commita jako wypchniętego bez ponownego
sprawdzenia `git status` i `git log`.

Autor: Kamil Barszczewski

## Cel projektu

Stworzenie nowoczesnej aplikacji podróżniczej w Kotlin + Jetpack Compose
jako projektu portfolio.

## Oś czasu
-   28 sierpnia 2026 -- ujednolicenie CityDetails i PlaceDetails:
-   24--27 sierpnia 2026 -- rozwój `PlaceDetailsScreen`, pagera zdjęć i
-   23 sierpnia 2026 -- rozwój Navigation, CityDetailsScreen, ViewModel
-   10 sierpnia 2026 -- Material 3 UI, Coil, AsyncImage, HTTPS, obsługa
-   7 sierpnia 2026 -- ViewModel, StateFlow, collectAsState(),
-   Początek sierpnia 2026 -- `PlaceType`, `MoroccoDataSource`,
-   Koniec lipca 2026 -- model `Place`, listy zdjęć i opisów.
## Najważniejsze decyzje

-   `Place` przechowuje listę zdjęć i opisów.
-   Repository jest interfejsem.
-   `CityListItem` nie zna ViewModel.
-   Najpierw działanie, później wygląd.
-   `CityListItem` zgłasza kliknięcie przez `onClick(place)`.
-   Pierwsze zdjęcie jest reprezentacyjne na listach.
-   `firstOrNull()` zabezpiecza przed pustą listą.
-   Nie losujemy zdjęcia podczas recomposition.
-   Navigation przekazuje `placeId`, nie cały `Place`.
-   Miasto i konkretne miejsce mają osobne ekrany szczegółów.
-   Miejsca miasta są pobierane przez `getChildren(parentPlaceId)`.
-   `PlaceListItem` jest osobnym komponentem od `CityListItem`.
-   `placeImages` na ekranach szczegółów może zawierać `null`, aby
    określić strony bez zdjęcia.
-   Liczba zdjęć i opisów nie musi być taka sama.
-   Pierwsza strona pagera ma `index == 0` i służy do podstawowych
    informacji.
-   Kolejne strony łączą zdjęcie z odpowiednim opisem według indeksu
    strony.
-   CityDetails i PlaceDetails korzystają z tego samego wzorca
    prezentacji treści.

## CityListItem i obrazy

Karta ma `4.dp` elevation, `MaterialTheme.shapes.medium`, Row z
`fillMaxWidth()` i `16.dp` padding, zdjęcie 112 dp, Column z
`weight(1f)` i hierarchię Material 3.

``` text
placeName
↓ 8 dp
placeTranslate
↓ 4 dp
placeSnippet
```

`placeTranslate` jest kursywą.

### Coil

Dodano Coil 3 i obsługę obrazów sieciowych przez OkHttp.

### Internet

Potrzebne było:

``` xml
<uses-permission android:name="android.permission.INTERNET" />
```

Po dodaniu uprawnienia obrazy HTTPS zaczęły działać.

### Obsługa błędów

``` kotlin
error = painterResource(R.drawable.default_image)
fallback = painterResource(R.drawable.default_image)
```

Przetestowano poprawny URL, brak zdjęcia i celowo uszkodzony URL.

## Navigation i CityDetails

Po ukończeniu listy miast:

``` text
CityListItem
↓
CitiesScreen
↓
Navigation
↓
CityDetailsScreen
```

Route:

``` text
city_details/{cityId}
```

Do Navigation przekazywany jest `placeId`.

`CityDetailsScreen` otrzymuje `placeId`, tworzy ViewModel przez
`CityDetailsViewModelFactory` i obserwuje `uiState`.

### Factory

Ponieważ ViewModel ma:

``` kotlin
CityDetailsViewModel(
    private val placeId: Int
)
```

potrzebna była `ViewModelProvider.Factory`.

Factory sprawdza `modelClass` i tworzy `CityDetailsViewModel(placeId)`.

## CityDetailsUiState i children

Stan:

``` kotlin
data class CityDetailsUiState(
    val place: Place? = null,
    val children: List<Place> = emptyList()
)
```

ViewModel pobiera:

``` text
repository.getPlace(placeId)
repository.getChildren(placeId)
```

Dzięki temu ekran ma dane miasta oraz jego miejsc.

## CityDetailsScreen

Początkowy układ:

``` text
hero image
↓
placeName
↓
placeTranslate
↓
placeSnippet
↓
LazyRow miejsc
```

Następnie ekran został rozbudowany do systemu stron:

``` text
HorizontalPager
├── Page 0: informacje podstawowe + LazyRow
├── Page 1: description + opcjonalne zdjęcie
├── Page 2: description + opcjonalne zdjęcie
└── ...
```

### Dlaczego `List<String?>`

Wcześniej każda pozycja listy zdjęć była traktowana jako istniejący URL.
Przy różnej liczbie zdjęć i opisów pojawił się problem kontroli tego, na
której stronie zdjęcie ma być pokazane.

Rozwiązaniem jest:

``` kotlin
List<String?>
```

Dzięki temu DataSource może zawierać np.:

``` kotlin
listOf(
    "zdjecie1",
    null,
    "zdjecie3"
)
```

`null` oznacza świadomy brak zdjęcia na tej pozycji. Nie należy wtedy
pokazywać placeholdera.

### `createCityPages()` i `createPlacePages()`

Liczba stron:

``` kotlin
val pageCount = maxOf(
    images.size,
    descriptions.size
) + 1
```

Dodatkowa strona wynika z tego, że `index == 0` jest zarezerwowany na
informacje podstawowe. Dla `index > 0` opis pochodzi z
`descriptions[index - 1]`.

## PlaceDetailsScreen

`PlaceDetailsScreen` został doprowadzony do tego samego wzorca co
`CityDetailsScreen`.

``` text
PlaceListItem
↓
onClick(place)
↓
Navigation
↓
place_details/{placeId}
↓
PlaceDetailsScreen
↓
HorizontalPager
```

Dzięki temu również miejsce może mieć różną liczbę zdjęć i opisów oraz
puste pozycje zdjęciowe przez `null`.

## Pionowy scroll i collapsing

Każda karta pagera ma własny:

``` kotlin
val scrollState = rememberScrollState()
```

i używa go w:

``` kotlin
.verticalScroll(scrollState)
```

To ważne, ponieważ poziomy `HorizontalPager` steruje przechodzeniem
między stronami, natomiast `scrollState` odpowiada wyłącznie za pionowe
przewijanie aktualnej strony.

Zdjęcie hero ma maksymalnie `240.dp`. Jego wysokość jest zmniejszana
wraz ze scrollowaniem:

``` text
240 dp
↓ scroll
120 dp
↓ scroll
0 dp
```

Po osiągnięciu `0.dp` zdjęcie znika, a treść poniżej pozostaje na
ekranie.

### Dlaczego `LocalDensity.current`

`scrollState.value` jest wartością w pikselach, natomiast wysokość
layoutu jest podawana w `dp`. Dlatego do przeliczenia używany jest:

``` kotlin
val density = LocalDensity.current
```

oraz:

``` kotlin
with(density) {
    (imageMaxHeight.toPx() - scrollState.value)
        .coerceAtLeast(0f)
        .toDp()
}
```

To pozwala jawnie wykonywać konwersję między jednostkami używanymi przez
Compose.

## PageIndicator

Dodano wspólny komponent `PageIndicator`, który pokazuje liczbę stron i
aktualną stronę:

``` text
● ○ ○ ○
```

Komponent otrzymuje:

``` kotlin
pageCount: Int
currentPage: Int
modifier: Modifier
```

Na ekranie szczegółów jest umieszczany wewnątrz `Box` zdjęcia i
wyrównywany do `Alignment.BottomCenter`.

## HTML w opisach

Opisy w `strings.xml` były już zapisane z użyciem HTML, m.in. `<p>`,
`<h4>`, `<h5>` i `<b>`. Zamiast traktować je jak zwykły tekst, utworzono
komponent `HtmlText`.

Podstawą jest:

``` kotlin
Html.fromHtml(
    text,
    Html.FROM_HTML_MODE_LEGACY
)
```

Następnie odczytywane są spany Androida i tłumaczone na style Compose.

### StyleSpan

`StyleSpan` jest zamieniany na `SpanStyle`:

``` text
Typeface.BOLD
↓
FontWeight.Bold

Typeface.ITALIC
↓
FontStyle.Italic

Typeface.BOLD_ITALIC
↓
FontWeight.Bold + FontStyle.Italic
```

### RelativeSizeSpan

HTML-owe nagłówki generują `RelativeSizeSpan`. Jest on zamieniany na
`fontSize` w `SpanStyle`.

Dzięki temu nagłówki typu `<h4>` / `<h5>` mogą być większe od tekstu
podstawowego.

### Justowanie

`HtmlText` otrzymał parametr:

``` kotlin
textAlign: TextAlign = TextAlign.Justify
```

Dzięki temu ekran szczegółów może przekazać:

``` kotlin
textAlign = TextAlign.Justify
```

bez mieszania odpowiedzialności za wyrównanie tekstu z logiką konwersji
HTML.

## Najważniejszy postęp

Projekt przeszedł od prostego wyświetlania listy do świadomego
rozdzielania odpowiedzialności:

-   UI odpowiada za prezentację,
-   ViewModel za stan,
-   Repository za dane,
-   Navigation przekazuje identyfikatory,
-   komponenty listowe przekazują zdarzenia przez callbacki,
-   `HorizontalPager` odpowiada za poziomą nawigację między stronami,
-   `scrollState` odpowiada za pionowy scroll konkretnej strony,
-   `HtmlText` odpowiada za prezentację formatowanego HTML.

Ważne stało się także projektowanie danych pod zachowanie UI, np.
`List<String?>` pozwalające jawnie określić brak zdjęcia na konkretnej
stronie.

## Kolejne decyzje

-   dalsze dopracowanie UX ekranów szczegółów,
-   loading/error,
-   Weather,
-   Maps,
-   Search,
-   Favorites,
-   Room,
-   Hilt,
-   źródła, autorzy i licencje zdjęć.

## 11 listopada 2026 --- karta podglądu POI i animowane przejścia

### Markery i wybór POI

Kontynuowano prace nad mapą miasta w branchu `feature/kmp-maps`.
Wcześniejszy commit `c912485` wprowadził refaktoryzację komponentów
mapy, style markerów oraz markery POI miasta. Następnie w `e70ad01`
dodano obsługę zachowania pełnoekranowych map miasta i miejsca po
obrocie ekranu.

Stan wybranego POI został podniesiony do głównego `MoroccoApp` jako
`selectedPlaceId: Int?`. Ten sam stan i callback nullable są
przekazywane do mapy osadzonej oraz pełnoekranowej. Kliknięcie markera
wybiera miejsce, a nawigacja do szczegółów następuje dopiero po
naciśnięciu przycisku `Szczegóły`.

### `CityPlacePreviewCard`

Dodano komponent
`shared/src/commonMain/kotlin/com/razegon/shared/ui/components/map/CityPlacePreviewCard.kt`.
Karta wyświetla zdjęcie, nazwę, typ oraz snippet/opis wybranego miejsca.
Obrazy są pobierane przez istniejący Wikimedia `ImageLoader`, z
wykorzystaniem URL miniatury lub pełnego obrazu i fallbackiem do
`placeImages`. Przycisk `Szczegóły` korzysta z istniejącego callbacku
nawigacyjnego.

Komponent został podłączony do `CityMapSection`, używanego zarówno
przez mapę osadzoną w `City Details`, jak i ekran pełnoekranowy.
Kliknięcie kolejnego markera zmienia dane karty. Wprowadzono również
obsługę czyszczenia wyboru po kliknięciu pustego obszaru mapy.

### Animacja

Pierwsza wersja animowała widoczność karty. Następnie zastosowano
`AnimatedContent` z `contentKey` opartym na `placeId`, dzięki czemu
przejście jest uruchamiane również przy zmianie wybranego markera.
Wykorzystano połączenie `fadeIn` / `fadeOut` oraz
`slideInVertically` / `slideOutVertically`.

Użytkownik potwierdził, że animacja działa po tej zmianie.

### Zmiany i commity

``` text
90fa2e8 feat(map): add animated POI preview card
0bc8af3 fix(ui): expand details pager on description pages
e70ad01 fix(map): preserve fullscreen city and place maps on rotation
c912485 Refactor map components and add city POI markers
cf81d92 Implement fullscreen city and place maps
```

Commit `90fa2e8` obejmuje 7 plików: integrację Android entry point,
ekrany City Details i mapy pełnoekranowej, root `MoroccoApp`,
`CityDetailsContent`, `CityMapSection` oraz nowy komponent karty.
Przekazany log pokazuje `HEAD -> feature/kmp-maps`; nie potwierdza
jeszcze pushu tego commita na origin.


## 7 listopada 2026 --- MapLibre Compose, pełnoekranowa mapa i GPS

### Przeniesienie map do wspólnego modułu

Rozpoczęto implementację map w ramach architektury KMP.
`PlaceMapSection.kt` przeniesiono do:

``` text
shared/src/commonMain/kotlin/com/razegon/shared/ui/screens/map/
```

Zaktualizowano package oraz importy. Dodano `FullScreenMap.kt` i
podłączono pełnoekranową mapę w `MoroccoApp`. Trasa mapy przekazuje
`placeId`, dzięki czemu ekran pełnoekranowy otrzymuje kontekst
konkretnego miejsca bez przekazywania całego obiektu `Place`.

### `MapArea` zamiast flagi `showMapButton`

W modelu `Place` zastąpiono `showMapButton` opcjonalnym `mapArea`.
Zmiana została przeprowadzona przez kolejne warstwy:

``` text
JSON
↓
PlaceDto / MapAreaDto
↓
PlaceMapper
↓
Place / MapArea
↓
PlaceDetails UI / mapa
```

`MapArea` przechowuje: - południową i północną granicę obszaru (`south`,
`north`); - zachodnią i wschodnią granicę (`west`, `east`); - minimalny
i maksymalny zoom (`minZoom`, `maxZoom`).

Wspólny model nie zależy od klas MapLibre. `MapAreaDto` odwzorowuje
strukturę JSON, a mapper tworzy model domenowy. W danych JSON usunięto
wcześniejsze pola `showMapButton`.

### Ograniczenia kamery i konfiguracja mapy

`PlaceMapSection` korzysta z konfiguracji MapLibre oraz ograniczeń
kamery wynikających z `MapArea`. Użytkownik może poruszać się w obrębie
zdefiniowanego obszaru, a poziom przybliżenia jest ograniczany
wartościami modelu. Dodano również szczególną konfigurację minimalnego
zoomu dla wybranego przypadku Cieśniny Gibraltarskiej.

W konfiguracji stylu mapy zmieniono adres stylu z `liberty` na `bright`.
Do zależności Android `shared` dodano moduł
`maplibre-compose-location-gms`.

### Lokalizacja użytkownika

Dodano wspólny zestaw elementów stanu i logiki lokalizacji: -
`LocationMode`; - `LocationPermissionStatus`; - `UserLocationState`; -
`LocationViewModel`; - `MapLocationButton`; - `AppSettings` z
implementacjami Android/iOS.

Kod wspólny przechowuje stan i kontrakty, a wywołania platformowych
ustawień są dostarczane przez implementacje w `androidMain` i `iosMain`.

`MapLocationButton` prezentuje akcję włączenia lokalizacji. Jeżeli
uprawnienie można jeszcze uzyskać, wywołuje callback żądania
uprawnienia. Jeżeli użytkownik musi zmienić ustawienia aplikacji,
komponent prezentuje Snackbar z akcją otwarcia ustawień. Samo otwarcie
ustawień i reakcja na powrót są obsługiwane przez ekran nadrzędny.

Na mapie dodano warstwę lokalizacji użytkownika MapLibre. Build
zakończył się powodzeniem, a przepływ GPS został sprawdzony na dwóch
urządzeniach Android. Użytkownik potwierdził, że działa.

### Zmiany danych geograficznych

W plikach `ma_cities.json`, `ma_monuments.json` i `ma_nature.json`
usunięto pola `showMapButton`. Uzupełniono lub skorygowano współrzędne i
zoomy wybranych obiektów. Dla części miejsc dodano konfigurację
`mapArea` lub dane potrzebne do prawidłowego ustawienia kamery.

W `ma_monuments.json` pozostawiono tymczasowy punkt GPS w Warszawie:

``` text
id: gps_test_point_warsaw
placeId: 99001
```

Punkt służy do dalszych testów lokalizacji i nie jest docelowym obiektem
katalogu Maroka. Zostanie usunięty po zakończeniu testów.

### Testy i zakres potwierdzenia

Potwierdzone: - build projektu po zmianach; - uruchomienie aplikacji na
dwóch urządzeniach Android; - działanie podstawowego przepływu GPS; -
nawigacja do pełnoekranowej mapy z `placeId`; - ograniczenia kamery
oparte na `MapArea`.

Do osobnej weryfikacji pozostaje iOS. Obecność `AppSettings.ios.kt` i
kodu w `iosMain` oznacza przygotowanie implementacji platformowej, ale
nie zastępuje builda, uruchomienia i testów na iOS.

Nie uznajemy jeszcze za ukończone map offline, POI, filtrowania markerów
ani pełnego trybu śledzenia ruchu użytkownika.
## 5 listopada 2026 --- zakończenie głównego etapu migracji KMP

### Przeniesienie nawigacji i repozytoriów wyników

W ramach commita `b8db742` przeniesiono dalszą część nawigacji oraz
repozytoria wyników do modułu `shared`.

``` text
b8db742 Move app navigation and result repositories to shared
```

### Wspólne UI i ViewModele

W ramach commita `67248a5` zakończono kolejny etap przenoszenia
wspólnych ekranów Compose i ViewModeli do `shared`.

``` text
67248a5 Complete shared UI and ViewModel migration
```

Wspólny moduł zawiera obecnie znacznie większą część przepływu
aplikacji: UI, ViewModele, nawigację, repozytoria oraz logikę danych.
Androidowy moduł `app` nadal pełni rolę platformowej warstwy
uruchomieniowej i integracyjnej.

### AppContainer i składanie zależności

Dodano `AppContainer` w `shared`. Kontener tworzy współdzielone
repozytoria, korzystając z zależności przekazanych z platformy, m.in.
`AppDatabase` oraz `HttpClientEngine`.

Istotna zasada: wspólny kontener może składać zależności wspólne, ale
tworzenie obiektów wymagających Android SDK lub konkretnej implementacji
platformowej pozostaje po stronie platformy.

### Integracja z Git

Etap został scalony do `main` przez fast-forward i wypchnięty na GitHub.

``` text
main
  ├── b8db742 Move app navigation and result repositories to shared
  └── 67248a5 Complete shared UI and ViewModel migration
```

Po wykonaniu:

``` bash
git push origin main
git status
git log --oneline --graph --decorate -8
```

potwierdzono: - `main` i `origin/main` wskazują na `67248a5`; -
`feature/kmp-navigation` również wskazuje na `67248a5`; - working tree
jest czysty; - lokalny `main` jest zsynchronizowany z `origin/main`.

### Ocena etapu

Główna część migracji istniejącej logiki, UI i ViewModeli do wspólnego
modułu jest wykonana. Nie należy jednak utożsamiać tego z potwierdzoną
gotowością iOS: build i uruchomienie na iOS wymagają środowiska Apple
oraz osobnej weryfikacji.

Pozostają audyt zależności i porządki po migracji, w tym sprawdzenie,
czy można usunąć: - `AndroidJsonResourceReader`; - stary Androidowy
`QuizQuestionDataSource`; - nieużywaną rejestrację Android assets.

Nie usuwać tych elementów bez sprawdzenia wszystkich referencji i
poprawnego builda.

------------------------------------------------------------------------

## Następny etap --- mapy zaprojektowane od początku jako KMP

Przed rozpoczęciem implementacji map zaktualizowano zakres funkcjonalny.

### Etap 1 --- mapa w Place Details

Pierwsza karta `Place Details` ma prezentować mapę z granicami danego
miejsca. Granice powinny być dostarczane jako geometria GeoJSON. Należy
sprawdzić, dla których obiektów dane granic są rzeczywiście dostępne;
nie zakładać, że każde miejsce ma polygon.

### Etap 2 --- mapa miasta w City Details

W `City Details` planowany jest przełącznik pomiędzy obecnym poziomym
`LazyRow` kart miejsc a mapą miasta. Mapa będzie pokazywać markery
miejsc należących do miasta.

Marker ma udostępniać tytuł i krótki snippet (lub sam tytuł). Wybranie
miejsca powinno prowadzić do jego istniejącego ekranu `Place Details`, z
użyciem identyfikatora miejsca, a nie przekazywania całego obiektu przez
nawigację.

### Kierunek technologiczny

MapLibre Compose jest kandydatem do prototypu, ponieważ jest
rozwiązaniem rozwijanym dla Compose Multiplatform. Przed uznaniem go za
docelową zależność należy sprawdzić aktualne API i status obu platform,
zgodność z używanymi wersjami Kotlin/Compose, obsługę
GeoJSON/polygonów/markerów oraz ograniczenia trybu offline.

Implementacja ma od początku zachować podział: - wspólne modele
geograficzne i stan w `shared`; - wspólny UI i zachowanie tam, gdzie
pozwala na to API KMP; - platformowe szczegóły renderowania odizolowane
od logiki domenowej.

## Na tym etapie mapy są planem --- nie zostały jeszcze zaimplementowane ani zweryfikowane na iOS.
## 3 listopada 2026 --- `feature/kmp-ui-migration`

### Definicje tras w `shared`

Przeniesiono `Screen.kt` do
`shared/src/commonMain/kotlin/com/razegon/shared/navigation/Screen.kt`.
Definicje tras nawigacyjnych znajdują się teraz w `commonMain`, a więc
mogą być współdzielone przez platformy.

Usunięto pusty placeholder
`shared/src/commonMain/kotlin/com/razegon/shared/MoroccoApp.kt`. Samo
przeniesienie `Screen.kt` nie oznacza jeszcze przeniesienia całego
kontrolera nawigacji ani wszystkich ekranów do wspólnego modułu.

Commit: `cbdbb36 Move navigation routes to shared module`.

### Poprawki Android UI

Wprowadzono poprawki obsługi edge-to-edge w `MainActivity.kt` oraz w
powiązanych elementach UI: `CitiesScreen.kt`, `PlacesScreen.kt` i
`DetailsPager.kt`.

Commit: `3a48cf1 Improve Android edge-to-edge UI handling`.

### Brakujące `imageInfo` w odpowiedzi Wikimedia

Pole `imageInfo` w `WikimediaResponse.kt` otrzymało domyślną wartość
`emptyList()`. Dzięki temu brak pola w odpowiedzi API jest obsługiwany
jako pusta lista, zamiast wymagać obecności wartości.

Commit: `4801d34 Handle missing Wikimedia image info`.

### Network Security Config i test na Huawei Android 7

Dodano wskazanie konfiguracji `@xml/network_security_config` w
`AndroidManifest.xml` oraz plik konfiguracji z bazowym zaufaniem do
certyfikatów systemowych i certyfikatów CA zainstalowanych przez
użytkownika.

Podczas testów na tablecie Huawei z Androidem 7 zawężona konfiguracja,
która dopuszczała certyfikaty użytkownika tylko dla hostów Wikimedia,
powodowała brak części zdjęć (wyświetlał się obraz zastępczy). Po
przywróceniu globalnego `base-config` z `src="system"` i `src="user"`
wszystkie zdjęcia ponownie się wyświetlały.

**Ostrzeżenie:** globalne `src="user"` rozszerza zaufanie TLS aplikacji
na CA zainstalowane przez użytkownika. To świadomy kompromis
kompatybilności, a nie ograniczenie zaufania wyłącznie do Wikimedia.
Konfiguracja dotyczy Androida; nie ustawia polityki TLS dla iOS.

Commit:
`b90c59e Add Android network security config for user certificates`.

### Stan Git

## Cztery powyższe commity zostały wypchnięte na `origin/feature/kmp-ui-migration`. Branch śledzi zdalny odpowiednik. Następnym krokiem po aktualizacji dokumentacji jest sprawdzenie synchronizacji z `main` i dopiero potem uzgodnienie sposobu integracji.
## 2 listopada 2026 --- miniaturki Wikimedia i poprawa współbieżności

### Miniaturki zamiast pobierania pełnych plików

Rozszerzono `WikimediaImage` o nullable pola `thumbnailUrl`,
`thumbnailWidth` i `thumbnailHeight`. Pola zostały dodane również do
`WikimediaResponse` / DTO, `WikimediaEntity` oraz `WikimediaMapper`,
dzięki czemu informacja o miniaturze przechodzi przez API, model
domenowy i Room.

`KtorWikimediaDataSource` wysyła `iiurlwidth=1200`. API może zwrócić
najbliższy dostępny wariant, np. plik o szerokości 1280 px. Nie należy
zakładać, że zwrócona szerokość będzie dokładnie równa wartości
parametru.

Na ekranach `PlacesScreen`, `CitiesScreen`, `CityDetailsScreen` i w
`DetailsPager` preferowany jest `thumbnailUrl`, a gdy go nie ma ---
oryginalny `url`. W listach zachowany jest również fallback do lokalnego
`placeImages`, jeśli metadane Wikimedia nie są jeszcze dostępne.
`DetailsPage` przechowuje `pageId`, aby `DetailsPager` mógł odszukać
metadane właściwego zdjęcia i wyświetlić atrybucję.

### Diagnostyka cache

Sprawdzono kolejność działania `WikimediaRepositoryImpl`:

``` text
WikimediaCache (pamięć)
        ↓ brak
WikimediaPersistentCache (Room)
        ↓ brak
WikimediaDataSource (API)
```

Logi z urządzenia pokazały `ROOM HIT` przy odczycie z bazy oraz
`MEMORY HIT` przy kolejnych odczytach. Przy ponownym wejściu na Places
metadane były dostępne w cache i nie wymagały ponownego pobierania z
API.

### Problem z równoległą aktualizacją mapy

Podczas testów lista około 50 miejsc wyświetlała za każdym razem inną
liczbę brakujących obrazów. Metadane były dostępne w Room, a mimo to
część obrazów nie trafiała stabilnie do stanu ViewModelu.

W `WikimediaViewModel` zmieniono zapis:

``` kotlin
_images.value += (pageId to image)
```

na atomową aktualizację:

``` kotlin
_images.update { current ->
    current + (pageId to image)
}
```

Powodem jest możliwość równoległego zakończenia kilku korutyn. Operacja
`_images.value += ...` jest logicznie sekwencją odczytu, modyfikacji i
zapisu. Dwie korutyny mogą odczytać ten sam stary stan i nadpisać sobie
nawzajem wynik. `update` chroni aktualizację przed takim utraceniem
zmian.

Wartość diagnostyczna `total` w logach pokazała, że mapa otrzymywała
ponad 50 wpisów. Po zmianie na `update` wszystkie obrazy wyświetlały się
w kolejnych próbach: po pierwszym wejściu, po powrocie z Home oraz po
ponownej instalacji.

### Weryfikacja etapu

-   `:shared:testAndroidHostTest` --- `BUILD SUCCESSFUL`.
-   `:app:assembleDevDebug` --- `BUILD SUCCESSFUL`.
-   Testy ręczne na urządzeniu --- miniaturki wyświetlały się poprawnie.
-   Cache Room i cache pamięciowy potwierdzone logami.

Wniosek: obserwowany problem był zgodny z race condition podczas
aktualizacji wspólnej mapy wyników. Atomowe `StateFlow.update`
rozwiązało problem w przeprowadzonych testach. Diagnostyczne logi użyte
podczas analizy są tymczasowe i powinny zostać usunięte przy późniejszym
porządkowaniu ekranów oraz warstwy danych.

------------------------------------------------------------------------
## 4 października 2026 -- KMP: JSON DataSource

Po migracji modelu rozpoczęto zastępowanie hardcoded `MoroccoDataSource`
źródłem JSON.

### DTO

W `shared/commonMain` utworzono DTO:

``` text
PlaceDto
├── PlaceDtoData
├── PlaceContentDto
├── PlaceFallbackDto
└── WikimediaImageRefDto
```

DTO służą wyłącznie do deserializacji JSON i nie są używane jako model
domenowy UI.

### Mapper

Utworzono `PlaceMapper`, który zamienia:

``` text
PlaceDto
↓
PlaceData
```

Dzięki temu domena pozostaje niezależna od szczegółów formatu JSON.

### JsonResourceReader

Ponieważ `commonMain` nie powinien korzystać bezpośrednio z Androidowego
`Context`, utworzono abstrakcję:

``` kotlin
interface JsonResourceReader {
    fun readText(path: String): String
}
```

Androidowa implementacja korzysta z `context.assets.open(path)`.

Schemat:

``` text
commonMain
    ↓
JsonResourceReader
    ↑
AndroidJsonResourceReader
    ↓
Android Context / assets
```

### JSON

Pierwszy plik:

``` text
shared/src/androidMain/assets/morocco.json
```

zawiera obecnie jeden rekord -- Marrakesz.

Na czas testu opis został celowo ustawiony na:

``` json
"descriptions": ["TEST"]
```

Dzięki temu można jednoznacznie sprawdzić, czy aplikacja rzeczywiście
korzysta z JSON, a nie ze starego `MoroccoDataSource`.

### Problem z Android assets

Pierwsza próba odczytu kończyła się:

``` text
java.io.FileNotFoundException: morocco.json
```

Problem nie wynikał z samego parsera JSON. Androidowy asset nie był
dostępny w testowym APK.

Po włączeniu:

``` kotlin
androidResources {
    enable = true
}
```

i ponownym Sync test zaczął poprawnie widzieć asset.

`JsonPlaceDataSourceTest` zakończył się sukcesem na fizycznym
urządzeniu.

### Weryfikacja end-to-end

Potwierdzono:

``` text
morocco.json
↓
AndroidJsonResourceReader
↓
JsonPlaceDataSource
↓
PlaceDto
↓
PlaceMapper
↓
PlaceData
↓
PlacesRepository
↓
ViewModel
↓
Compose UI
```

W aplikacji wyświetlił się Marrakesz, dane Wikimedia i Wikidata oraz
testowy opis `TEST`.

### Dependency injection

Podczas podłączania nowego DataSource pojawiła się potrzeba
przekazywania `PlacesRepository` do ViewModeli przez konstruktor.

Zamiast:

``` kotlin
PlacesRepositoryImpl()
```

bezpośrednio wewnątrz ViewModelu stosujemy:

``` kotlin
class PlacesViewModel(
    private val repository: PlacesRepository
) : ViewModel()
```

Na tym etapie jest to ręczne DI realizowane przez factory.

### Wnioski z etapu

Migracja Compose + Android do KMP nie polega wyłącznie na przenoszeniu
plików do `commonMain`. Trzeba rozdzielać odpowiedzialności platformowe
od wspólnej logiki.

W tym przypadku:

``` text
commonMain
├── JSON parsing
├── DTO
├── mapper
├── domain
└── repository logic

androidMain
└── dostęp do Android assets
```

To jest jeden z pierwszych praktycznych przykładów rozdzielenia
odpowiedzialności między `commonMain` i kod platformowy w tym projekcie.

### Stan po etapie

-   Build: OK
-   test `JsonPlaceDataSourceTest`: OK
-   aplikacja: OK
-   Marrakesz ładowany z JSON
-   Wikimedia: OK
-   Wikidata: OK
-   `TEST` z JSON: OK

## Kolejny krok to nie rozszerzanie JSON na 40 miejsc, lecz najpierw uporządkowanie ręcznego DI i scentralizowanie tworzenia `PlacesRepository`.

## Stan przed finalnym pushem --- commit `95fcc35`

Poniższy zapis porządkuje wynik migracji KMP, który ma trafić na `main`.
Wcześniejsze wpisy z 4 października opisują kolejne etapy prac; nie
należy traktować ich ówczesnych planów jako aktualnej listy zadań.

### Dane miejsc w JSON

Źródło danych zostało przeniesione z hardkodowanej listy do
`JsonPlaceDataSource` w `shared/commonMain`. Dane są rozdzielone na trzy
pliki zasobów Androida: `ma_cities.json`, `ma_monuments.json` i
`ma_nature.json`.

Współdzielone DTO są deserializowane przez Kotlin Serialization, a
`PlaceMapper` mapuje je do `PlaceData`. Dzięki temu kod repozytorium i
domeny nie musi znać struktury JSON ani odwoływać się do zasobów
Androida.

### Model `PlaceData`

Dane strukturalne miejsca (`Place`) są oddzielone od tekstów
(`PlaceContent`), a `PlaceData` łączy obie części. To usuwa zależność
modelu domenowego od identyfikatorów `R.string` i pozwala przekazywać
teksty jako zwykłe wartości.

### Repozytoria i zależności

-   `PlacesRepositoryImpl` korzysta z `JsonPlaceDataSource`.
-   Implementacje repozytoriów Wikimedia i Wikidata znajdują się w
    module `shared`.
-   Adaptery Retrofit, integracja z Room i konkretne cache Androida
    pozostają w `app` i są przekazywane do współdzielonych repozytoriów.
-   Tworzenie zależności jest skupione w `AppContainer`; jest to ręczne
    DI, bez Hilt.

### Zakres UI

Migracja logiki domenowej i repozytoriów nie oznacza migracji ekranów. W
bazowym stanie `95fcc35` interfejs Compose i nawigacja Androida
pozostają w `app`. Dokumentacja nie przypisuje temu stanowi ekranów
Compose Multiplatform ani zmian UI z późniejszych commitów `2ba5e36` i
`c60215d`.

### Weryfikacja

Użytkownik potwierdził, że aplikacja uruchamia się i wyświetla wszystkie
miejsca Maroka. Jest to potwierdzenie działania aplikacji na urządzeniu,
a nie deklaracja pełnego pokrycia testami ani gotowości platformy iOS.

Przed push warto osobno uruchomić testy modułu `shared` i sprawdzić, czy
asercje testów źródła JSON odpowiadają aktualnemu zestawowi danych.

------------------------------------------------------------------------
## 4 października 2026 -- KMP: migracja Place → PlaceData

Po wcześniejszym przygotowaniu modułu `shared` rozpoczęto migrację
właściwego modelu domenowego do Kotlin Multiplatform.

### Rozdzielenie modelu

Dotychczasowy `Place` zawierał również elementy zależne od Androida,
m.in. identyfikatory `R.string`. Model został rozdzielony na:

``` text
Place
├── dane strukturalne miejsca
└── dane niezależne od Androida

PlaceContent
├── name
├── translation
├── snippet
├── weather
├── openingHours
├── descriptions
└── fallback

PlaceData
├── place: Place
└── content: PlaceContent
```

W `shared` znajdują się obecnie `Place`, `PlaceData`, `PlaceContent`,
`PlaceFallback`, `PlaceType` oraz `WikimediaImageRef`.

### Przepływ PlaceData

Podjęto świadomą decyzję, aby nie mapować danych z powrotem do starego
`Place`. Zmigrowane warstwy korzystają bezpośrednio z `PlaceData`:

``` text
DataSource
    ↓
List<PlaceData>
    ↓
Repository
    ↓
ViewModel
    ↓
UiState
    ↓
Compose UI
```

Dostosowano m.in. `PlacesRepository`, `PlacesRepositoryImpl`,
`PlacesViewModel`, `PlacesUiState`, `CitiesViewModel`, `CitiesUiState`
oraz `CityDetailsUiState`.

### Migracja UI

`CitiesScreen`, `CityListItem` i `CityDetailsScreen` zostały dostosowane
do nowego modelu. W szczegółach `createPages()` również został zmieniony
tak, aby opisy były `String`, a nie `Int` reprezentujący `R.string`.

Podczas migracji pojawiły się oczekiwane błędy typów, np. `List<String>`
kontra `List<Int>`. Były one pozostałościami starego modelu i zostały
naprawione w miejscach korzystających z opisów.

### Stan po zmianach

Po zakończeniu migracji wykonano Build i uruchomiono aplikację.
Wszystkie sprawdzane ekrany działają poprawnie. Git status jest czysty
po wykonaniu checkpointu.

### Ważna decyzja dotycząca treści

`PlaceContent` używa obecnie zwykłych `String`. Jest to rozwiązanie
przejściowe potrzebne do sprawdzenia architektury. Nie jest to jeszcze
finalny system lokalizacji.

Następny etap to migracja obecnego `MoroccoDataSource` do danych
niezależnych od Androida, docelowo z wykorzystaniem JSON. Dopiero wtedy
zostanie ustalony finalny format treści, lokalizacji i akapitów.
## 3 października 2026 -- implementacja Arcade Mode

Po zakończeniu klasycznego Quizu rozpoczęto osobny etap `Arcade Mode`.
Arcade został zbudowany jako oddzielny tryb gry, ale korzysta z tej
samej puli pytań i istniejącego `QuizRepository`.

### Zasady Arcade

Ustalono i zaimplementowano następujące zasady:

``` text
pula: wszystkie 50 pytań
czas początkowy: 45 s
poprawna odpowiedź: +5 s i +1 punkt
błędna odpowiedź: -5 s
koniec gry: 0 s
wynik: liczba poprawnych odpowiedzi
```

Pytania są losowane bez powtórzeń w obrębie jednej rozgrywki.
`ArcadeGameState.usedQuestionIds` przechowuje identyfikatory już
wykorzystanych pytań.

### Oddzielny ViewModel i stan gry

Dla Arcade utworzono osobny `ArcadeViewModel` oraz `ArcadeGameState`.
Dzięki temu timer, licznik czasu i reguły Arcade nie są mieszane z
logiką klasycznego quizu.

Stan obejmuje m.in. aktualne pytanie, wybraną odpowiedź, wynik,
pozostały czas, użyte pytania i `isGameOver`.

### Timer i odpowiedzi

Timer jest zarządzany przez `ArcadeViewModel`. Poprawna odpowiedź
zwiększa czas o 5 sekund i wynik o 1, a błędna zmniejsza czas o 5
sekund. Osiągnięcie zera kończy grę.

Po udzieleniu odpowiedzi wybór jest blokowany, a kolejne pytanie jest
dostępne dopiero po przejściu dalej.

### Wyniki Arcade i Room

Ponieważ wynik Arcade ma inny model niż wynik klasycznego quizu,
utworzono osobny zestaw klas:

``` text
ArcadeResult
ArcadeResultEntity
ArcadeResultDao
ArcadeResultMapper
ArcadeResultRepository
ArcadeResultRepositoryImpl
ArcadeResultViewModel
ArcadeResultViewModelFactory
```

Ranking Arcade jest przechowywany w osobnej tabeli `ArcadeResultEntity`.
Wyniki są sortowane po `score DESC`, a następnie `date ASC`.

### Migracja Room

Dodanie tabeli Arcade wymagało migracji bazy z wersji 1 do 2
(`MIGRATION_1_2`). Migracja tworzy tabelę `ArcadeResultEntity` i
zachowuje istniejące dane.

### Zapis wyniku

Wynik jest zapisywany dopiero po zakończeniu gry. Nick ma maksymalnie 15
znaków i nie może być pusty po `trim()`. Po zapisaniu wynik jest
blokowany przed kolejnym zapisem w tej samej rozgrywce.

Po poprawnym zapisie pojawiają się przyciski `TOP 10 ARCADE` i
`MENU QUIZU`.

### Wyjście z gry

`ArcadeScreen` otrzymał mały przycisk `X` w prawym górnym rogu oraz
`AlertDialog`, analogicznie do klasycznego quizu. Potwierdzone wyjście
resetuje bieżącą rozgrywkę i nie zapisuje jej do rankingu.

### Navigation

Uruchomienie Arcade wykonuje `arcadeViewModel.startGame()` przed
nawigacją do `ArcadeScreen`. Nie uruchamiamy `startGame()` automatycznie
w samym route ekranu. Dzięki temu przejście z `ArcadeScreen` do
`ArcadeRankingScreen` i powrót nie resetuje trwającej rozgrywki.

### Testy i poprawki

Podczas implementacji wykonano Build po kolejnych zmianach oraz testy
manualne. Sprawdzono zapis wyniku, ochronę przed podwójnym zapisem,
ranking Arcade oraz nawigację między grą, rankingiem i menu quizu.

Jednym z ważnych błędów było wcześniejsze uruchamianie `startGame()`
przy wejściu na route Arcade. Powodowało to rozpoczęcie nowej gry po
powrocie z rankingu. Przeniesienie startu gry do akcji `onArcadeClick`
usunęło ten problem.
## 14 września 2026 -- zakończenie etapu Quiz i przygotowanie Arcade

Dzisiejszy etap domknął pierwszą pełną wersję quizu i przygotował
projekt pod kolejny tryb gry.

### Dane quizu

Pytania zostały przeniesione z kodu Kotlin do:

``` text
app/src/main/assets/quiz/questions.json
```

Baza zawiera 50 pytań rozłożonych po 10 na każdy poziom trudności:
`VERY_EASY`, `EASY`, `MEDIUM`, `HARD` i `VERY_HARD`.

Dodano warstwę danych:

``` text
QuizQuestionDataSource
QuizQuestionDto
QuizQuestionMapper
```

Dzięki temu `QuizRepositoryImpl` nie zawiera już listy pytań, tylko
korzysta ze źródła danych JSON.

### Wybór trudności

Dodano `QuizDifficulty` do warstwy domenowej oraz osobny
`QuizDifficultyScreen`. Wybrany poziom trafia do
`QuizViewModel.startQuiz(difficulty)` i jest zachowywany razem z
wynikiem.

### Ranking

`QuizResult` został rozszerzony o `difficulty`. TOP 10 wyświetla teraz
poziom obok wyniku. Ranking nadal priorytetowo traktuje liczbę
poprawnych odpowiedzi; poziom trudności jest informacją, a nie
mnożnikiem punktów.

### Przerwanie rozgrywki

Dodano możliwość wyjścia z quizu podczas pytań. Zamiast dużego przycisku
zastosowano mały `X` w prawym górnym rogu. Wyjście wymaga potwierdzenia.
Potwierdzone wyjście resetuje stan bieżącej rozgrywki i nie zapisuje
wyniku.

### UI / Theme

Rozpoczęto spójny redesign Material 3 dla całej aplikacji: - własna
paleta Light/Dark, - wyłączenie dynamic colors, - wspólne `Shapes`, -
rozszerzona typografia, - odświeżony `QuizStartScreen`, - odświeżony
`QuizDifficultyScreen`, - mały przycisk `X` zamiast pełnoszerokiego
przycisku wyjścia.

Każda logiczna zmiana była kończona Buildem i testem działania.

### Git

Etap `feature/quiz` został zamknięty po testach i scalony do `main`
przez `Fast-forward`. `main` został wypchnięty do GitHub.

### Następny etap -- Arcade Mode

Ustalono wstępne zasady:

``` text
pula: wszystkie pytania
czas startowy: 30 s
poprawna odpowiedź: +5 s
błędna odpowiedź: -3 s
koniec: 0 s
```

W jednej rozgrywce pytanie nie powinno pojawić się drugi raz. Szczegóły
wyniku i porównywania Arcade z klasycznym rankingiem pozostają do
zaprojektowania przed implementacją.
## 14 września 2026 -- Domknięcie Quiz MVP i przygotowanie Arcade

### Quiz

-   rozszerzono quiz do 50 pytań,
-   utworzono 5 poziomów trudności,
-   pytania przeniesiono z hardkodowanej listy do `questions.json`,
-   dodano `QuizQuestionDto`, `QuizQuestionMapper` i
    `QuizQuestionDataSource`,
-   dodano ekran wyboru trudności,
-   dodano ekran startowy quizu,
-   dodano TOP 10 w Room,
-   wynik zawiera informację o poziomie trudności,
-   dodano możliwość przerwania quizu z potwierdzeniem,
-   przerwanie quizu resetuje stan bieżącej rozgrywki.

### UI / Theme

-   dodano własną paletę Light/Dark,
-   wyłączono dynamic colors,
-   dodano wspólne `Shapes`,
-   rozszerzono typografię Material 3,
-   poprawiono wygląd ekranów startowych quizu,
-   przycisk wyjścia zmieniono na mały `X` w prawym górnym rogu.

### Git

`feature/quiz` został przetestowany i scalony do `main` przez
`Fast-forward`. Zaktualizowany `main` został wypchnięty do GitHub.

### Następny etap

Nowy branch będzie przeznaczony na `Arcade Mode`.
## 2--3 września 2026 -- Git, Room i rozpoczęcie Quizu

### Git i GitHub

Projekt został podłączony do Git i GitHub. Utworzono branch
`feature/room`, na którym wykonano trzy logiczne commity:

``` text
chore: configure Room and KSP
feat: add persistent Wikidata cache
feat: add persistent Wikimedia cache
```

Po testach offline branch `feature/room` został scalony do `main` metodą
`Fast-forward`.

Do kontroli historii i zmian wykorzystano:

``` bash
git status
git log --oneline --graph --decorate --all
git diff --stat main..feature/room
git diff --name-status main..feature/room
git merge feature/room
git push origin main
```

### Room -- persistent cache

Do projektu wdrożono Room 3 + KSP. Dane Wikidata i metadane Wikimedia
otrzymały warstwę trwałego storage'u.

Powstały encje, DAO, mappery oraz wspólna `AppDatabase`. Repository
korzysta teraz z kolejności:

``` text
MemoryCache → Room → API
```

Po sukcesie API dane są zapisywane do Room i MemoryCache.

Wikimedia obrazy mają dodatkowo cache plików Coil.

Przeprowadzono test po zakończeniu procesu aplikacji i ponownym
uruchomieniu bez internetu. Room zwracał zapisane dane, a zdjęcia były
dostępne offline.

### Rozpoczęcie Quizu

Utworzono branch `feature/quiz`.

Pierwsza wersja quizu została zbudowana etapami:

1.  `QuizQuestion`
2.  `QuizRepository`
3.  `QuizRepositoryImpl`
4.  `QuizViewModel`
5.  `QuizViewModelFactory`
6.  `QuizScreen`
7.  Navigation
8.  przycisk Quiz na `HomeScreen`

Aktualnie quiz ma 10 pytań, 4 odpowiedzi na pytanie i jedną poprawną
odpowiedź.

Mechanizm odpowiedzi:

``` text
kliknięcie odpowiedzi
        ↓
sprawdzenie poprawności
        ↓
poprawna → zielona
błędna → czerwona
poprawna odpowiedź → zielona
        ↓
blokada dalszego wyboru
        ↓
NASTĘPNE / PODSUMOWANIE
```

Przetestowano przejście przez wszystkie 10 pytań.

### Następny etap

Następnym krokiem jest ekran podsumowania, a następnie zapis wyniku
gracza w Room i ranking TOP 10/20.
## 31 sierpnia -- 1 września 2026 -- Wikidata, cache i stabilizacja pobierania

### Live data z Wikidata dla miast

Rozpoczęto integrację z Wikidata jako źródłem dynamicznych danych o
miastach. Do modelu `Place` dodano `wikidataId`, dzięki czemu każdy
obiekt może wskazywać odpowiadającą mu encję Wikidata.

Utworzono: - `WikidataApi.kt`, - `WikidataRetrofit.kt`, -
`WikidataRepository` oraz `WikidataRepositoryImpl`, - `WikidataInfo`, -
`WikidataTime`.

Dla City pobierane są obecnie cztery dane: - populacja (`P1082`), -
powierzchnia (`P2046`) normalizowana do km², - wysokość nad poziomem
morza (`P2044`) normalizowana do metrów, - początek istnienia (`P571`)
jako `WikidataTime`, a nie tylko pojedynczy rok.

`WikidataTime` przechowuje `year`, `precision` oraz `raw`, ponieważ
wartości historyczne nie zawsze powinny być prezentowane jako prosty
„rok założenia".

### Walidacja danych City

Uzupełniono `wikidataId` dla wszystkich 17 miast. Test kompletności
wykazał: - population: 16/17, - area: 10/17, - elevation: 15/17, -
inception: 7/17.

Brak danej w Wikidata jest traktowany jako normalny stan danych. Pola w
`WikidataInfo` są nullable, a UI pokazuje tylko dostępne wartości.

### Obsługa HTTP i wspólny klient

Początkowe żądania do Wikidata zwracały `HTTP 403`. Przyczyną była
identyfikacja klienta HTTP. Utworzono wspólny klient `MoroccoHttpClient`
z odpowiednim `User-Agent`, wykorzystywany przez Wikimedia, Wikidata i
konfigurację Coil.

Podczas testów wystąpiło również `HTTP 429 Too Many Requests`. Zamiast
wysyłać żądania bez ograniczeń, pobieranie Wikimedia ograniczono do
maksymalnie trzech równoległych requestów przez `Semaphore(3)`. Po
zakończeniu jednego requestu następny oczekujący może od razu rozpocząć
wykonanie.

Dodatkowo `WikimediaRepositoryImpl` obsługuje błędy sieciowe przez
`try/catch`, dzięki czemu błędne odpowiedzi API nie powinny powodować
crashu aplikacji.

### Memory cache

Dodano wspólne cache w pamięci dla danych online: -
`WikidataMemoryCache`, - `WikimediaMemoryCache`.

Utworzono własną klasę `MyApp : Application`, która przechowuje wspólne
instancje cache. Dzięki temu CityDetails i PlaceDetails mogą korzystać z
tej samej pamięci cache zamiast tworzyć nowe obiekty przy każdym
ekranie.

Dla Wikidata potwierdzono w Logcat działanie
`CACHE MISS → API → CACHE HIT`. Dla Wikimedia również potwierdzono
ponowne wykorzystanie danych w ramach tej samej sesji aplikacji.

Memory cache nie przetrzymuje danych po zakończeniu procesu aplikacji.
Test po ubiciu procesu i ponownym uruchomieniu bez internetu wykazał
brak danych. Po wyłączeniu internetu bez ubijania procesu dane z cache
były nadal dostępne.

### Ochrona przed duplikacją i ograniczenie współbieżności Wikimedia

`WikimediaViewModel` ma zbiór `loadingImages`, który blokuje ponowne
uruchomienie requestu dla tego samego `pageId`, gdy poprzedni request
nadal trwa. Dodatkowo `Semaphore(3)` ogranicza liczbę jednoczesnych
requestów do trzech.

Test Logcat potwierdził wzorzec:

``` text
START 1
START 2
START 3
END 2
START 4
END 1
START 5
...
```

co oznacza prawidłowe wykorzystanie wolnych miejsc w limicie trzech
requestów.

### Loading indicator zdjęcia

Początkowo pasek ładowania był powiązany z pobieraniem metadanych
Wikimedia i znikał zanim duży plik obrazu został rzeczywiście pobrany.
Zmieniono więc źródło stanu: `DetailsPager` wykorzystuje callbacki Coil
`onLoading`, `onSuccess` i `onError`.

Dodano cienki `LinearProgressIndicator` na górnej krawędzi obszaru
zdjęcia. Pasek pokazuje rzeczywisty stan ładowania pliku obrazu, a nie
pobierania metadanych. Nie wprowadzono procentowego postępu, ponieważ
obecny mechanizm nie śledzi jeszcze liczby pobranych bajtów.

### Zachowanie zdjęć w pagerze

`HorizontalPager` otrzymał `verticalAlignment = Alignment.Top`, co
usunęło zauważalne przesunięcie/wyśrodkowanie strony podczas zmiany
karty, szczególnie przy rotacji ekranu.

Dla `Page 0` zdjęcie wykorzystuje `ContentScale.FillWidth`, aby
wypełniać szerokość ekranu. Dla kolejnych stron wysokość zdjęcia jest
wyliczana z jego rzeczywistego aspect ratio, dzięki czemu zdjęcia
panoramiczne mogą być szerokie, a pionowe wysokie i przewijalne.

### Offline -- aktualny stan

W bieżącej sesji aplikacja może korzystać z danych Wikidata i metadanych
Wikimedia z MemoryCache po utracie internetu. Zdjęcia mogą być również
nadal dostępne dzięki cache Coil w ramach testowanej sesji. Po
całkowitym zakończeniu procesu pamięć cache jest tracona.

Trwały offline cache pozostaje na później. Room nie został jeszcze
wdrożony; decyzja została świadomie odłożona do momentu, gdy będzie
potrzebny trwały storage po restarcie aplikacji.

### Kolejny kierunek

Po domknięciu obecnego etapu City planowane jest rozszerzenie mechanizmu
Wikidata na `PlaceDetails`. Rozważane są także kolejne funkcje
aplikacji, m.in. Quiz i mapa. Przy rozwoju infrastruktury dane online
powinny korzystać z jednolitego modelu cache/offline.

## 30--31 sierpnia 2026 -- Wikimedia ImageLoader i refactor DetailsPager

### Centralizacja ImageLoader

Zauważono, że konfiguracja `ImageLoader` była tworzona w kilku miejscach
(`PlaceDetailsScreen`, `CityDetailsScreen`, `CityListItem`).
Konfigurację przeniesiono do `data/image/WikimediaImageLoader.kt`.
Wspólny klient OkHttp ustawia wymagany `User-Agent`, a
`createWikimediaImageLoader(context)` tworzy właściwy Coil
`ImageLoader`.

Rozwiązanie usunęło duplikację konfiguracji i przygotowuje projekt do
dalszej centralizacji zależności. W przyszłości, wraz z dodaniem map
OSM, planowane jest wprowadzenie własnej klasy `Application`,
analogicznie do rozwiązania zastosowanego wcześniej w GlobeTrotter.

### Zdjęcia Wikimedia

W trakcie testów bezpośrednie żądania do Wikimedia kończyły się
`HTTP 403`. Po zastosowaniu wspólnego klienta OkHttp z `User-Agent`
obrazy zaczęły działać.

W `CityDetailsScreen` pobierane są również pierwsze zdjęcia Wikimedia
dzieci miasta, dzięki czemu `PlaceListItem` może używać zdjęcia
Wikimedia jako reprezentacyjnego obrazu.

### Refactor wspólnej logiki szczegółów

`CityDetailsScreen` i `PlaceDetailsScreen` zawierały dużą ilość
identycznej logiki. Utworzono wspólny komponent
`ui/components/DetailsPager.kt`. Przeniesiono do niego
`HorizontalPager`, scroll, collapsing hero image, `AsyncImage`,
`PageIndicator`, Wikimedia attribution, podstawowe informacje oraz
descriptions.

Wspólna funkcja `createPages()` zastąpiła wcześniejsze osobne
`createCityPages()` i `createPlacePages()`.

Różnicę między ekranami rozwiązano przez opcjonalny slot:
`content: @Composable () -> Unit = {}`. `CityDetailsScreen` przekazuje
tam `LazyRow` z miejscami, natomiast `PlaceDetailsScreen` korzysta z
pustej wartości domyślnej.

Podczas refactoru pojawił się błąd wynikający z umieszczenia tekstów i
`content()` wewnątrz `Box` zdjęcia. Poprawna hierarchia to `Column` →
`Box` (zdjęcie i elementy nakładane) → teksty → `content()`. `Box` służy
do nakładania elementów, a `Column` do układania treści pionowo.

Refactor zakończono pomyślnie i wykonano build projektu.
