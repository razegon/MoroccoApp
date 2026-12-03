# Lessons Learned

## Aktualizacja 3 grudnia 2026 — GPS, śledzenie kamery i dystans POI

### Rozdziel odczyt GPS od śledzenia kamery

Samo otrzymywanie pozycji użytkownika nie powinno automatycznie przesuwać kamery. W MoroccoApp rozdzielone są:
- pobieranie pozycji przez `LocationState`;
- prezentacja pozycji i dokładności przez `MapUserLocationLayer`;
- jednorazowe centrowanie po kliknięciu wskaźnika;
- ciągłe śledzenie przez `MapLocationTrackingEffect`, aktywowane przyciskiem.

Dzięki temu użytkownik może widzieć swoją pozycję na mapie, ale swobodnie eksplorować inne obszary. Ręczne rozpoczęcie przesuwania mapy wyłącza śledzenie.

### Współdziel komponenty, ale zachowaj właściciela stanu

`MapUserLocationLayer` i `MapLocationTrackingEffect` są wspólne dla `PlaceMapSection` i `CityMapSection`. Sam `LocationState` powinien jednak należeć do ekranu lub kompozycji, która zarządza cyklem życia lokalizacji, a następnie być przekazywany do sekcji mapy.

Nie twórz niezależnego dostawcy lokalizacji w każdej warstwie mapy, jeśli kilka sekcji w ramach jednej kompozycji ma korzystać z tego samego stanu. Oddzielne trasy pełnoekranowe mogą mieć własny stan, ponieważ są osobnymi kompozycjami.

### Aktywuj GPS tylko wtedy, gdy jest potrzebny

Lokalizacja może niepotrzebnie zużywać baterię, jeśli jest aktywna podczas ukrycia mapy. W `CityDetailsContent` dostawca jest aktywowany tylko wtedy, gdy mapa jest widoczna na pierwszej stronie pagera lub działa pełny ekran. Warunek aktywacji powinien odzwierciedlać rzeczywistą widoczność funkcji, a nie wyłącznie fakt, że ekran szczegółów istnieje.

Sprawdź analogiczny warunek dla pozostałych ekranów. W aktualnym `PlaceDetailsContent` stan lokalizacji ma `enabled = isMapFullscreen`, więc osadzona mapa miejsca nie pobiera aktywnie GPS. Nie należy dokumentować jej jako wariantu z aktywnym GPS, dopóki warunek nie zostanie zmieniony i przetestowany.

### Haversine to dystans, nie trasa

Wzór Haversine oblicza odległość między współrzędnymi geograficznymi po powierzchni modelu kulistej Ziemi. Jest szybki, działa lokalnie i nie wymaga API routingu.

Nie uwzględnia:
- przebiegu ulic;
- chodników i ścieżek;
- przeszkód terenowych;
- kierunków ruchu ani dostępności przejść.

Dlatego etykieta w karcie powinna jasno komunikować, że jest to dystans w linii prostej. Do rzeczywistej trasy potrzebny jest osobny silnik routingu i dane sieci drogowej/pieszej.

### Waliduj współrzędne przed obliczeniem

Przed użyciem Haversine należy sprawdzić, czy współrzędne są skończone i mieszczą się w zakresach:
- szerokość geograficzna: od -90° do 90°;
- długość geograficzna: od -180° do 180°.

Ograniczenie pośredniej wartości `a` do `[0, 1]` chroni obliczenia przed błędami zmiennoprzecinkowymi przy pierwiastkowaniu.

### Aktualizuj dystans ze stanem GPS, nie przez osobny timer

Jeżeli `userLocation` jest parametrem composable i pochodzi z obserwowanego `LocationState`, zmiana pozycji wywołuje rekompozycję i przeliczenie dystansu. Nie potrzeba dodatkowego timera ani osobnego mechanizmu odświeżania.

### Używaj targetState w AnimatedContent

W `AnimatedContent` zawartość powinna być budowana z obiektu przekazanego w lambdzie (`selected`), czyli aktualnego `targetState`. Ponowne odczytywanie zewnętrznego `placeData` wewnątrz animacji może prowadzić do niespójności pomiędzy stanem animowanym a wyświetlaną treścią.

### Zaokrąglaj przed wyborem jednostki

Przy formatowaniu odległości najpierw zaokrąglij wynik do pełnych metrów, a dopiero potem wybierz jednostkę. W przeciwnym razie wartość np. 999,6 m może zostać wyświetlona jako `1000 m`, mimo że próg kilometrowy został przekroczony po zaokrągleniu. Wspólne formatowanie można wykonać arytmetyką całkowitą, bez zależności od locale.

### Weryfikuj platformy osobno

Poprawny build `commonMain` i Androida potwierdza kompilację tych konfiguracji, ale nie dowodzi poprawnego działania na iOS. Dla lokalizacji trzeba osobno sprawdzić uprawnienia, powrót z ustawień, dostępność dostawcy i zachowanie mapy na każdej platformie.

---

## Aktualizacja 11 listopada 2026 — mapy, GPS, markery i podgląd POI

### Rozdziel lokalizację, centrowanie i śledzenie

W historii MoroccoApp te zachowania zostały dodane osobnymi commitami:
- podstawowa obsługa lokalizacji;
- wskaźnik dokładności GPS;
- ponowne centrowanie po kliknięciu markera;
- śledzenie pozycji.

Nie należy używać pojęć „lokalizacja GPS” i „tracking” zamiennie.
W testach warto osobno sprawdzić uzyskanie pozycji, prezentację
dokładności, jednorazowe centrowanie i ciągłe aktualizowanie kamery.

### Clustering źródła GeoJSON

W MapLibre Compose grupowanie punktów może być konfigurowane na źródle
GeoJSON (`cluster = true`). W MoroccoApp ta konfiguracja została
dodana do źródła miejsc podrzędnych w `CityMapSection`.

Ważne: aktywacja clusteringu na źródle nie jest równoznaczna z
udokumentowaniem własnego wyglądu klastrów, ich liczników ani
interakcji rozwijania. Te elementy wymagają osobnej weryfikacji kodu.

### Wspólna warstwa markerów

`MapMarker` centralizuje prezentację POI w `SymbolLayer`. Dane GeoJSON
przenoszą `placeId` i `iconKey`; styl ikony wynika z kategorii miejsca.
Takie rozdzielenie pozwala oddzielić dane obiektu od zasobu graficznego
i obsługi kliknięcia.

### Wybór POI nie musi oznaczać nawigacji

Kliknięcie markera może jedynie ustawić wybór i pokazać podgląd.
Dopiero jawna akcja Details powinna uruchomić istniejącą nawigację.
To rozdziela eksplorację mapy od przejścia na ekran szczegółów.

### Stan wyboru współdzielony przez warianty mapy

Jeżeli mapa osadzona i pełnoekranowa mają prezentować ten sam wybór,
stan `selectedPlaceId` powinien mieć wspólnego właściciela wyżej w
drzewie UI. W MoroccoApp jest to root `MoroccoApp`; `null` oznacza brak
wyboru. Unika to dwóch niezależnych stanów wyboru.

### AnimatedContent a zmiana wybranego POI

`AnimatedVisibility` obsługuje zmianę widoczności, ale nie jest
wystarczającym rozwiązaniem, gdy widoczna karta ma płynnie zmieniać
prezentowany obiekt. `AnimatedContent` z kluczem opartym na `placeId`
pozwala animować również przejście między różnymi POI.

### Obrót urządzenia i stan pełnoekranowej mapy

Zachowanie ekranu po zmianie konfiguracji należy weryfikować osobno
dla mapy miasta i mapy miejsca. Sam fakt, że mapa działa przed
obrotem, nie potwierdza zachowania stanu po odtworzeniu UI.

## Compose --- animowanie zmiany wybranego elementu

### `AnimatedVisibility` a zmiana zawartości

`AnimatedVisibility` reaguje na zmianę widoczności (`true` / `false`).
Jeżeli komponent pozostaje widoczny, ale zmienia się prezentowany
obiekt, sama zmiana danych nie musi uruchomić ponownie animacji wejścia.

### `AnimatedContent` dla przełączania elementów

Jeżeli animacja ma obejmować również przejście z jednego elementu do
drugiego, właściwym narzędziem jest `AnimatedContent`. W przypadku
karty POI `targetState` wskazuje aktualne `PlaceData`, a `contentKey`
oparty na `placeId` identyfikuje zmianę wybranego miejsca.

W MoroccoApp połączono:
- `fadeIn()` z `slideInVertically { it / 2 }`;
- `fadeOut()` z `slideOutVertically { it / 2 }`;
- `togetherWith`, aby zdefiniować animację treści wychodzącej i
  wchodzącej.

Wniosek: dobieraj API animacji do rodzaju zmiany stanu. Widoczność
komponentu i wymiana jego zawartości to dwa różne przypadki.

### Stan wyboru POI powinien mieć jednego właściciela

`selectedPlaceId: Int?` jest przechowywany na poziomie root
`MoroccoApp`, a nie niezależnie w mapie osadzonej i pełnoekranowej.
Pozwala to przekazywać ten sam wybór między trasami i zachować spójne
zachowanie obu prezentacji mapy. Wartość `null` reprezentuje brak
wyboru.

### Oddziel wybór markera od nawigacji

Kliknięcie markera wybiera POI i prezentuje kartę podglądu. Dopiero
jawna akcja `Szczegóły` uruchamia istniejący callback nawigacyjny.
Dzięki temu użytkownik może przeglądać kolejne markery bez
opuszczania mapy.

### Ponowne użycie komponentu w różnych rozmiarach

`CityPlacePreviewCard` jest wspólnym komponentem używanym na mapie
osadzonej i pełnoekranowej. Parametr `isFullscreen` pozwala dostosować
wymiary bez duplikowania logiki prezentacji i ładowania zdjęć.


## Compose i podstawy UI

-   StateFlow vs collectAsState()
-   Callback `(Place) -> Unit`
-   LazyColumn i `items()`
-   LazyRow i `items()`
-   Card / Row / Column
-   stringResource()
-   `?.let`
-   `R.string` to `Int`, nie `String`
-   `Modifier.padding()`, `fillMaxWidth()`, `size()`, `weight()`,
    `width()`, `height()`
-   `Arrangement.spacedBy()`
-   Material 3 Typography
-   `FontStyle.Italic`
-   Card `shape` i `elevation`
-   `Box` do nakładania elementów, np. PageIndicator na zdjęciu
-   `Alignment.BottomCenter` do pozycjonowania elementu wewnątrz `Box`
-   `TextAlign.Justify` do justowania tekstu

## ViewModel i stan

-   ViewModel zarządza stanem potrzebnym do wyświetlenia ekranu.
-   `MutableStateFlow` pozostaje wewnętrznym stanem ViewModelu, a na
    zewnątrz wystawiamy `StateFlow`.
-   `viewModel()` zachowuje instancję zgodnie z cyklem życia właściciela
    Compose.
-   `init` wykonuje się przy inicjalizacji ViewModelu.
-   Jeden UiState może zawierać główny obiekt oraz powiązaną listę.
-   `CityDetailsUiState` zawiera `place` i `children`.

## ViewModel z argumentem

-   ViewModel z konstruktorem wymagającym `placeId` wymaga dodatkowej
    konfiguracji.
-   `ViewModelProvider.Factory` pozwala przekazać argument do
    ViewModelu.
-   Factory implementuje `create(modelClass)`.
-   `modelClass.isAssignableFrom(...)` sprawdza oczekiwany typ.
-   Factory tworzy ViewModel z przekazanym argumentem.

Schemat:

``` text
Navigation argument
↓
String
↓
Int
↓
ViewModelProvider.Factory
↓
ViewModel(placeId)
```

## Odpowiedzialność komponentów

-   `CitiesScreen` pobiera `uiState` i wyświetla listę.
-   `CityListItem` odpowiada za miasto.
-   `PlaceListItem` odpowiada za miejsce w `LazyRow`.
-   Komponenty listowe nie decydują o Navigation.
-   Zdarzenie przekazywane jest przez `onClick: (Place) -> Unit`.
-   `Card(onClick = ...)` pozwala zrobić całą kartę klikalną.

## Navigation

-   Navigation nie powinna przekazywać całego `Place`.
-   Przekazywany jest `placeId`.
-   Route zawiera argument, np. `city_details/{cityId}` lub
    `place_details/{placeId}`.
-   Ekran szczegółów pobiera pełne dane przez ViewModel i Repository.

## Hierarchia danych

-   `Place` może reprezentować miasto lub konkretne miejsce.
-   `placeType` określa typ obiektu.
-   `parentPlaceId` wiąże miejsce z miastem.
-   `getChildren(parentPlaceId)` pobiera miejsca miasta.
-   `CityDetailsScreen` prezentuje je w `LazyRow`.

## Layout i UI

-   `fillMaxWidth()` wykorzystuje dostępną szerokość.
-   `padding()` może określać odstęp od otoczenia lub od krawędzi
    zawartości.
-   `weight(1f)` pozwala Column wykorzystać pozostałą szerokość.
-   `Arrangement.spacedBy()` daje równe odstępy.
-   Karta miasta używa `MaterialTheme.shapes.medium` i `4.dp` elevation.
-   CityDetailsScreen może mieć hero image na pełną szerokość, a tekst z
    własnym paddingiem.
-   LazyRow powinien mieć kontrolowaną szerokość kart i odstępy.
-   `Box` jest przydatny, gdy element ma być nałożony na inny element.

## HorizontalPager

-   `HorizontalPager` pozwala potraktować kolejne elementy jako osobne
    karty przewijane poziomo.
-   `rememberPagerState()` przechowuje aktualną stronę pagera.
-   `pagerState.currentPage` może sterować UI, np. `PageIndicator`.
-   Pager i pionowy scroll rozwiązują dwa różne kierunki nawigacji:
    poziomy pager wybiera stronę, a `verticalScroll()` przewija treść
    strony.

Schemat:

``` text
HorizontalPager
├── Page 0
├── Page 1
├── Page 2
└── ...

każda Page
↓
rememberScrollState()
↓
verticalScroll()
```

## Projektowanie stron na podstawie danych

Gdy liczba zdjęć i opisów jest różna, nie należy zakładać prostego
`images[index]` dla każdej strony.

Zastosowano:

``` kotlin
val pageCount = maxOf(
    images.size,
    descriptions.size
) + 1
```

Dodatkowa strona wynika z rezerwacji `index == 0` na podstawowe
informacje.

Dla pozostałych stron:

``` kotlin
description = if (index > 0) {
    descriptions.getOrNull(index - 1)
} else {
    null
}
```

`getOrNull()` jest ważne, ponieważ liczba elementów listy może być
różna.

## `List<String?>` i świadomy brak zdjęcia

Wcześniej brak zdjęcia był łatwo mylony z błędem ładowania. Dla ekranów
szczegółów potrzebna była większa kontrola.

``` kotlin
List<String?>
```

umożliwia:

``` kotlin
listOf(
    "zdjecie1",
    null,
    "zdjecie3"
)
```

Znaczenie:

``` text
index 0 → pokaż zdjęcie
index 1 → nie pokazuj zdjęcia
index 2 → pokaż zdjęcie
```

To ważne rozróżnienie:

``` text
null jako świadomy brak zdjęcia
≠
error podczas ładowania istniejącego URL
```

Dlatego `null` nie powinien automatycznie uruchamiać placeholdera.

## Scroll i collapsing

-   `rememberScrollState()` przechowuje pozycję pionowego scrolla.
-   `verticalScroll(scrollState)` musi używać tego samego obiektu
    `scrollState`, który jest używany do obliczenia wysokości zdjęcia.
-   `scrollState.value` jest wartością w pikselach.
-   Wysokość layoutu jest wyrażana w `dp`.
-   `coerceAtLeast(0f)` zabezpiecza przed ujemną wysokością.

Mechanizm:

``` text
imageMaxHeight
↓
imageMaxHeight - scrollState.value
↓
coerceAtLeast(0f)
↓
imageHeight
```

### LocalDensity

`LocalDensity.current` daje dostęp do gęstości ekranu potrzebnej do
konwersji jednostek.

``` kotlin
val density = LocalDensity.current
```

Przeliczenie:

``` kotlin
with(density) {
    (imageMaxHeight.toPx() - scrollState.value)
        .coerceAtLeast(0f)
        .toDp()
}
```

Wniosek: gdy operujemy na `scrollState.value` i wymiarach Compose, warto
jawnie kontrolować konwersję px/dp zamiast polegać na niejawnych
przeliczeniach.

## PageIndicator

-   Wskaźnik stron może być osobnym, współdzielonym komponentem.
-   Rodzic przekazuje `pageCount`, `currentPage` i `modifier`.
-   `modifier` nie powinien być ignorowany w komponencie, ponieważ to
    rodzic decyduje o położeniu elementu.
-   Umieszczenie wskaźnika w `Box` pozwala położyć go na zdjęciu.

## Obrazy i Coil

-   `placeImages` w danych szczegółów jest listą `String?`.
-   Reprezentacyjne zdjęcie może być wybierane przez `firstOrNull()`.
-   Nie losujemy zdjęcia podczas recomposition.
-   Coil ładuje obrazy przez `AsyncImage`.
-   Obrazy sieciowe korzystają z `coil-network-okhttp`.
-   Aplikacja potrzebuje `INTERNET`.
-   `ContentScale.Crop` wypełnia ustalony obszar i może przyciąć
    zdjęcie.
-   `ContentScale.Inside` pozwala pokazać całe zdjęcie.
-   `fallback` i `error` dotyczą stanów ładowania obrazu; świadome
    `null` w pagerze powinno być obsłużone przez brak `AsyncImage`, a
    nie przez placeholder.
-   Sam komunikat o chwilowym contention w `DiskLruCache` nie musi
    oznaczać błędu, jeśli obraz finalnie się ładuje.

## HTML i AnnotatedString

Opisy są przechowywane jako `R.string`, ale ich zawartość może zawierać
HTML.

Podstawą jest:

``` kotlin
Html.fromHtml(
    text,
    Html.FROM_HTML_MODE_LEGACY
)
```

Android zwraca `Spanned`, czyli tekst z informacją o zakresach stylów.

### StyleSpan

`StyleSpan` opisuje m.in. pogrubienie i kursywę. Można go przełożyć na
Compose:

``` text
Typeface.BOLD
→ FontWeight.Bold

Typeface.ITALIC
→ FontStyle.Italic

Typeface.BOLD_ITALIC
→ FontWeight.Bold + FontStyle.Italic
```

### RelativeSizeSpan

Nagłówki HTML mogą generować `RelativeSizeSpan`. Odczytanie
`span.sizeChange` pozwala przełożyć względną wielkość na
`SpanStyle(fontSize = ...)`.

Dzięki temu `<h4>` i `<h5>` mogą zostać wizualnie odróżnione od tekstu
podstawowego bez ręcznego tworzenia osobnych stringów Compose.

### `buildAnnotatedString`

`buildAnnotatedString` pozwala zbudować jeden tekst, a następnie
nakładać `SpanStyle` na konkretne zakresy znaków.

Ważna rzecz: najpierw trzeba dodać cały tekst przez `append()`, a
następnie używać indeksów spanów Androida do nałożenia stylów.

## Justowanie tekstu

`TextAlign.Justify` odpowiada za wyrównanie tekstu do obu stron.

W `HtmlText` można wystawić parametr:

``` kotlin
textAlign: TextAlign = TextAlign.Justify
```

i przekazać go do:

``` kotlin
Text(
    text = annotatedString,
    textAlign = textAlign
)
```

Wniosek: parametr UI, taki jak wyrównanie tekstu, powinien być
przekazywany do komponentu zamiast wpisywania go na stałe w jego
wnętrzu.

## Najważniejszy postęp

Projektowanie obejmuje teraz: - odpowiedzialność klas, - przepływ
danych, - stany UI, - identyfikatory Navigation, - hierarchię danych, -
obsługę brakujących/błędnych obrazów, - rozdzielenie ekranów miasta i
miejsca, - poziomą nawigację stron, - niezależny pionowy scroll stron, -
collapsing hero image, - wskaźnik stron, - konwersję HTML do stylowanego
tekstu Compose.

Zasada pozostaje ta sama: najpierw sprawdzić przepływ danych i
działanie, potem dopracowywać wygląd.

## Kolejny etap nauki

Po ukończeniu obecnego mechanizmu szczegółów kolejne większe obszary to:

``` text
UX ekranów szczegółów
↓
Weather
↓
Maps
↓
Search
↓
Favorites
↓
Room
↓
Hilt
```

## 30--31 sierpnia 2026 -- refactor i centralizacja

### Centralizacja ImageLoader

Jeżeli kilka komponentów potrzebuje identycznej konfiguracji
Coil/OkHttp, nie warto tworzyć `ImageLoader` osobno w każdym miejscu.
Konfigurację Wikimedia przeniesiono do `WikimediaImageLoader.kt`, a
ekrany korzystają z `createWikimediaImageLoader(context)`.

Wymagany `User-Agent` był istotny, ponieważ Wikimedia zwracało
`HTTP 403` przy nieprawidłowo zidentyfikowanych żądaniach.

### Slot `content()`

`content: @Composable () -> Unit = {}` jest prostym sposobem na
rozszerzenie wspólnego komponentu bez dodawania do niego wielu warunków
`if`.

``` kotlin
DetailsPager(...) {
    LazyRow {
        ...
    }
}
```

Domyślne `= {}` sprawia, że PlaceDetails nie musi przekazywać dodatkowej
zawartości.

### Box kontra Column

`Box` układa elementy w tej samej przestrzeni, więc świetnie nadaje się
do umieszczania ikon i wskaźnika na zdjęciu. Nie powinien jednak
zawierać tekstów i `LazyRow`, które mają znajdować się pod zdjęciem. Do
tego służy `Column`.

Poprawny wzorzec:

``` text
Column
├── Box
│   ├── zdjęcie
│   ├── attribution
│   └── PageIndicator
├── name
├── translate
├── snippet
└── content()
```

### Refactor `createPages()`

Dwie funkcje o niemal identycznym działaniu (`createCityPages()` i
`createPlacePages()`) nie były potrzebne. Jedna wspólna `createPages()`
upraszcza utrzymanie kodu. Różnice powinny być wyprowadzane na zewnątrz
tylko wtedy, gdy rzeczywiście dotyczą zachowania konkretnego ekranu.

### Zasada refactoru

Najpierw warto wydzielić rzeczy faktycznie wspólne i dopiero później
abstrahować różnice. Nadmierna abstrakcja może pogorszyć czytelność. W
tym przypadku `DetailsPager` jest uzasadniony, ponieważ oba ekrany miały
tę samą logikę prezentacji.

### Przyszła Application

Obecnie aplikacja nie ma własnej klasy `Application`. Nie jest ona
potrzebna tylko dlatego, że korzystamy z Coil. Przy dodaniu map OSM
będzie można wprowadzić `Application` do centralnej konfiguracji map i
innych zależności aplikacyjnych.

## Aktualizacja 31 sierpnia -- 1 września 2026

### Wikidata -- najważniejsza lekcja dotycząca modelowania danych

Nie każdą informację z Wikidata należy sprowadzać do prostego typu.
`P571` może reprezentować moment o różnej precyzji, dlatego utworzono
`WikidataTime` z `year`, `precision` i `raw`. Dzięki temu model
zachowuje informację potrzebną do późniejszego poprawnego formatowania,
np. roku albo przybliżonego okresu historycznego.

### Brak danych nie musi oznaczać błędu

Test 17 miast wykazał, że dostępność właściwości Wikidata jest różna.
Model `WikidataInfo` używa nullable pól, a UI pokazuje tylko wartości,
które rzeczywiście istnieją. To lepsze niż sztuczne podstawianie danych
lub traktowanie brakującej właściwości jako awarii.

### `403` i `User-Agent`

HTTP 403 z usług Wikimedia/Wikidata nie zawsze oznacza błędny endpoint.
W tym projekcie problem został rozwiązany przez poprawne
zidentyfikowanie klienta HTTP nagłówkiem `User-Agent`. Wspólny klient
zapobiega powielaniu tej konfiguracji.

### `429` i kontrola współbieżności

Sam cache nie rozwiązuje problemu, gdy wiele requestów wystartuje
jednocześnie przed zapisaniem wyniku. `Semaphore(3)` pozwala ograniczyć
liczbę równoległych requestów bez sztucznego opóźniania każdego
wywołania. Gdy jeden request się kończy, kolejne oczekujące mogą zostać
uruchomione.

Dodatkowo zbiór `loadingImages` chroni przed wielokrotnym uruchomieniem
tego samego `pageId` w obrębie jednego `WikimediaViewModel`.

### Metadane a właściwy plik zdjęcia to dwa różne procesy

Ważne rozróżnienie: pobranie `WikimediaImage` przez API nie oznacza
jeszcze, że właściwy JPG/PNG został pobrany. Dlatego loading indicator w
UI powinien być związany z Coil (`onLoading`, `onSuccess`, `onError`), a
nie z pobieraniem metadanych.

### Dwa rodzaje cache

`WikidataMemoryCache` i `WikimediaMemoryCache` przechowują dane w
pamięci procesu. Coil może niezależnie korzystać z własnego cache
obrazu. Testy pokazały, że offline w obrębie sesji działa, ale po
zakończeniu procesu dane z własnego MemoryCache są tracone.

Wniosek: cache RAM jest dobrym pierwszym etapem, ale prawdziwy offline
po restarcie wymaga trwałego storage'u.

### `Application` jako centralizacja zależności

Wprowadzenie `MyApp : Application` okazało się przydatne, gdy pojawiły
się współdzielone cache. Należy jednak uważać, aby ViewModel nie zaczął
znać całej aplikacji. Docelowo zależności powinny być przekazywane przez
Factory/DI, a `MyApp` może pozostać miejscem konfiguracji infrastruktury
procesu.

### UI -- źródło prawdy o ładowaniu obrazu

`AsyncImage`/Coil daje stan rzeczywistego ładowania pliku. Dzięki
wykorzystaniu `onLoading`, `onSuccess` i `onError` można pokazać
użytkownikowi dyskretny progress bez sztucznego procentowego postępu.

### `HorizontalPager` i wyrównanie

Przy pagerze z dynamiczną zawartością warto jawnie określić
`verticalAlignment = Alignment.Top`. Szczególnie przy rotacji ekranu
brak jawnego wyrównania może powodować chwilowe niepożądane
pozycjonowanie strony podczas pomiaru i kompozycji.

### Naturalne proporcje zdjęć

Dla kolejnych stron `DetailsPager` korzysta z rzeczywistego aspect ratio
obrazu. Sztywna wysokość nie sprawdza się dla zestawu zdjęć
panoramicznych i pionowych. Wysokość wynikająca z proporcji pozwala
wykorzystać pełną szerokość ekranu, a `verticalScroll()` obsługuje
wysokie zdjęcia pionowe.

### Zasada na dalszy rozwój

Przed dodaniem kolejnych funkcji warto najpierw ustabilizować mechanizmy
wspólne: sieć, cache, offline i dependency management. Dopiero na takiej
bazie warto rozszerzać Wikidata na Places, a następnie dodawać Quiz i
mapę.

## Git i praca na branchach

### Branch jako osobny etap funkcji

Funkcję warto rozwijać na osobnym branchu, a następnie scalać ją do
`main` dopiero po zakończeniu i przetestowaniu.

W projekcie zastosowano:

``` text
main
  ↓
feature/room
  ↓
commity + testy
  ↓
merge
  ↓
main
```

Następnie rozpoczęto analogiczny etap `feature/quiz`.

### `git diff` a `git log`

`git log --oneline --graph --decorate --all` pokazuje historię commitów
i relacje między branchami.

`git diff` pokazuje zawartość zmian. Przy porównaniu całego brancha
można użyć:

``` bash
git diff --stat main..feature/room
git diff --name-status main..feature/room
```

`--stat` daje podsumowanie rozmiaru zmian, a `--name-status` listę
plików wraz ze statusem `A` / `M` / `D`.

### Fast-forward merge

Jeżeli `main` nie ma własnych nowych commitów od momentu utworzenia
brancha, Git może wykonać `Fast-forward`. Wtedy nie powstaje dodatkowy
commit merge --- wskaźnik `main` zostaje przesunięty na ostatni commit
brancha.

### Commit message

W projekcie stosowane są komunikaty zgodne z Conventional Commits,
m.in.:

``` text
chore: technical / maintenance changes
feat: new functionality
```

------------------------------------------------------------------------

## Room i persistent cache

### MemoryCache a trwały storage

MemoryCache działa tylko w czasie życia procesu aplikacji. Room pozwala
zachować dane po zakończeniu procesu.

W projekcie rozdzielono:

``` text
MemoryCache → szybki dostęp w RAM
Room        → trwałe metadane
Coil        → cache plików obrazów
```

### Dwie warstwy cache nie oznaczają tego samego

Metadane Wikimedia (`WikimediaImage`) i właściwy plik JPG/PNG są
osobnymi procesami. Zapisanie metadanych w Room nie oznacza
automatycznie zapisania pliku obrazu. Dlatego Coil korzysta z własnego
`DiskCache`.

------------------------------------------------------------------------

## Quiz -- modelowanie stanu

Quiz pokazuje praktyczne zastosowanie kilku wartości stanu w ViewModelu:

``` text
currentQuestionIndex
selectedAnswerIndex
score
isAnswerChecked
```

`selectedAnswerIndex` ma wartość `null`, dopóki użytkownik nie wybierze
odpowiedzi.

`isAnswerChecked` blokuje ponowny wybór po udzieleniu odpowiedzi.

`nextQuestion()` zwraca `Boolean`, dzięki czemu ekran może później
rozróżnić:

``` text
true  → następne pytanie
false → koniec quizu / podsumowanie
```

### Odpowiedzialność QuizViewModel

`QuizScreen` nie powinien samodzielnie obliczać wyniku. ViewModel
przechowuje stan quizu i wykonuje logikę wyboru odpowiedzi.

### Factory dla ViewModelu

Ponieważ `QuizViewModel` otrzymuje `QuizRepository` w konstruktorze, do
jego utworzenia używany jest `QuizViewModelFactory`.

## Quiz -- JSON jako źródło danych

Pytania zostały oddzielone od logiki aplikacji i przeniesione do
`questions.json`.

``` text
questions.json
    ↓
QuizQuestionDto
    ↓
QuizQuestionMapper
    ↓
QuizQuestion

## Quiz -- dane w JSON zamiast hardkodowanej listy

Pytania zostały oddzielone od logiki aplikacji i przeniesione do `questions.json`.

```text
questions.json
    ↓
QuizQuestionDataSource
    ↓
QuizQuestionDto
    ↓
QuizQuestionMapper
    ↓
QuizQuestion
```

Ważna lekcja: DTO powinno odwzorowywać format danych zewnętrznych, a
model domenowy powinien pozostać niezależny od szczegółów formatu JSON.

W praktyce `difficulty` jest tekstem w JSON, ale domena używa
`QuizDifficulty`. Mapper wykonuje tę konwersję.

### Dlaczego DataSource?

`QuizRepositoryImpl` nie powinno wiedzieć, jak otwierany jest plik ani
jak Gson parsuje JSON. DataSource ukrywa szczegół źródła danych.

``` text
QuizRepositoryImpl
        ↓
QuizQuestionDataSource
        ↓
questions.json
```

Dzięki temu późniejsza zmiana źródła danych nie musi zmieniać
ViewModelu.

## Quiz -- stan wyjścia z rozgrywki

Przerwanie quizu wymagało rozdzielenia odpowiedzialności:

``` text
QuizScreen
→ pokazuje dialog i obsługuje wybór użytkownika

MoroccoApp
→ wykonuje Navigation

QuizViewModel
→ resetuje stan rozgrywki
```

## Quiz -- ranking i difficulty

`difficulty` zostało dodane do `QuizResult`, ponieważ ranking musi
pokazywać kontekst wyniku.

Poziom trudności nie zmienia kolejności rankingu. Nadal obowiązuje:

``` text
więcej poprawnych odpowiedzi → wyższa pozycja
```

Poziom jest informacją, np.:

``` text
10/10 MEDIUM
9/10 HARD
```

## Material 3 Theme -- centralizacja wyglądu

Zamiast ustawiać wygląd komponentów niezależnie w każdym ekranie,
wprowadzono wspólny:

``` text
ColorScheme
Shapes
Typography
```

Wniosek: decyzje wizualne, które mają obowiązywać w całej aplikacji,
powinny być centralizowane w Theme. Pojedynczy ekran powinien korzystać
z `MaterialTheme.colorScheme`, `MaterialTheme.typography` i
`MaterialTheme.shapes` zamiast tworzyć własne wartości bez potrzeby.

## Git -- zakończenie etapu feature

`feature/quiz` zostało przetestowane, scalone do `main` przez
`Fast-forward` i wypchnięte na GitHub.

Praktyczny wzorzec pracy:

``` text
feature branch
    ↓
małe logiczne zmiany
    ↓
Build + testy
    ↓
commit
    ↓
push branch
    ↓
merge do main
    ↓
push main
```

## Historyczna wersja planu Arcade

Przed implementacją zapisano robocze założenia `30 s` na start, `+5 s`
za poprawną odpowiedź i `-3 s` za błędną odpowiedź. Był to etap
planowania, a nie finalna specyfikacja. W trakcie implementacji czas
początkowy zmieniono na `45 s`, a kara za błędną odpowiedź na `-5 s`.

Ta zmiana jest dobrym przykładem, dlaczego reguły gry warto trzymać w
dokumentacji jako aktualizowaną specyfikację, a wcześniejsze wartości
traktować jako historię decyzji.

## Arcade Mode -- projektowanie osobnego stanu gry

Arcade nie powinien być tylko wariantem `QuizViewModel`, ponieważ ma
dodatkową oś czasu i inne reguły rozgrywki. Osobny `ArcadeViewModel` i
`ArcadeGameState` upraszczają odpowiedzialność obu trybów.

Stan Arcade można opisać jako:

``` text
currentQuestion
selectedAnswerIndex
isAnswerChecked
score
remainingTimeSeconds
usedQuestionIds
isGameOver
```

Wniosek: gdy dwa tryby używają tych samych danych wejściowych, ale mają
wyraźnie różne reguły stanu, warto współdzielić Repository, a
niekoniecznie ViewModel.

## Arcade Mode -- losowanie bez powtórek

W jednej rozgrywce wykorzystano `usedQuestionIds`. Przy wyborze
kolejnego pytania dostępna pula jest ograniczana do pytań, których
identyfikator nie znajduje się w zbiorze użytych pytań.

``` text
wszystkie pytania
      ↓
filtracja po usedQuestionIds
      ↓
losowanie
      ↓
nowe pytanie
      ↓
dodanie ID do zbioru
```

To jest prostsze i bezpieczniejsze niż losowanie z całej listy i próba
wykrywania powtórek dopiero po fakcie.

## Arcade Mode -- timer jako część logiki ViewModelu

Timer nie powinien być liczony w Compose UI. Ekran obserwuje
`remainingTimeSeconds`, natomiast `ArcadeViewModel` odpowiada za
odliczanie i zmianę czasu po odpowiedzi.

Reguły są jednoznaczne:

``` text
45 s start
+5 s poprawna odpowiedź
-5 s błędna odpowiedź
0 s → koniec gry
```

Dzięki temu UI pozostaje warstwą prezentacji, a reguły gry można
testować niezależnie od layoutu.

## Arcade Mode -- osobny ranking i model wyniku

`ArcadeResult` nie został połączony z `QuizResult`, ponieważ oba tryby
zapisują inny zestaw informacji. Klasyczny quiz przechowuje m.in.
`difficulty` i `totalQuestions`, natomiast Arcade potrzebuje tylko
nicku, wyniku i daty.

Osobny DAO i tabela Room pozwalają również zachować niezależny ranking.

## Room -- migracja zamiast usuwania danych

Dodanie `ArcadeResultEntity` wymagało migracji `MIGRATION_1_2`. Ważna
lekcja: przy zmianie schematu bazy należy zmienić wersję i przygotować
migrację, zamiast traktować nową tabelę jak świeżą bazę.

``` text
Room v1
   ↓
MIGRATION_1_2
   ↓
Room v2
```

Migracja tworzy nową tabelę i pozostawia wcześniejsze dane bez zmian.

## Navigation -- moment rozpoczęcia gry ma znaczenie

Początkowo uruchamianie `startGame()` przy wejściu na route Arcade
powodowało problem: powrót z rankingu tworzył nową rozgrywkę. Poprawne
rozwiązanie polegało na uruchomieniu gry w akcji przycisku `Arcade`
przed nawigacją.

Wniosek: route ekranu nie zawsze jest właściwym miejscem do
inicjalizacji operacji, która ma wykonać się tylko raz przy rozpoczęciu
konkretnej akcji użytkownika.

## Arcade Mode -- zapis wyniku tylko po zakończeniu

Wynik bieżącej gry nie powinien trafiać do rankingu przed jej
zakończeniem. `ArcadeScreen` udostępnia zapis dopiero dla `isGameOver`.

Dodatkowo stan UI `isResultSaved` chroni przed wielokrotnym zapisaniem
tego samego wyniku przez wielokrotne kliknięcie przycisku.

## Arcade Mode -- testowanie stanu, nie tylko UI

Przy timerze i losowaniu pytań sam Build nie wystarcza. Test manualny
powinien obejmować co najmniej:

``` text
start gry
↓
odliczanie
↓
poprawna odpowiedź → +5 s / +1 punkt
↓
błędna odpowiedź → -5 s
↓
brak powtórek pytań
↓
0 s → koniec
↓
zapis wyniku
↓
TOP 10 Arcade
```

Dodatkowo sprawdzono ochronę przed drugim zapisem oraz zachowanie stanu
po powrocie z rankingu.

## KMP -- migracja `Place` do `PlaceData`

Pierwszy etap migracji do Kotlin Multiplatform pokazał, że model
domenowy warto podzielić według odpowiedzialności, zamiast próbować
przenosić istniejący model Androida 1:1.

### `Place` nie powinien zawierać Androidowego `R`

Identyfikator `R.string` ma typ `Int`, ale jego znaczenie jest związane
z Androidowym systemem zasobów. W modelu `shared` nie powinien być
podstawą przechowywania treści.

Dlatego dane zostały rozdzielone:

``` text
Place
    ↓
struktura i identyfikatory miejsca

PlaceContent
    ↓
treść prezentacyjna

PlaceData
    ↓
połączenie obu części
```

### `PlaceData` jako obiekt przepływu danych

Nie należy po migracji mapować `PlaceData` z powrotem do `Place` tylko
dlatego, że starszy kod tego oczekuje. Lepszy przepływ to:

``` text
DataSource
↓
PlaceData
↓
Repository
↓
ViewModel
↓
UiState
↓
UI
```

Dzięki temu migracja może przebiegać warstwami, a każda kolejna warstwa
jest dostosowywana do nowego modelu.

### Błędy typu są użytecznym sygnałem migracji

Podczas przejścia z `R.string` na `String` pojawiły się błędy typu:

``` text
List<String> ≠ List<Int>
String? ≠ Int?
```

Nie należy ich omijać konwersją wsteczną. Warto prześledzić przepływ
typu przez kolejne warstwy i usunąć pozostałości starego modelu.

Przykładowo `createPages()` musiało zostać dostosowane z `List<Int>` do
`List<String>`, a `DetailsPage.description` z `Int?` do `String?`.

### Nie przenosić wszystkiego naraz

Migracja została wykonana etapami:

``` text
model
↓
repository
↓
ViewModel / UiState
↓
UI
↓
Build
↓
test działania
```

Dzięki temu po każdym większym kroku wiadomo, która warstwa jest źródłem
kolejnego błędu.

### `String` jako rozwiązanie przejściowe

Zwykłe `String` w `PlaceContent` pozwoliły najpierw zweryfikować
architekturę KMP bez jednoczesnego projektowania całego systemu JSON i
lokalizacji.

Nie oznacza to, że obecny sposób przechowywania tekstów jest
rozwiązaniem finalnym. Przy migracji `MoroccoDataSource` do JSON trzeba
osobno zaprojektować:

-   strukturę JSON,
-   identyfikatory treści,
-   lokalizację,
-   formatowanie akapitów,
-   sposób przechowywania treści wielojęzycznych.

### Checkpoint przed kolejnym etapem

Po migracji `PlaceData` Build przeszedł, aplikacja działa, a Git status
jest czysty. To dobry moment na osobny commit przed rozpoczęciem
migracji `MoroccoDataSource`.

## KMP -- rozdzielenie odpowiedzialności

Pierwszy etap migracji do Kotlin Multiplatform pokazał, że nie należy
przenosić istniejącego kodu Androidowego do `commonMain` 1:1.

Trzeba najpierw znaleźć elementy zależne od platformy.

Przykład:

``` text
Android
Context
AssetManager
R.string
```

nie powinny trafiać bezpośrednio do wspólnej warstwy domenowej.

Zamiast tego wspólny kod może definiować abstrakcję:

``` kotlin
interface JsonResourceReader {
    fun readText(path: String): String
}
```

a Android dostarcza implementację:

``` text
JsonResourceReader
        ↑
AndroidJsonResourceReader
        ↓
Context.assets
```

Dzięki temu:

``` text
commonMain
├── logika JSON
├── DTO
├── mapper
├── domain
└── repository

androidMain
└── dostęp do Android assets
```

## DTO a model domenowy

DTO nie powinno automatycznie stawać się modelem używanym przez UI.

W projekcie zastosowano:

``` text
JSON
↓
PlaceDto
↓
PlaceMapper
↓
PlaceData
↓
Repository
↓
ViewModel
↓
UI
```

Pozwala to zmienić format JSON bez uzależniania całej aplikacji od jego
struktury.

## JSON i odpowiedzialność platformowa

Samo parsowanie JSON może być wspólne, natomiast sposób znalezienia
pliku zależy od platformy.

Na Androidzie obecnie:

``` text
shared/src/androidMain/assets/morocco.json
```

jest odczytywany przez `AndroidJsonResourceReader`.

W przyszłości inna platforma będzie mogła dostarczyć własną
implementację `JsonResourceReader`, bez zmiany `JsonPlaceDataSource`.

## Problem z assets i testami

Pierwsza próba odczytu `morocco.json` zakończyła się:

``` text
FileNotFoundException: morocco.json
```

Ważna lekcja: poprawny kod `AssetManager.open()` nie gwarantuje jeszcze,
że plik znajduje się w APK testowym.

Po włączeniu:

``` kotlin
androidResources {
    enable = true
}
```

oraz Sync asset został prawidłowo dołączony i test przeszedł.

Czyli w przypadku problemów z zasobami trzeba rozdzielić:

``` text
czy kod otwierający plik jest poprawny?
        ↓
czy plik jest faktycznie pakowany do odpowiedniego APK?
```

## Dependency Injection

Podczas migracji JSON pojawiła się kolejna ważna lekcja.

ViewModel nie powinien sam tworzyć konkretnego Repository:

``` kotlin
PlacesRepositoryImpl()
```

jeżeli chcemy mieć możliwość łatwego podmieniania zależności.

Lepszy kierunek:

``` kotlin
class PlacesViewModel(
    private val repository: PlacesRepository
) : ViewModel()
```

Wtedy:

``` text
Factory / composition root
        ↓
PlacesRepository
        ↓
ViewModel
```

Obecnie stosujemy ręczne DI. Hilt nie został jeszcze wprowadzony.

## Centralizacja zależności

Kolejnym problemem do rozwiązania jest powtarzanie tworzenia
`PlacesRepository` w kilku miejscach.

Zanim wprowadzimy Hilt, warto najpierw zrobić to ręcznie i zrozumieć:

-   gdzie powstaje zależność,
-   kto jest jej właścicielem,
-   kto ją przekazuje,
-   ile instancji powinno istnieć.

Dopiero potem automatyzacja przez framework DI będzie miała sens.

## Najważniejsza lekcja z pierwszego etapu KMP

KMP nie polega na tym, żeby „przenieść Androida do `commonMain`".

Lepszy sposób myślenia:

``` text
Co jest logiką aplikacji?
        ↓
commonMain

Co jest sposobem komunikacji z platformą?
        ↓
androidMain / iosMain / inne platformy
```

W tym projekcie `JsonPlaceDataSource` jest logiką wspólną, natomiast
dostęp do Androidowych assets jest szczegółem platformowym.

## To jest dokładnie kierunek, który będzie potrzebny przy kolejnych elementach migracji.

## Wnioski z migracji KMP i przeniesienia danych do JSON

### Oddzielaj model domenowy od formatu danych

`PlaceDto` opisuje strukturę wejściowego JSON, a `PlaceData` jest
modelem domenowym. Mapper jest jedynym miejscem, które powinno
odpowiadać za przejście pomiędzy tymi reprezentacjami. Dzięki temu
zmiana formatu pliku nie musi automatycznie zmieniać API repozytorium i
ViewModeli.

### Nie przenoś zależności platformowych do `commonMain`

Współdzielona logika może korzystać z abstrakcji `JsonResourceReader`,
ale nie powinna samodzielnie odwoływać się do Androidowego `Context` ani
`R.string`. Implementacja Androidowa znajduje się w `androidMain`; dla
iOS potrzebny będzie osobny sposób dostarczania treści zasobów.

Samo zadeklarowanie targetu iOS w Gradle nie potwierdza jeszcze, że
wszystkie zależności, zasoby i przepływy danych działają na iOS.

### Rozdzielenie struktury miejsca od treści ułatwia migrację

`Place` przechowuje strukturę i metadane, `PlaceContent` --- teksty
prezentacyjne, a `PlaceData` scala je na potrzeby przepływu aplikacji.
Nie należy wracać do identyfikatorów `R.string` w modelu współdzielonym
tylko po to, by zachować stary interfejs API.

### Współdziel repozytorium, pozostaw adaptery platformowe na granicy

Implementacja repozytorium może znajdować się w `shared`, podczas gdy
dostęp do Retrofit, Room lub zasobów Androida pozostaje po stronie
`app`. Kontrakty źródeł danych i cache pozwalają przekazać te zależności
do współdzielonej logiki bez wiązania jej z konkretną platformą.

### Cache nie powinien blokować źródła nadrzędnego

Dla Wikimedia i Wikidata kolejność jest następująca: cache pamięciowy,
cache trwały, API. Awaria odczytu lub zapisu cache powinna być obsłużona
i nie powinna automatycznie uniemożliwiać pobrania świeżych danych.

### Centralizuj tworzenie zależności

`AppContainer` jest jednym miejscem konfiguracji źródła JSON i
repozytoriów. Ręczne DI wystarcza na obecnym etapie i pozwala
prześledzić cykl życia zależności. Wprowadzenie frameworka DI powinno
być osobną decyzją, a nie warunkiem ukończenia migracji.

### Odróżniaj działający Android od gotowego KMP

Potwierdzenie, że aplikacja Android działa i wyświetla wszystkie
miejsca, nie jest równoznaczne z ukończeniem iOS. W aktualnym punkcie
bazowym nadal trzeba przygotować i zweryfikować platformowy odczyt
zasobów dla iOS. Ponadto `PlacesRepository.search()` jest zadeklarowane,
ale niezaimplementowane.

### Nie traktuj historycznego planu jako aktualnego stanu

Wpisy z początku migracji dokumentują to, co było wtedy planowane. Przy
aktualizacji Roadmap należy jawnie oznaczać zakończone etapy i
pozostawiać jako otwarte tylko zadania, które nadal nie są
zaimplementowane.

------------------------------------------------------------------------

## Współbieżność i atomowa aktualizacja StateFlow

### Problem: read--modify--write

Operacja:

``` kotlin
_images.value += (pageId to image)
```

wygląda jak pojedyncze dodanie elementu, ale logicznie obejmuje trzy
kroki:

1.  odczyt aktualnej mapy,
2.  utworzenie mapy z nowym wpisem,
3.  zapis nowej mapy.

Jeżeli kilka korutyn wykona te kroki jednocześnie, mogą odczytać ten sam
stan początkowy. Późniejszy zapis jednej korutyny może wtedy nadpisać
zmianę wykonaną przez inną. To przykład `race condition` i utraconej
aktualizacji (*lost update*).

### Rozwiązanie: `MutableStateFlow.update`

Dla współdzielonego stanu modyfikowanego równolegle należy używać
atomowej aktualizacji:

``` kotlin
_images.update { current ->
    current + (pageId to image)
}
```

`update` z `kotlinx.coroutines.flow` wykorzystuje mechanizm CAS
(*Compare-And-Set*). W uproszczeniu odczytuje stan, oblicza nową wartość
i próbuje zatwierdzić ją tylko wtedy, gdy stan nie zmienił się w
międzyczasie. Jeśli inna korutyna zdążyła zmienić stan, obliczenie jest
ponawiane na aktualnej wartości.

Dzięki temu równoległe dodawanie różnych `pageId` nie powinno powodować
wzajemnego nadpisywania wpisów.

### Lambda `update` musi być wolna od efektów ubocznych

Funkcja przekazana do `update` może zostać wywołana więcej niż raz,
jeśli CAS musi ponowić próbę. Dlatego wewnątrz niej należy wykonywać
wyłącznie obliczenie nowego stanu.

Dobrze:

``` kotlin
_images.update { current ->
    current + (pageId to image)
}
```

Nie należy umieszczać w tej lambdzie operacji, które mają wykonać się
dokładnie raz, np. zapisu do bazy, wysłania żądania sieciowego,
nawigacji lub logowania zdarzenia biznesowego.

### Rozdziel odpowiedzialności mechanizmów

W `WikimediaViewModel` występują różne mechanizmy i każdy rozwiązuje
inny problem:

-   `_images: MutableStateFlow<Map<Int, WikimediaImage>>` ---
    przechowuje wyniki i udostępnia je obserwatorom.
-   `_images.update { ... }` --- atomowo aktualizuje wspólną mapę.
-   `loadingImagesInternal` --- zapobiega uruchamianiu równoległych
    pobrań tego samego `pageId`; dodawanie wykorzystuje `compareAndSet`,
    usuwanie `update`.
-   `Semaphore(5)` --- ogranicza liczbę równoległych operacji do pięciu.
    Nie jest mechanizmem ochrony mapy `_images`.

Wniosek: ograniczenie liczby równoległych żądań nie zastępuje atomowości
aktualizacji wspólnego stanu. Nawet przy limicie pięciu operacji kilka
korutyn może próbować zapisać wyniki niemal jednocześnie.

### Przykład z MoroccoApp

Podczas pobierania metadanych około 50 miejsc część obrazów pojawiała
się niestabilnie, mimo że repozytorium odczytywało je z Room lub cache
pamięciowego. Po zastąpieniu `_images.value += ...` przez
`_images.update { ... }` wszystkie obrazy wyświetlały się w kolejnych
testach, także po powrocie z Home i ponownej instalacji aplikacji.

To praktyczny przykład, dlaczego współdzielony stan aktualizowany przez
wiele korutyn powinien być modyfikowany atomowo.

------------------------------------------------------------------------

## KMP --- współdziel definicje tras, ale nie utożsamiaj ich z całą nawigacją

Przeniesienie `Screen.kt` do `shared/commonMain` pozwala współdzielić
definicje tras między platformami. Nie dowodzi jednak, że kontroler
nawigacji, integracja z cyklem życia ani ekrany zostały przeniesione do
`commonMain`.

W dokumentacji i planie migracji rozróżniaj: - wspólne modele/definicje
tras, - wspólną logikę nawigacji, - platformowy punkt wejścia i
integrację, - wspólne ekrany Compose Multiplatform.

Każdy z tych zakresów wymaga osobnej weryfikacji.

## Android Network Security Config --- zakres `src="user"`

`<certificates src="user" />` oznacza zaufanie do certyfikatów CA
zainstalowanych przez użytkownika. Umieszczenie tego wpisu w
`base-config` rozszerza zaufanie na połączenia aplikacji objęte
konfiguracją, a nie tylko na wskazane serwisy.

Zawężenie `user` do `domain-config` może być bezpieczniejsze, ale musi
uwzględniać rzeczywiste hosty i zachowanie połączeń. Nie należy
dopisywać domen na podstawie przypuszczeń. W przypadku MoroccoApp test
na Huawei z Androidem 7 wykazał, że konfiguracja globalna działała, a
testowana konfiguracja ograniczona powodowała brak części obrazów.
Przyjęte ustawienie jest więc kompromisem kompatybilności i powinno być
jawnie opisane jako decyzja bezpieczeństwa.

Konfiguracja Android Network Security Config nie konfiguruje zaufania
TLS na iOS.

## Nie utożsamiaj wspólnych tras z ukończonym UI KMP

## Przeniesienie `Screen.kt` do `shared/commonMain` jest konkretnym krokiem w kierunku wspólnej architektury. Nie należy na tej podstawie deklarować ukończenia migracji ekranów, nawigacji ani aplikacji iOS. Zakres migracji trzeba oceniać na podstawie rzeczywistej lokalizacji i zależności kodu.

## KMP --- wnioski z migracji wspólnego UI i ViewModeli

### Wspólny kod nie oznacza braku kodu platformowego

Kotlin Multiplatform pozwala współdzielić logikę, modele, ViewModele i
UI Compose, ale nie usuwa potrzeby integracji z platformą. Obiekty
wymagające Android SDK, konkretnego silnika HTTP, bazy danych lub cyklu
życia platformy powinny być tworzone po stronie platformy i przekazywane
do kodu wspólnego.

### Wstrzykuj zależności platformowe do wspólnego kontenera

`AppContainer` w `shared` może tworzyć wspólne repozytoria, jeśli
otrzyma wymagane zależności z platformy, np. bazę danych i
`HttpClientEngine`. Dzięki temu repozytoria nie muszą samodzielnie znać
sposobu tworzenia zasobów Androida.

### Nie oceniaj gotowości iOS wyłącznie na podstawie kompilacji commonMain

Poprawna kompilacja kodu wspólnego nie potwierdza: - poprawnego
linkowania i uruchomienia aplikacji iOS; - zgodności wszystkich
zależności z iOS; - poprawnego zachowania integracji platformowych; -
kompletności zasobów i konfiguracji aplikacji na iOS.

Te elementy wymagają osobnej weryfikacji na docelowej platformie.

### Przed usunięciem starego kodu sprawdź referencje

Po przeniesieniu implementacji do `shared` stare klasy Androidowe mogą
nadal być używane przez testy, konfigurację Gradle lub kod platformowy.
Usuwanie powinno następować dopiero po wyszukaniu referencji i
przeprowadzeniu builda/testów.

Dotyczy to w szczególności odłożonych elementów: -
`AndroidJsonResourceReader`; - starego Androidowego
`QuizQuestionDataSource`; - rejestracji Android assets w konfiguracji
`shared`.

------------------------------------------------------------------------

## KMP --- zasady projektowania funkcji mapowych

### Oddziel dane geograficzne od silnika mapy

Wspólne modele powinny przechowywać dane domenowe, np. identyfikator
miejsca, współrzędne i geometrię GeoJSON. Nie powinny przechowywać
obiektów specyficznych dla SDK mapowego.

### Oddziel stan mapy od renderowania

Stan, taki jak wybrane miejsce, widoczne kategorie, identyfikator
markera lub docelowy obszar kamery, powinien być współdzielony, jeśli
nie zależy od platformowego API. Samo rysowanie mapy może wymagać
warstwy specyficznej dla platformy.

### Brak geometrii to prawidłowy stan danych

Nie każde miejsce musi mieć granice administracyjne lub polygon GeoJSON.
UI powinno obsłużyć brak geometrii, np. przez pokazanie mapy z punktem
lokalizacji albo czytelnego stanu bez granic. Nie należy tworzyć
fikcyjnych granic.

### Nie zakładaj parytetu funkcji mapowych bez testów

Biblioteka deklarująca wsparcie KMP nie gwarantuje automatycznie
identycznego zestawu funkcji, stabilności ani zachowania offline na
Androidzie i iOS. Przed wyborem silnika należy sprawdzić wymagane
funkcje na obu platformach.

Dla MoroccoApp MapLibre Compose jest kandydatem do prototypu. Obsługę
GeoJSON, polygonów, markerów, popupów, gestów, stylów, wydajności i
offline trzeba potwierdzić w praktycznym teście.

### Nawigacja z markera

## Marker powinien identyfikować miejsce przez stabilny `placeId`. Po wybraniu markera ekran mapy może pokazać tytuł i snippet, a przejście do `Place Details` powinno korzystać z istniejącego mechanizmu nawigacji opartego na identyfikatorze, nie na przekazywaniu całego obiektu domenowego.

## KMP --- mapy i lokalizacja użytkownika (7 listopada 2026)

### Dane domenowe nie powinny zależeć od SDK mapowego

Współrzędne i ograniczenia obszaru są danymi miejsca, dlatego należą do
modelu domenowego. Model `MapArea` nie powinien przechowywać obiektów
MapLibre ani typów zależnych od konkretnego silnika.

Przepływ danych powinien pozostać czytelny:

``` text
JSON
↓
DTO
↓
Mapper
↓
Domain model
↓
ViewModel / UI
```

Zmiana `showMapButton` na `mapArea` jest istotna semantycznie: zamiast
flagi mówiącej jedynie, czy pokazać przycisk, model przechowuje dane
potrzebne do ograniczenia kamery mapy.

### Prostokątny obszar mapy to nie GeoJSON

`MapArea` z granicami `south`, `west`, `north`, `east` opisuje
prostokątny bounding box. Nie jest polygonem ani dokładną granicą
administracyjną. Jeżeli w przyszłości potrzebne będą nieregularne
granice, należy przechowywać lub pobierać geometrię GeoJSON niezależnie
od `MapArea`.

### Przekazuj `placeId` przez Navigation

Pełnoekranowa mapa otrzymuje `placeId`, a nie cały `Place`. To zachowuje
dotychczasową zasadę nawigacji w aplikacji: trasa przenosi stabilny
identyfikator, a ekran odtwarza potrzebny kontekst z warstwy danych.

### Wspólny stan, platformowe uprawnienia

W KMP należy rozdzielać: - wspólny model statusu i stanu lokalizacji; -
logikę prezentacji oraz callbacki; - platformowe żądanie uprawnień i
otwieranie ustawień.

`AppSettings` stanowi wspólny kontrakt, a implementacje `androidMain` i
`iosMain` izolują szczegóły platformowe. Samo umieszczenie pliku w
`iosMain` nie potwierdza jeszcze poprawnego działania na iOS ---
potrzebny jest build i test na tej platformie.

### Komponent przycisku nie powinien przejmować całego cyklu życia

`MapLocationButton` prezentuje stan uprawnień i zgłasza zdarzenia
callbackami. Ekran nadrzędny pozostaje właścicielem stanu lokalizacji,
żądania uprawnień, otwierania ustawień i reakcji na powrót do aplikacji.
Taki podział ogranicza sprzężenie komponentu UI z platformowym cyklem
życia.

### GPS i podkład mapowy to dwa różne źródła działania

Odczyt pozycji GPS może działać bez internetu, ale nie oznacza to, że
mapa bazowa również będzie dostępna offline. Kafelki, styl i zasoby mapy
mają osobne wymagania sieciowe lub wymagają wcześniej przygotowanego
cache/offline packa. Te scenariusze trzeba testować oddzielnie.

### Test punktu GPS powinien być jawnie tymczasowy

Punkt `gps_test_point_warsaw` (`placeId = 99001`) jest używany do testów
GPS. Nie należy traktować go jako docelowego miejsca w danych Maroka. Po
zakończeniu testów trzeba usunąć rekord i sprawdzić, czy nie pozostały
odwołania do jego identyfikatora.

### Testy wieloplatformowe

Build Android i test na dwóch urządzeniach potwierdzają działanie
sprawdzonego przepływu na Androidzie. Nie potwierdzają: - uruchomienia
aplikacji iOS; - parytetu funkcji MapLibre Compose na obu platformach; -
działania GPS bez internetu; - działania map offline; - trybu ciągłego
śledzenia i zachowania po ręcznym przesunięciu kamery.

Każdy z tych punktów powinien mieć osobny test.
