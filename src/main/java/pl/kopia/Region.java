package pl.kopia;

/**
 * Jedna kopia. Wszystkie wartosci to ulamki ekranu (0..1),
 * dzieki czemu dzialaja po zmianie rozmiaru okna.
 */
public class Region {
    /** Skad kopiujemy */
    public float srcX, srcY, srcW, srcH;
    /** Gdzie pokazujemy */
    public float x, y;
    /** Powiekszenie (1 = oryginalny rozmiar) */
    public float scale = 1f;
    /** true = okienko z wiadomosciami z serwera */
    public boolean server;
    /** true = pokazuj tylko zaznaczona czesc napisu, bez tla */
    public boolean textOnly;
}
