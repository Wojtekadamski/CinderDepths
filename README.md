# Cinder Depths

Oryginalny, natywny dungeon crawler roguelike na Androida. Wersja **0.1.1-alpha**.

## Uruchomienie
1. Otwórz Android Studio → **Get from VCS** → `https://github.com/Wojtekadamski/CinderDepths.git`.
2. Poczekaj na synchronizację Gradle (SDK 35, JDK 17).
3. Na Xiaomi Pad włącz opcje programistyczne oraz debugowanie bezprzewodowe, sparuj w Android Studio i wybierz **Run app**.
4. Debug instaluje się jako Cinder Depths Dev, niezależnie od podpisanego wydania z GitHub Releases.

APK dostępne w [Releases](https://github.com/Wojtekadamski/CinderDepths/releases) po udanym automatycznym wydaniu. Zachowaj zainstalowaną wersję release, aby przyszłe aktualizacje zachowały lokalny rekord.

## Sterowanie
- Poziomo, dwa wirtualne analogi: lewy ruch, prawy kierunek ataku. Unik osobno.
- Kontroler Android: lewy analog ruch, prawy atak, A unik/wybór, B interakcja/powrót, X statystyki, Start pauza. D-pad i analog w menu.
- W pokoju z odblokowanymi drzwiami przejdź przez kolorowe wyjście; po pokonaniu bossa dotknij portalu na środku pokoju albo wybierz Zejdź (B na kontrolerze). Sklep kosztuje 6 monet.
- GameSir Cyclone 2 i Xiaomi Pad 8 Pro wymagają praktycznej próby fizycznego sterowania.

## Klasy i build
Zwiadowca (szybszy unik, krytyki), wojownik (blok), berserker (szał przy niskim HP), mag (przebicie), paladyn (odnawialna tarcza), bard (wzmocnienie po zabójstwie). Różne statystyki startowe HP, obrażeń, szybkości, ataku, obrony i krytyka. Relikty zmieniają statystyki i pociski.

Trzy proceduralne piętra, trzy podstawowe typy wrogów, trzech bossów, 12 reliktów, sklep i permanentna śmierć. Oprawa: własne oryginalne grafiki pixel art, krótkie efekty dźwiękowe; bez muzyki i bez obcych zasobów. Gra nie wymaga internetu poza okresowym sprawdzaniem nowych publicznych wydań GitHuba. Kliknij Sprawdź aktualizacje w menu, aby przejść do nowszego podpisanego APK; Android sam potwierdza instalację.

## Budowanie i testy
```bash
./gradlew :app:assembleDebug
scripts/test-core.sh
```
Windows: `gradlew.bat :app:assembleDebug`. Java 17/Android SDK 35. Silnik czystej Javy nie wymaga Androida; CI buduje APK i uruchamia smoke test emulatora. Produkcyjne APK podpisuje odrębny klucz wydania w GitHub Actions, nigdy nie znajduje się w repozytorium.

Pierwsza wersja prototypowa; balans, więcej pięter, przeciwników i przedmiotów to kolejne etapy.
