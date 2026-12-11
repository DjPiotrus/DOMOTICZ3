# 🏠 DomoDash – Modern Wall Tablet Dashboard for Domoticz

Nowoczesna aplikacja typu **Wall Kiosk** na tablety z systemem Android (orientacja pozioma), zaprojektowana jako otwartoźródłowy następca **ImperiHome** dla systemu **Domoticz**.

## ✨ Kluczowe funkcje
- **Clean Architecture + MVVM** (Kotlin, Jetpack Compose, Coroutines, StateFlow)
- **Tryb Kiosku (Wall-Mount Ready)**: Pełny ekran (Immersive Mode), wymuszona orientacja pozioma (`landscape`).
- **Wake-on-Motion (CameraX)**: Automatyczne przyciemnianie ekranu (OLED Dimmer) po okresie bezczynności i natychmiastowe wybudzanie po wykryciu ruchu przednią kamerą tabletu (oszczędność energii i ochrona matrycy przed wypaleniem).
- **Inteligentne Kafelki (Grid)**:
  - 💡 **Przełączniki i oświetlenie**: Natychmiastowa zmiana koloru, optymistyczne UI (zero opóźnień przy dotyku).
  - 🌡️ **Termostaty**: Obsługa `SetPoint` z dużymi przyciskami `+0.5°` / `-0.5°` do wygodnej obsługi z odległości.
  - 📊 **Czujniki**: Temperatura, wilgotność, moc/energia.
  - 🎬 **Sceny i grupy**: Szybkie wyzwalanie scen Domoticza.
- **Konfiguracja w aplikacji (DataStore)**: Wpisywanie adresu IP, portu, loginu i hasła (Basic Auth) bezpośrednio z poziomu ekranu tabletu – bez konieczności rekompilacji kodu.

## 🚀 Jak uruchomić?
1. Rozpakuj archiwum i otwórz folder w **Android Studio** (Ladybug lub nowszy).
2. Poczekaj na synchronizację **Gradle**.
3. Uruchom aplikację na tablecie lub emulatorze w trybie poziomym i zaakceptuj uprawnienie do kamery (dla funkcji Wake-on-Motion).
4. Kliknij ikonę **Ustawień (⚙️)** w prawym górnym rogu, aby wpisać adres lokalny Domoticza (np. `http://192.168.1.50:8080/`) oraz skonfigurować czułość wykrywania ruchu.
