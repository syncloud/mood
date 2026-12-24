package org.syncloud.mood.catalogue

object Catalogue {

    private val MARLOW = Artist(1, "Marlow Fen")
    private val TIDEWATER = Artist(2, "Tidewater Hum")
    private val JUNO = Artist(3, "Juno Halcyon")
    private val WRENS = Artist(4, "The Copper Wrens")
    private val OSTINATO = Artist(5, "Ostinato Club")
    private val VELVET = Artist(6, "Velvet Ramble")
    private val SALTGLASS = Artist(7, "Saltglass Choir")
    private val KESTREL = Artist(8, "Kestrel & Plum")
    private val MARROW = Artist(9, "Neon Marrow")
    private val MOTH = Artist(10, "Papier Moth")
    private val GRIT = Artist(11, "Grit Lantern")
    private val LUMEN = Artist(12, "Lumen Arcade")
    private val FIG = Artist(13, "Hollow Fig")
    private val ORCHARD = Artist(14, "Brass Orchard Trio")
    private val IVY = Artist(15, "Ivy Static")
    private val SUNDIAL = Artist(16, "Sundial Garden")

    private val LOW_COUNTRY = Album(1, "Low Country Hours", 2019)
    private val WEATHERVANE = Album(2, "Weathervane Letters", 2012)
    private val GLASS_WEEKEND = Album(3, "Glass Weekend", 2021)
    private val AFTERGLOW = Album(4, "Afterglow Arcade", 2016)
    private val MACHINERY = Album(5, "Quiet Machinery", 2008)
    private val FIELDNOTES = Album(6, "Fieldnotes", 2023)
    private val BURN_THE_MAP = Album(7, "Burn the Map", 1994)
    private val LOUD_WEATHER = Album(8, "Loud Weather", 2004)
    private val CONCRETE = Album(9, "Concrete Bloom", 2017)
    private val TUESDAY = Album(10, "Rainy Tuesday Tapes", 2020)
    private val BLUE_ROOM = Album(11, "Blue Room Sessions", 1968)
    private val HYMNS = Album(12, "Harbour Hymns", 2015)
    private val ORCHARD_ROADS = Album(13, "Orchard Roads", 1976)
    private val CHROME = Album(14, "Chrome Lullabies", 1986)
    private val SLOW_ATLAS = Album(15, "Slow Atlas", 2011)
    private val GRAVEL = Album(16, "Gravel Gospel", 1979)
    private val SIGNAL_FIRES = Album(17, "Signal Fires", 2024)
    private val WINDOW_SEAT = Album(18, "Window Seat", 2022)
    private val AFTERHOURS = Album(19, "Afterhours Orchard", 1964)
    private val VALENTINE = Album(20, "Feedback Valentine", 1998)
    private val PORCHLIGHT = Album(21, "Porchlight Almanac", 2005)

    val songs: List<Song> = listOf(
        Song(1, "Lanterns on the Weir", MARLOW, LOW_COUNTRY, Style.FOLK, 104, 55, false, true, 412_000, 214, 12),
        Song(2, "Salt in the Bread", MARLOW, WEATHERVANE, Style.BALLAD, 72, 52, true, true, 268_000, 247, 400),
        Song(3, "Two Rivers Wide", MARLOW, LOW_COUNTRY, Style.FOLK, 112, 50, false, true, 351_000, 198, 40),
        Song(4, "Magnet Summer", TIDEWATER, GLASS_WEEKEND, Style.SYNTHPOP, 122, 57, false, true, 873_000, 203, 3),
        Song(5, "Static Hearts", TIDEWATER, AFTERGLOW, Style.SYNTHPOP, 118, 54, true, true, 655_000, 231, 90),
        Song(6, "Night Bus Neon", TIDEWATER, AFTERGLOW, Style.SYNTHPOP, 126, 48, false, false, 402_000, 262, 200),
        Song(7, "Morning Glass", JUNO, FIELDNOTES, Style.PIANO, 68, 48, false, false, 121_000, 185, 20),
        Song(8, "Snowlight Study", JUNO, MACHINERY, Style.PIANO, 76, 57, true, false, 64_000, 223, 700),
        Song(9, "Drift Index", JUNO, FIELDNOTES, Style.AMBIENT, 62, 50, true, false, 38_000, 318, 150),
        Song(10, "Kicking at the Static", WRENS, LOUD_WEATHER, Style.ROCK, 156, 52, true, true, 702_000, 189, 8),
        Song(11, "Paper Crown Riot", WRENS, BURN_THE_MAP, Style.ROCK, 168, 57, false, true, 911_000, 176, 1200),
        Song(12, "Fuse Box Heart", WRENS, LOUD_WEATHER, Style.ROCK, 142, 50, true, false, 455_000, 241, 300),
        Song(13, "Warehouse Prayer", OSTINATO, CONCRETE, Style.TECHNO, 128, 57, true, false, 287_000, 344, 25),
        Song(14, "Pulse Theory", OSTINATO, CONCRETE, Style.TECHNO, 132, 53, true, false, 196_000, 301, 60),
        Song(15, "Strobe Garden", OSTINATO, CONCRETE, Style.TECHNO, 124, 55, true, false, 143_000, 327, 500),
        Song(16, "Coffee Ring", VELVET, TUESDAY, Style.LOFI, 84, 51, false, false, 529_000, 152, 15),
        Song(17, "Late Tram Home", VELVET, TUESDAY, Style.LOFI, 80, 48, true, false, 377_000, 166, 330),
        Song(18, "Smoke and Brushes", VELVET, BLUE_ROOM, Style.JAZZ, 132, 53, false, false, 89_000, 289, 900),
        Song(19, "Evensong for the Tide", SALTGLASS, HYMNS, Style.CHOIR, 64, 50, false, true, 47_000, 256),
        Song(20, "Lamplighter's Psalm", SALTGLASS, HYMNS, Style.CHOIR, 60, 59, true, true, 22_000, 271),
        Song(21, "Bramble Lane", KESTREL, ORCHARD_ROADS, Style.FOLK, 108, 55, false, true, 318_000, 182),
        Song(22, "Ferryman's Daughter", KESTREL, ORCHARD_ROADS, Style.BALLAD, 74, 57, true, true, 241_000, 236),
        Song(23, "Hearth and Hollow", KESTREL, ORCHARD_ROADS, Style.FOLK, 98, 48, false, true, 133_000, 201),
        Song(24, "Velocity Kiss", MARROW, CHROME, Style.SYNTHPOP, 124, 52, true, true, 764_000, 219),
        Song(25, "Polaroid Satellite", MARROW, CHROME, Style.SYNTHPOP, 116, 50, false, true, 598_000, 244),
        Song(26, "Laser Picnic", MARROW, CHROME, Style.SYNTHPOP, 128, 53, false, false, 302_000, 208),
        Song(27, "Cloud Archive", MOTH, SLOW_ATLAS, Style.AMBIENT, 60, 52, true, false, 16_000, 362),
        Song(28, "Tidal Memory", MOTH, SLOW_ATLAS, Style.AMBIENT, 64, 53, false, false, 9_000, 341),
        Song(29, "Engine Room Blues", GRIT, GRAVEL, Style.ROCK, 148, 57, true, true, 486_000, 223),
        Song(30, "Highway Ghosts", GRIT, GRAVEL, Style.ROCK, 160, 52, false, true, 637_000, 197),
        Song(31, "Riot in Slow Motion", GRIT, GRAVEL, Style.ROCK, 138, 50, true, false, 211_000, 265),
        Song(32, "Midnight Lattice", LUMEN, SIGNAL_FIRES, Style.TECHNO, 130, 48, true, false, 98_000, 312),
        Song(33, "Ion Bloom", LUMEN, SIGNAL_FIRES, Style.SYNTHPOP, 120, 55, false, false, 174_000, 233),
        Song(34, "Subway Aurora", LUMEN, SIGNAL_FIRES, Style.TECHNO, 126, 57, true, false, 57_000, 298),
        Song(35, "Dust on the Needle", FIG, WINDOW_SEAT, Style.LOFI, 82, 50, true, false, 441_000, 148),
        Song(36, "Sunday Laundromat", FIG, WINDOW_SEAT, Style.LOFI, 88, 53, false, false, 366_000, 139),
        Song(37, "Walking the Long Way", ORCHARD, AFTERHOURS, Style.JAZZ, 140, 58, false, false, 73_000, 302),
        Song(38, "Blue Lantern Waltz", ORCHARD, AFTERHOURS, Style.JAZZ, 116, 55, true, false, 41_000, 277),
        Song(39, "Pocket Change Swing", ORCHARD, AFTERHOURS, Style.JAZZ, 152, 48, false, false, 118_000, 186),
        Song(40, "Overdrive Valentine", IVY, VALENTINE, Style.ROCK, 150, 59, true, true, 553_000, 211),
        Song(41, "Radio Silence Anthem", IVY, VALENTINE, Style.SYNTHPOP, 132, 52, false, true, 488_000, 226),
        Song(42, "Moth to the Porchlight", SUNDIAL, PORCHLIGHT, Style.BALLAD, 70, 53, false, true, 259_000, 238),
        Song(43, "Glasshouse Nocturne", SUNDIAL, PORCHLIGHT, Style.PIANO, 66, 49, false, false, 31_000, 284),
        Song(44, "Quiet Harbour", SUNDIAL, PORCHLIGHT, Style.BALLAD, 78, 48, false, true, 176_000, 229),
    )

    val similar: Map<Artist, List<Artist>> = mapOf(
        MARLOW to listOf(KESTREL, SALTGLASS, SUNDIAL),
        TIDEWATER to listOf(MARROW, IVY, LUMEN),
        JUNO to listOf(MOTH, SUNDIAL, SALTGLASS),
        WRENS to listOf(GRIT, IVY),
        OSTINATO to listOf(LUMEN, MARROW, MOTH),
        VELVET to listOf(FIG, ORCHARD),
    )

    val artists: List<Artist> = songs.map { it.artist }.distinct()

    fun songsBy(artist: Artist): List<Song> = songs.filter { it.artist == artist }
}
