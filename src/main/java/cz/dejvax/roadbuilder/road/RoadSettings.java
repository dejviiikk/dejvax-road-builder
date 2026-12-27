package cz.dejvax.roadbuilder.road;

public record RoadSettings(int width, int lanes, int sidewalk, Material material, Marking marking, int curbs) {
    public RoadSettings(int width,int lanes,int sidewalk,Material material,Marking marking){this(width,lanes,sidewalk,material,marking,sidewalk>0?1:0);}
    public enum Material { DARK, STANDARD, LIGHT }
    public enum Marking { WHITE, YELLOW, NONE }
    public RoadSettings {
        if (width < 3 || width > 21) throw new IllegalArgumentException("Šířka musí být 3–21 bloků.");
        if (lanes < 1 || lanes > 4 || width < lanes * 2) throw new IllegalArgumentException("Každý pruh potřebuje alespoň 2 bloky (1–4 pruhy).");
        if (sidewalk < 0 || sidewalk > 6) throw new IllegalArgumentException("Chodník musí mít šířku 0–6 bloků.");
        if (curbs < 0 || curbs > 3) throw new IllegalArgumentException("Obruba musí mít šířku 0–3 bloky.");
        if (material == null || marking == null) throw new IllegalArgumentException("Chybí materiál nebo značení.");
    }
    public static RoadSettings preset(String name) {
        return switch (name) {
            case "village" -> new RoadSettings(5, 2, 0, Material.STANDARD, Marking.WHITE);
            case "one_way" -> new RoadSettings(5, 1, 2, Material.DARK, Marking.WHITE);
            case "city" -> new RoadSettings(9, 2, 3, Material.DARK, Marking.WHITE);
            case "two_lane" -> new RoadSettings(7, 2, 0, Material.STANDARD, Marking.WHITE);
            case "residential" -> new RoadSettings(5, 1, 2, Material.LIGHT, Marking.NONE);
            default -> throw new IllegalArgumentException("Neznámý typ komunikace.");
        };
    }
}
