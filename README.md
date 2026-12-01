# Kopia Ekranu (Fabric 1.21.4)

Kopiuje zaznaczony fragment ekranu i pokazuje go na żywo w wybranym miejscu. Może też pokazywać wybrane komunikaty otrzymane z serwera.

## Pobranie
Zakładka **Actions** -> ostatni zielony build -> **Artifacts** -> `kopia-ekranu`.
Wrzuć `.jar` do folderu `mods` razem z Fabric API.

## Użycie
1. Naciśnij **L** w grze i używaj zwykłych kopii ekranu tak jak wcześniej.
2. Kliknij kopię, aby ją wybrać — jej obramowanie będzie czerwone.
3. Kliknij **Wiadomości**, aby otworzyć listę komunikatów odebranych z serwera.
4. Dwuklik na wiadomości przypisuje ją do wybranej kopii. Jeśli żadna kopia nie jest wybrana, mod utworzy nową.
5. Lista obsługuje podtytuły i wiadomości serwera na pasku akcji (Action Bar), np. tekst z nickiem, liczbą i sercem.\n6. Ołówek przy wiadomości pozwala zaznaczyć myszką fragment tekstu. Zaznaczenie pełnej liczby zapisuje jej pozycję jako wzorzec, więc działa także po zmianie np. z `0` na `11.4`. Liczba jest wyświetlana w formacie `00.0`.
7. Kopia serwerowa pokazuje wyłącznie wybrany komunikat z serwera, bez tła, nazw przedmiotów i napisów rysowanych lokalnie przez inne mody. Gdy komunikat nie jest aktualnie widoczny, kopia pozostaje pusta.
8. Przeciągnij kopię, aby ją przenieść; żółty róg lub kółko myszy zmienia rozmiar. Prawy klik usuwa kopię. **Gotowe** zamyka GUI.

Lista wiadomości, wybrany tekst, położenie i rozmiar kopii są zapisywane w folderze `config`.
