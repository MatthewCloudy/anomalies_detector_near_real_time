package main;

public class Locations {
    public static final Location SZCZECIN  = new Location(54.35342199874930d, 18.64221957540683d, 2.0d);
    public static final Location GDANSK    = new Location(54.35342199874930d, 18.64221957540683d, 2.0d);
    public static final Location OLSZTYN   = new Location(53.77808038179865d, 20.48430718711024d, 2.0d);
    public static final Location BIALYSTOK = new Location(53.13348767145216d, 23.15507976254964d, 2.0d);
    public static final Location GORZOW    = new Location(52.73105628781901d, 15.23734335736099d, 2.0d);
    public static final Location POZNAN    = new Location(52.40795476349709d, 16.93071365675151d, 2.0d);
    public static final Location BYDGOSZCZ = new Location(53.12503953747273d, 18.00334086935795d, 2.0d);
    public static final Location LODZ      = new Location(51.76123191744277d, 19.45826014330252d, 2.0d);
    public static final Location WARSZAWA  = new Location(52.23114212964650d, 21.00383675481747d, 2.0d);
    public static final Location LUBLIN    = new Location(51.24875943818252d, 22.56076721642871d, 2.0d);
    public static final Location WROCLAW   = new Location(51.10974652187659d, 17.03553244901969d, 2.0d);
    public static final Location OPOLE     = new Location(50.66987576480002d, 17.93009316140544d, 2.0d);
    public static final Location KATOWICE  = new Location(50.26331432437938d, 19.02241924976422d, 2.0d);
    public static final Location KRAKOW    = new Location(50.06306843111153d, 19.94121170498300d, 2.0d);
    public static final Location KIELCE    = new Location(50.87003827127339d, 20.63199713824978d, 2.0d);
    public static final Location RZESZOW   = new Location(50.04176515446910d, 21.99764661441691d, 2.0d);

    public static final Location[] POLISH_CITIES = {
        SZCZECIN, GDANSK, OLSZTYN, BIALYSTOK, GORZOW, POZNAN, BYDGOSZCZ, LODZ,
        WARSZAWA, LUBLIN, WROCLAW, OPOLE, KATOWICE, KRAKOW, KIELCE, RZESZOW
    };

    public static final Location BERLIN      = new Location( 52.52293611764826d,   13.40348481817417d,  2.0d);
    public static final Location PARIS       = new Location( 48.85608785744964d,    2.34014811281725d,  2.0d);
    public static final Location NEW_YORK    = new Location( 40.74071466670887d,  -73.99329659516391d, -4.0d);
    public static final Location LOS_ANGELES = new Location( 34.00827234956259d, -118.22610864977811d, -7.0d);
    public static final Location TOKYO       = new Location( 35.68245430229626d,  139.74915474934812d,  9.0d);
    public static final Location DUBAI       = new Location( 25.20117832534330d,   55.25667621084675d,  4.0d);
    public static final Location SYDNEY      = new Location(-33.86967717752521d,  151.20609659475295d, 10.0d);
    public static final Location HONG_KONG   = new Location( 22.32274258811883d,  114.16308734226774d,  8.0d);

    public static final Location[] GLOBAL_CITIES = {
        BERLIN, PARIS, NEW_YORK, LOS_ANGELES, TOKYO, DUBAI, SYDNEY, HONG_KONG
    };

    public static final Location AUGUSTOW     = new Location(53.84551987394454d, 22.96853239522559d, 2.0d);
    public static final Location LESKO        = new Location(49.47030239077875d, 22.32869676080388d, 2.0d);
    public static final Location KARPACZ      = new Location(50.77565013887528d, 15.75950043978751d, 2.0d);
    public static final Location MIEDZYZDROJE = new Location(53.92702327190690d, 14.44177445053543d, 2.0d);
    public static final Location HEL          = new Location(54.60501388431856d, 18.80329310155095d, 2.0d);
    public static final Location SOPOT        = new Location(54.44244202826955d, 18.56309539738147d, 2.0d);
    public static final Location GIZYCKO      = new Location(54.03456855277803d, 21.77686380473275d, 2.0d);
    public static final Location ZAKOPANE     = new Location(49.29762258955026d, 19.95562760207506d, 2.0d);

    public static final Location[] POLISH_TRAVEL_DESTINATIONS = {
        AUGUSTOW, LESKO, KARPACZ, MIEDZYZDROJE, HEL, SOPOT, GIZYCKO, ZAKOPANE
    };

    public static final Location MALLORCA = new Location(39.57039136472186d,   2.651071995610031d,   2.0d);
    public static final Location BALATON  = new Location(46.77004369669321d,   17.26268382770059d,   2.0d);
    public static final Location EGYPT    = new Location(31.25434185654353d,   29.99807061690709d,   3.0d);
    public static final Location CRETE    = new Location(35.32357102454023d,   25.08658262580196d,   3.0d);
    public static final Location CANARIES = new Location(28.26301461207394d,  -16.80299666622040d,   1.0d);
    public static final Location CANCUN   = new Location(21.15375497049862d,  -86.83736729711242d,  -5.0d);
    public static final Location MALDIVES = new Location( 4.95848659118171d,   73.46081517332718d,   5.0d);
    public static final Location HAWAII   = new Location(21.29762310802407d, -157.84349931948360d, -10.0d);

    public static final Location[] GLOBAL_TRAVEL_DESTINATIONS = {
        MALLORCA, BALATON, EGYPT, CRETE, CANARIES, CANCUN, MALDIVES, HAWAII
    };

    public static Location nearestPolishCity(Location location) {
        Location result = new Location();
        double bestDistance = Double.MAX_VALUE;

        for (Location city : POLISH_CITIES) {
            double d = location.distanceTo(city);
            if (d < bestDistance) {
                bestDistance = d;
                result = city;
            }
        }

        return result;
    }
}
