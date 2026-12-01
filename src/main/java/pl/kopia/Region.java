package pl.kopia;

/**
 * Jedna kopia. Wszystkie wartosci polozenia i rozmiaru zrodla sa ulamkami ekranu.
 */
public class Region {
    /** Skad kopiujemy */
    public float srcX, srcY, srcW, srcH;
    /** Gdzie pokazujemy */
    public float x, y;
    /** Powiekszenie (1 = oryginalny rozmiar) */
    public float scale = 1f;

    /**
     * Domyslnie pokazuj w kopii tylko zarejestrowane teksty z pakietow serwera.
     * Obraz HUD jest dostepny tylko po recznym przelaczeniu trybu.
     */
    public boolean serverTextOnly = true;

    /** Gdy ustawione, kopia pokazuje tylko wybrany komunikat serwera. */
    public String serverMessageKey;
}
