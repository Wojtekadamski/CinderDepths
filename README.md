# Cinder Depths

Oryginalny, natywny dungeon crawler roguelike na Androida. Wersja **1.1.0-alpha**.

## Uruchomienie
1. Otwórz Android Studio → **Get from VCS** → `https://github.com/Wojtekadamski/CinderDepths.git`.
2. Poczekaj na synchronizację Gradle (SDK 35, JDK 17).
3. Na Xiaomi Pad włącz opcje programistyczne oraz debugowanie bezprzewodowe, sparuj w Android Studio i wybierz **Run app**.
4. Debug instaluje się jako Cinder Depths Dev, niezależnie od podpisanego wydania z GitHub Releases.

APK dostępne w [Releases](https://github.com/Wojtekadamski/CinderDepths/releases) po udanym automatycznym wydaniu. Zachowaj zainstalowaną wersję release, aby przyszłe aktualizacje zachowały lokalny rekord.

## Sterowanie
- Poziomo, dwa wirtualne analogi: lewy ruch, prawy kierunek ataku. Unik osobno. W ustawieniach można włączyć automatyczny ostrzał najbliższego widocznego przeciwnika (Normalny i Trudny; nigdy Koszmar). Analog ma pierwszeństwo, ściany blokują automatyczny cel. Ustawienie zapamiętywane lokalnie; dostępne także z pauzy.
- Kontroler Android: lewy analog ruch, prawy atak, A unik/wybór, B interakcja/powrót, X statystyki, RB aktywna moc, Start pauza. D-pad i analog w menu; LB zmienia tryb Klasyk/Bez końca; Y zmienia trudność podczas tworzenia postaci, otwiera rozwój podczas rozgrywki i przełącza między statystykami i drzewkiem.
- W pokoju z odblokowanymi drzwiami przejdź przez kolorowe wyjście; po pokonaniu bossa dotknij portalu na środku pokoju albo wybierz Zejdź (B na kontrolerze). Sklep kosztuje 6 monet.
- GameSir Cyclone 2 i Xiaomi Pad 8 Pro wymagają praktycznej próby fizycznego sterowania.

## Klasy i build
Zwiadowca (szybszy unik, krytyki), wojownik (blok), berserker (szał przy niskim HP), mag (przebicie), paladyn (odnawialna tarcza), bard (wzmocnienie po zabójstwie). Różne statystyki startowe HP, obrażeń, szybkości, ataku, obrony i krytyka. Relikty zmieniają statystyki i pociski.

Pięć proceduralnych pięter (Krypta, Kryształy, Żar, Rojowisko, Wyrocznia), sześć typów wrogów — m.in. szarżująca bestia, łucznik i szybka ćma — pięciu bossów z trzema fazami, 24 artefakty (20 startowych i 4 odblokowywane), sklep i permanentna śmierć. Trzy tryby trudności (Normalny, Trudny, Koszmar) zmieniają HP i szybkość wrogów oraz tempo ich ataku. Ściany zatrzymują postać i pociski, przepaści tylko postać (i wrogów). Otwarty korytarz środkiem pokoju pozwala dotrzeć do drzwi. Boss oferuje artefakt; maksymalnie sześć slotów, po zapełnieniu należy wskazać artefakt do wymiany lub zrezygnować. Samouczek przed pierwszą grą i w menu. Trzy transformacje broni: Miecz Popiołu (zwarcie, +65% obrażeń i 30% wolniejszy atak), Widmowa Włócznia (szybki pocisk, +2 przebicia, -5% obrażeń i -10% tempa), Ładunek Żaru (wybuch przy trafieniu, 85% obrażeń bezpośrednich + 62% tych obrażeń obszarowo, -28% tempa). Mury osłaniają przed wybuchem i mieczem. Jedna transformacja na raz; nowa wymaga zamiany poprzedniej broni, nawet jeżeli są wolne sloty. Boss gwarantuje własny ekskluzywny artefakt (nie występuje w sklepach ani zwykłych kufrach), ponadto jako alternatywę oferuje transformację broni i zwykły artefakt. Rdzeń Golema tworzy falę przy uniku; Pryzmat Strażnika daje kryształowy pocisk co czwarty atak; Oko Zaćmienia wzmacnia tempo na 3 s po krytyku; Serce Roju zatruwa trafionych przeciwników; Gwiazda Wyroczni wyzwala trzy promienie co piąty atak. Każdy zajmuje jeden slot. Każdy z pięciu bossów ma odmienną mechanikę i trzy coraz groźniejsze fazy: Golem — szarże/fale uderzeniowe, Strażnik — skierowane salwy kryształów, Słońce — wielofalowe wirujące spirale z lukami, Królowa — ograniczone przywołania roju oraz zapowiedziane toksyczne pola, Wyrocznia — zapowiedziane wiązki krzyżowe/ukośne zatrzymywane przez mury i pierścienie pocisków. Okręgi, linie i nazwa ataku ostrzegają przed niebezpieczeństwem.

## Tryby gry
Na ekranie tworzenia postaci wybierz Klasyk (5 pięter i finał) lub Bez końca (brak finałowego piętra, generacja kolejnych cykli pięciu biomów i ich bossów aż do śmierci, rosnące HP wrogów i tempo bossów). Liczba pokoi na piętrze pozostaje ograniczona do 15, żeby nie przeciążać urządzenia. Rekordy trybów są osobne. Każdy unikat bossa może być wyposażony tylko raz; po kolejnej pętli możesz ponownie zdobyć wcześniej porzucony unikat.

## Rozwój postaci
EXP za zabicia: zależy od typu wroga, piętra i trudności (Normalny ×1, Trudny ×1,18, Koszmar ×1,38). Rosnące progi poziomów. Każdy awans przyznaje jeden wspólny punkt rozwoju do wydania na HP, obrażenia, ruch, tempo, blok albo krytyk, lub w drzewku pięciu gałęzi (przetrwanie, siła ognia oraz trzy unikalne ścieżki klasy). Piętnaście węzłów na klasę; kolejne poziomy gałęzi wymagają poprzedniego węzła. Niewydane punkty można wykorzystać później. Statystyki i umiejętności trwają tylko w aktualnej wyprawie. Oprawa: własne oryginalne grafiki pixel art, efekty i muzyka syntezowane w kodzie; bez zewnętrznych sampli. Gra nie wymaga internetu poza okresowym sprawdzaniem nowych publicznych wydań GitHuba. Kliknij Sprawdź aktualizacje w menu, aby przejść do nowszego podpisanego APK; Android sam potwierdza instalację.

## Aktywne zdolności i synergie (0.7.0)
MOC / RB uruchamia zdolność klasy tylko w aktywnej walce. Czas odnowienia nie resetuje się przy przejściu między pokojami. Efekty czasowe kończą się po walce; wszystkie obrażenia szanują mury.
- Zwiadowca: Przeskok cienia — zryw 100 jednostek, 0,7 s osłony, CD 8 s.
- Wojownik: Cios tarczą — fala 2,2 × bazowych obrażeń, spowolnienie 2,4 s, CD 10 s.
- Berserker: Krwawy szał — +35% obrażeń i +20% tempa na 4 s, CD 12 s.
- Mag: Promień many — 2,6 × bazowych obrażeń, przebija wrogów do pierwszej ściany, CD 9 s.
- Paladyn: Sanktuarium — fala 1,4 × bazowych obrażeń i osłona na 1,5 s, CD 13 s.
- Bard: Hymn burzy — +45% tempa przez 4 s oraz spowolnienie pobliskich wrogów, CD 11 s.

Na poziomie 3 wybierz w drzewku jedną trwałą specjalizację na wyprawę: klasowa Moc (25% większy zasięg ochrony/zrywu, obrażenia lub czas działania) albo Błysk (25% krótsze CD). Nie zabiera punktu rozwoju. Nie można zmienić specjalizacji w tej samej wyprawie. Zapis v2 przenosi ją i CD; poprzednie zapisy v1 są akceptowane.
Cztery kombinacje aktywują dodatkową mechanikę, gdy oba artefakty są wyposażone, bez dodatkowego slotu:
- Kryształ lodu + Ładunek żaru: Lodowa eksplozja — promień 72 i spowolnienie 2,5 s.
- Srebrny grot + Włócznia widmowa: Widmowe ostrze — dodatkowe przebicie.
- Ślad błyskawicy + Rdzeń Golema: Piorunujący unik — promień 95, +25% obrażeń fali.
- Oko komety + Oko Zaćmienia: Gwiezdne zaćmienie — 4,5 s premii po krytyku.
Usunięcie jednego składnika usuwa synergię. Ekran STAT pokazuje aktywne kombinacje.

## Rozbudowane lochy (0.8.0)
Każde piętro zachowuje limit 9–15 pokoi. Układ ma gwarantowany cykl z alternatywną drogą, a jeden pokój z dodatkową nagrodą jest ukryty za pękniętym murem. Pozostałe nowe rodzaje:
- **Sekret:** podejdź do pęknięcia w oczyszczonym pokoju i wybierz SEKRET / B, następnie przejdź przez odsłonięte drzwi. Pokój nie pojawia się na minimapie przed odkryciem. Zawiera darmowy artefakt z zachowaniem 6 slotów.
- **Elita:** jeden złoto oznaczony przeciwnik na piętrze ma 80% więcej HP, 18% wyższą szybkość i ostrzeganą salwę w ośmiu kierunkach. Nagroda 1,65 × EXP, 80 punktów i 2 monety.
- **Pułapki:** cyklicznie zapowiadane przez pomarańczowe pola kolce zadają obrażenia dopiero po 0,9 s. Znikają po oczyszczeniu pokoju.
- **Wydarzenie:** ołtarz (1 HP za 5 monet), studnia (3 monety za 2 HP) lub kartograf (2 monety za odkrycie sekretu). Wybór można odrzucić; każde wydarzenie jest jednorazowe.
- **Kupiec:** oprócz artefaktu za 6 monet, jedno leczenie 2 HP za 3 monety oraz jednorazowa wymiana oferty za 4 monety. Usługi i sekret nie odnawiają się po przejściu między pokojami.

Zapis v3 przechowuje odkrycie sekretu, decyzję wydarzenia i wykorzystanie usług kupca. Zapisy v1/v2 zachowują poprzedni układ bieżącego piętra i otrzymują nowe pokoje od kolejnego piętra.

## Profil, kronika i wyzwania dzienne (0.9.0)
Otwórz **Profil i kronika** w menu. Pięć zakładek zawiera 10 osiągnięć, cztery nowe artefakty odblokowywane na podstawie postępu, bestiariusz 11 typów wrogów z liczbą pokonanych, pięć rozdziałów fabuły oraz lokalne wyzwania dzienne. Wszystkie dotychczasowe artefakty pozostają dostępne. Nowe relikwie pojawiają się w ofertach następnej zwykłej lub niekończącej się wyprawy; profil nie zmienia zwykłego zestawu przedmiotów w już rozpoczętym runie. 
Postęp jest zapisany lokalnie (osobny plik z CRC i atomowym zapisem); ostatnie 64 identyfikatory wypraw i ich liczniki chronią przed podwójnym zaliczaniem tego samego checkpointu. Wyzwanie dnia korzysta z daty UTC, stałej klasy, trudności Trudny i deterministycznego układu pięciu pięter (mapy i oferty niezależne od przebiegu walki); autoatak i relikwie z meta-odblokowań są wyłączone. Rekordy dzienne pozostają lokalne, dla ostatnich 32 dat. Nie ma jeszcze rankingu online. Rozpoczęcie wyzwania zastępuje zwykły checkpoint tylko po potwierdzeniu.
 
### Ostatnia Iskra
Dawne królestwo odkryło Węglowe Serce, które miało dać wieczne życie. Wchłonęło światło, a zmarłych przemieniło w potwory. Sześciu Wędrowców Popiołu szuka fragmentów pieczęci, która chroni ostatnie miasta. Każdy ma inną motywację. W sekretnych pokojach odzyskujesz zapiski dotyczące kolejnych biomów: Krypty, Kryształów, Żaru, Rojowiska i Wyroczni. W Profilu → Kronika znajdziesz prolog oraz odkryte części historii. W trybie klasycznym sceny między piętrami prowadzą do wyboru finału: odnowienie pieczęci lub uwolnienie Serca. Epilogi odblokowują się osobno w Kronice. W Bez końca pęknięcie rzeczywistości otwiera kolejny cykl; wyzwania dzienne nie mają przerywników.

Zapis v4 przechowuje identyfikator wyprawy, statystyki per typ wroga, odkryte kroniki i reguły wyzwania dziennego. Wcześniejsze zapisy v1–v3 nadal działają. Przy starszym zapisie nie odtwarzamy nieznanych typów wcześniej pokonanych wrogów.

## Oprawa i finał (1.0.0 alpha)
- Autorska proceduralna partytura **Ostatnia Iskra** zawiera 11 stereo pętli: menu, pięć biomów i pięć wariantów walk z bossami. Każdy ma odmienny rytm, tonację/modalność i brzmienie. Synteza PCM odbywa się w tle, bez transmisji sieciowej ani zapożyczonych nagrań. Sześć efektów dźwiękowych podkreśla strzał, zwycięstwo nad wrogiem, trafienie/unik, nagrodę, finał i moc klasy.
- Osobne ustawienia muzyki (włącz/wyłącz, cztery poziomy głośności) i efektów, pauza dźwięku przy przejściu aplikacji w tło lub pauzie. Dźwięk respektuje Audio Focus Androida.
- Buforowane, proceduralne posadzki z ornamentami biomów, statyczne i ruchome drobiny światła, animacja postaci i wrogów, liczby obrażeń, subtelne wstrząsy. Opcja „Ogranicz ruch” wyłącza wstrząsy, dynamiczne drobiny i zmniejsza błyski. Ostrzeżenia mechanik pozostają czytelne.
- Sceny „Ostatnia Iskra” można wyłączyć w ustawieniach; finał klasycznej wyprawy zawsze wymaga decyzji. Oba zakończenia są zapamiętywane w Profil → Kronika → Epilogi. Wyzwanie dzienne pozostaje rozgrywką ze wspólnymi regułami bez wyboru fabularnego. Profile v1 migrują do v2, zapis wyprawy pozostaje zgodny z v1–v4.

## Rozbudowane talenty klasowe (1.1.0 alpha)
Każda klasa posiada teraz 15 talentów: sześć wspólnych (podstawy) oraz dziewięć unikalnych (trzy ścieżki klasowe po trzy poziomy). Dotychczasowe dziewięć talentów pozostaje bez zmian. Nowe ścieżki odblokowują kolejne poziomy talentu na LVL 3, 5 i 7; każdy kosztuje jeden punkt rozwoju i wymaga poprzedniego talentu w ścieżce. Wybór pozostaje trwały do końca wyprawy. W oknie Rozwój można swobodnie przełączać statystyki, podstawy i klasę; kontroler Y zmienia zakładki, A odblokowuje wskazany talent. Zakładki pokazują warunki poziomu, poprzedniego talentu i dostępnych punktów.

Nowe ścieżki klasowe:
- **Zwiadowca:** Łowca (daleki strzał, krytyki, przebicie), Zasadzka (krótszy CD, kontratak po uniku, dłuższy przeskok).
- **Wojownik:** Awangarda (promień i obrażenia ciosu tarczą, CD), Twierdza (HP, riposta po bloku, skrócenie CD).
- **Berserker:** Furia (czas i tempo aktywnego szału, CD), Krwawy pakt (HP/blok, CD po otrzymaniu obrażeń, podleczenie przy niskim HP).
- **Mag:** Runy (dłuższy i mocniejszy promień, CD), Mroźny mistrz (dłuższe spowolnienie, premia przeciw spowolnionym, przebicie).
- **Paladyn:** Sanktuarium (większy zasięg, dłuższa osłona, CD), Przysięga (obrażenia, premia przy tarczy, fala po pochłonięciu ciosu).
- **Bard:** Wirtuoz (dłuższy hymn, większe tempo, CD), Harmonia (HP i tempo, CD po zabójstwie, leczenie po oczyszczeniu pokoi).

Ekran STAT pokazuje aktualny opis aktywnej zdolności z uwzględnieniem wybranych talentów i specjalizacji. Limity bloku, krytyka, tempa oraz pojemności artefaktów pozostają. Zapis v5 przechowuje wszystkie 15 talentów; poprzednie zapisy v1–v4 zachowują punkty, odblokowania i dotychczasowe statystyki.

## Zapis lokalny i przygotowanie chmury
Od 0.6.0 stan wyprawy jest zapisywany po osiągnięciu bezpiecznego pokoju (w pamięci prywatnej aplikacji). Z pauzy można wybrać Zapisz i wyjdź po oczyszczeniu pokoju; Kontynuuj w menu odtwarza wszystkie artefakty, statystyki, poziom, deterministyczny układ lochu i stan generatora. Zamknięcie w trakcie walki wraca do ostatniego bezpiecznego punktu; śmierć lub porzucenie usuwa zapis. Format wersjonowany z CRC32 i walidacją, przenośny między JVM/Android. Wspólny silnik przeniesiony do modułu :core.

Logowanie Google i synchronizacja: konfiguracja i schemat w katalogu backend; bez skonfigurowanej usługi gra działa offline. Logowanie nie jest jeszcze aktywne w tym wydaniu.

## Budowanie i testy
```bash
./gradlew :app:assembleDebug
scripts/test-core.sh
```
Windows: `gradlew.bat :app:assembleDebug`. Java 17/Android SDK 35. Silnik czystej Javy nie wymaga Androida; CI buduje APK i uruchamia smoke test emulatora. Produkcyjne APK podpisuje odrębny klucz wydania w GitHub Actions, nigdy nie znajduje się w repozytorium.

Wersja prototypowa; balans, więcej pięter, przeciwników i przedmiotów to kolejne etapy.
