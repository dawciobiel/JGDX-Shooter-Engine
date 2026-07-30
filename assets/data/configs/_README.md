# Game Configurations Directory

Ten katalog zawiera globalne pliki konfiguracyjne silnika i rozgrywki.

## Lista plików

| Plik | Format | Opis |
| :--- | :--- | :--- |
| `audio.toml` | TOML | **Miks dźwięku**. Wzajemna głośność rodzajów dźwięku (`[data.weights]`) — strona twórcy, nie suwaki gracza z `session.toml`. Opis: [system-dzwieku.md](../../../docs/system-dzwieku.md). |
| `engine.toml` | TOML | **Główna konfiguracja silnika**. Ścieżki zasobów, role encji, ustawienia debugowania (mapa startowa, hitboxy) i limity wydajności. |
| `game.json` | JSON | **Parametry rozgrywki**. Trudność gry, ustawienia Multi-Kill, widoczność nazw jednostek. |
| `input.json` | JSON | **Domyślne mapowanie klawiszy (Fallback)**. Zawiera bazowe kody klawiszy LibGDX dla akcji (ruch, strzał, interakcja). |
| `input.toml` | TOML | **Konfiguracja sterowania**. Powiela/rozszerza mapowania z `input.json` w formacie TOML (używane przez `ConfigService`). |
| `input.md` | MD | **Dokumentacja kodów klawiszy**. Ściąga z listą kodów numerycznych dla liter, cyfr i klawiszy specjalnych używanych w plikach konfiguracyjnych. |
| `physics.toml` | TOML | **Parametry fizyki**. Grawitacja, tarcie, siła odrzutu (knockback) oraz mnożniki przepychania obiektów. |
| `rendering.toml` | TOML | **Ustawienia graficzne**. Rozdzielczość okna, kolor oświetlenia otoczenia (ambient), ścieżki do ikon HUD i kursorów/celowników. |
| `session.toml` | TOML | **Ustawienia sesji/gracza**. Nickname, tryb nieśmiertelności (invincible) oraz nieskończona amunicja. |

## Uwagi techniczne

- Pliki `.toml` są walidowane przez `ConfigValidator.java`.
- **Uwaga:** walidacja `ConfigSpec.correct()` **usuwa klucze, których specyfikacja nie deklaruje**,
  i robi to bez ostrzeżenia — wartość z pliku ginie, a zostaje domyślna z klasy modelu. Dodając
  klucz do pliku `.toml`, trzeba go dopisać **także** do odpowiedniej metody `getXxxSpec()`.
  Kilka istniejących plików ma z tego powodu klucze, które nic nie robią — spis i plan naprawy
  w [tasks.md](../../../docs/tasks.md).
- Zmiany w plikach wymagają restartu gry lub ponownego załadowania stanu (w zależności od implementacji systemu).
