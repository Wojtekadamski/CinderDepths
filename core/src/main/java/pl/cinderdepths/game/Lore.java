package pl.cinderdepths.game;

/** Original narrative; the five entries are unlocked by visiting secret rooms. */
public final class Lore {
    private Lore(){}
    public static final String TITLE="Ostatnia Iskra";
    public static final String INTRO="Węglowe Serce miało dać królestwu wieczne życie. Zamiast tego pochłonęło światło. Ostatnie miasta chroni tlący się płomień. Jako Wędrowiec Popiołu szukasz pięciu fragmentów dawnej pieczęci.";
    public static final String[] CHAPTERS={"I. Grobowce królów","II. Uwięzione wspomnienia","III. Słońce bez świtu","IV. Życie po ogniu","V. Pęknięta pieczęć"};
    public static final String[] PAGES={
        "W pyle znajdujesz zapis królewskiego strażnika: «Rozkazano nam zbudować Golema, by pilnował zmarłych. Gdy zaczęli wstawać, zamknął bramy i nigdy ich nie otworzył.»",
        "Kryształy pamiętają głosy ludzi, którym obiecano nieśmiertelność. Strażnik nie pilnuje skarbu. Pilnuje wspomnień, których król rozkazał się pozbyć.",
        "Węgiel nie palił się sam. Król karmił płomień obietnicami i strachem poddanych. Słońce Popiołu wciąż powtarza pierwszą noc, kiedy zgasło prawdziwe słońce.",
        "Królowa Roju była kiedyś pierwszą zielarką pałacu. Leczyła chorych, aż ogień zmienił jej ciało. Jej stworzenia uciekają przed światłem, szukając domu między korzeniami.",
        "Na ostatnim kamieniu zapisano: «Nikomu nie wolno wyjąć Serca z więzienia. Pieczęć nie jest zamkiem na skarbie; jest ostatnią barierą przeciw temu, co czeka pod światem.»"
    };
    public static final String[] MOTIVES={
        "Zwiadowca szuka zaginionej siostry, której ślady prowadzą do Krypty.",
        "Wojownik chce odkupić winę za pilnowanie bram, kiedy zaczęła się katastrofa.",
        "Berserker przysięga odnaleźć i zniszczyć źródło swojej klątwy.",
        "Mag odkrył własny błąd w zapiskach o Węglowym Sercu i chce go naprawić.",
        "Paladyn chroni ostatnią iskrę zakonu; jeśli zgaśnie, zgaśnie całe miasto.",
        "Bard zbiera głosy zaginionych, by świat nie zapomniał, kim byli."
    };
    public static final String[] SCENES={
        "Ostatni płomień znika za kamienną bramą. Golem czuwa nad grobowcami królów. Pierwszy fragment pieczęci spoczywa za jego strażą.",
        "Golem runął, a pierwszy fragment zaświecił. Głębiej kamienie śpiewają głosami zmarłych. Kryształowy Strażnik zamyka drogę do ich pamięci.",
        "Wspomnienia wyjawiają, że wieczny ogień żądał ofiary. Wśród popękanych posadzek płonie Słońce Popiołu, wspomnienie nocy, w której świat stracił świt.",
        "Wśród wygasłych żarów słychać nieznany puls. Królowa Roju, dawna zielarka, osłania swoje dzieci przed ostatnim światłem.",
        "Cztery fragmenty srebrzą się w twojej dłoni. Wyrocznia czeka pod pękniętą pieczęcią. To, co w niej spoczywa, zna imię każdego Wędrowca."
    };
    public static final String ENDING_INTRO="Wyrocznia milknie. Węglowe Serce bije za pieczęcią. Teraz rozumiesz: nie było źródłem klątwy, lecz jej więzieniem. Pięć fragmentów może odnowić barierę… albo ją rozewrzeć.";
    public static final String SEAL_END="Złożone fragmenty stapiają się ze sobą. Serce zapada w ciszę, a nad miastami po raz pierwszy od lat pojawia się świt. Wędrowiec odchodzi, wiedząc, że kiedyś ktoś znów będzie musiał strzec ognia.";
    public static final String RELEASE_END="Rozłamujesz ostatnią pieczęć. Popiół rozpada się w świetle, które wypełnia twoje żyły. Miasta odzyskują ogień — lecz z głębi dobiega nowy, nienazwany głos. Następny Wędrowiec może być zmuszony powstrzymać ciebie.";
    public static final String ENDLESS_SCENE="Złamana bariera otwiera szczelinę. Znane kształty powracają, ale nie są już odbiciem pamięci. Każdy obrót spirali prowadzi głębiej. Nie ma ostatniego piętra.";
    public static final String[] ENEMY_NAMES={"Żuk popiołu","Widmo","Zarodnik","Szarżownik","Strzelec","Ćma","Węglowy Golem","Kryształowy Strażnik","Słońce Popiołu","Królowa Roju","Wyrocznia Popiołu"};
    public static final String[] ENEMY_LORE={"Gromadzi popiół przy mogiłach.","Głos uwięziony w wypalonym ciele.","Rozrzuca spory, które zaraziły kryptę.","Sygnał szarży poprzedza gwałtowny ruch.","Celuje przed strzałem; unikaj linii.","Szybkie, nieregularne ruchy.","Dawny obrońca królewskich grobowców.","Strażnik zaklętych wspomnień.","Płomień, który pamięta katastrofę.","Była zielarka; przywołuje potomstwo.","Strażnik prawdy o pieczęci."};
}
